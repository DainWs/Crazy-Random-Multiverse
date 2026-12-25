package com.dainws.games.crm.usecase.communication;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.repositories.EventSequence;

/** Decides what happens when a socket opens or closes (CON-23). */
@Component
@ConditionalOnProperty(value = "crm.communication.socket-io.enabled", havingValue = "true", matchIfMissing = true)
public class ConnectionUsecase {
	private final Logger logger;

	private final ConnectionService connectionService;
	private final CommunicationClient communicationClient;
	private final EventSequence eventSequence;

	public ConnectionUsecase(ConnectionService connectionService, CommunicationClient communicationClient,
			EventSequence eventSequence) {
		this.connectionService = connectionService;
		this.communicationClient = communicationClient;
		this.eventSequence = eventSequence;
		this.logger = LoggerFactory.getLogger(getClass());
	}

	public void connect(String socketId, String cookieHeader) {
		Optional<User> user = this.connectionService.bind(socketId, cookieHeader);
		if (user.isPresent()) {
			this.sendStateOf(user.get(), socketId);
		} else {
			this.logger.warn("Connection {} rejected: it has no registered user", socketId);
			this.communicationClient.disconnect(socketId);
		}
	}

	private void sendStateOf(User user, String socketId) {
		Optional<Game> optionalGame = this.connectionService.findActiveGameOf(user);
		if (optionalGame.isPresent()) {
			Game game = optionalGame.get();
			// No event is published while the snapshot is built and sent, so the next one arrives after it (CON-12)
			synchronized (game) {
				this.sendGameState(user, game, socketId);
			}
		}

		Optional<Party> party = this.connectionService.findPartyOf(user);
		if (party.isPresent()) {
			this.communicationClient.sendPartyInfo(socketId, party.get());
		}

		this.communicationClient.sendUserSynced(socketId);
	}

	private void sendGameState(User user, Game game, String socketId) {
		Player player = game.getPlayer(user.getCode().toPlayerCode());
		Optional<StateEvent> stateEvent = StateEvent.from(game.getStatus());
		// The game may have ended or been removed while the connection waited for the lock (CON-23)
		if (player == null || stateEvent.isEmpty() || !this.connectionService.exists(game)) {
			return;
		}

		Event event = new Event(stateEvent.get().getEventCode(), game);
		event.setSequence(this.eventSequence.current(game.getCode()));
		this.communicationClient.sendEvent(socketId, player, event);
	}

	public void disconnect(String socketId, String cookieHeader) {
		this.connectionService.unbind(socketId, cookieHeader);
	}
}
