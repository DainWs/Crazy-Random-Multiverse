package com.dainws.games.crm.controller.events;

import java.time.Clock;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;
import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserCode;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.persistence.memory.MemoryEventSequence;
import com.dainws.games.crm.usecase.GameService;
import com.dainws.games.crm.usecase.UserService;
import com.dainws.games.crm.usecase.communication.CommunicationClient;

import io.netty.handler.codec.http.HttpHeaderNames;
import jakarta.annotation.PostConstruct;

@Component
@ConditionalOnProperty(value = "crm.communication.socket-io.enabled", havingValue = "true", matchIfMissing = true)
public class SocketIOConnectionManager {
	private SocketIOServer server;
	private UserService userService;
	private SessionUserResolver sessionUserResolver;

	private GameService gameService;
	private CommunicationClient communicationClient;
	private MemoryEventSequence eventSequence;
	private Clock clock;
	private Map<Status, EventCode> stateEventCodes;

	private Logger logger;

	public SocketIOConnectionManager(SocketIOServer server, UserService userService,
			SessionUserResolver sessionUserResolver) {
		this.server = server;
		this.userService = userService;
		this.sessionUserResolver = sessionUserResolver;
		this.clock = Clock.systemUTC();
		this.stateEventCodes = new EnumMap<>(Status.class);
		this.stateEventCodes.put(Status.LOADING, EventCode.GAME_LOADING);
		this.stateEventCodes.put(Status.IN_PROGRESS, EventCode.GAME_SYNC);
		this.logger = LoggerFactory.getLogger(getClass());
	}

	@PostConstruct
	public void postConstruct() {
		this.server.addConnectListener(this::onConnected);
		this.server.addDisconnectListener(this::onDisconnected);
	}

	public void onConnected(SocketIOClient client) {
		Optional<User> optionalUser = this.findUserOf(client);
		if (optionalUser.isPresent()) {
			User user = optionalUser.get();
			user.bindSocket(String.valueOf(client.getSessionId()));

			this.userService.update(user);
			this.sendStateOf(user, client);
		} else {
			this.logger.warn("Connection {} rejected: it has no registered user", client.getSessionId());
			client.disconnect();
		}
	}

	public void onDisconnected(SocketIOClient client) {
		String socketId = String.valueOf(client.getSessionId());

		Optional<User> optionalUser = this.findUserOf(client);
		if (optionalUser.isPresent()) {
			User user = optionalUser.get();
			user.unbindSocket(socketId, this.clock.instant());

			this.userService.update(user);
		}
	}

	private Optional<User> findUserOf(SocketIOClient client) {
		String cookieHeader = client.getHandshakeData().getHttpHeaders().get(HttpHeaderNames.COOKIE);

		Optional<UserCode> optional = this.sessionUserResolver.resolve(cookieHeader);
		if (optional.isEmpty()) {
			return Optional.empty();
		}

		UserCode userCode = optional.get();
		if (this.userService.exists(userCode)) {
			return Optional.of(this.userService.get(userCode));
		}

		return Optional.empty();
	}

	private void sendStateOf(User user, SocketIOClient client) {
		Optional<Game> optionalGame = this.gameService.findActiveGameOf(user);
		if (optionalGame.isPresent()) {
			Game game = optionalGame.get();
			// No event is published while the snapshot is built and sent, so the next one arrives after it (CON-12)
			synchronized (game) {
				this.sendGameState(user, game, client);
			}
		}

		Optional<Party> party = this.userService.findPartyOf(user);
		if (party.isPresent()) {
			this.communicationClient.sendPartyInfo(client, party.get());
		}

		this.communicationClient.sendUserSynced(client);
	}

	private void sendGameState(User user, Game game, SocketIOClient client) {
		Player player = game.getPlayer(user.getCode().toPlayerCode());
		EventCode eventCode = this.stateEventCodes.get(game.getStatus());
		// The game may have ended while the connection waited for the lock (CON-23)
		if (player == null || eventCode == null) {
			return;
		}

		Event event = new Event(eventCode, game);
		event.setSequence(this.eventSequence.current(game.getCode()));
		this.communicationClient.sendEvent(client, player, event);
	}

	@Autowired
	public void setGameService(GameService gameService) {
		this.gameService = gameService;
	}

	@Autowired
	public void setCommunicationClient(CommunicationClient communicationClient) {
		this.communicationClient = communicationClient;
	}

	@Autowired
	public void setEventSequence(MemoryEventSequence eventSequence) {
		this.eventSequence = eventSequence;
	}

	@Autowired
	public void setClock(Clock clock) {
		this.clock = clock;
	}
}
