package com.dainws.games.crm.usecase.communication;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;
import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserClient;
import com.dainws.games.crm.domain.UserCode;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.repositories.UserRepository;
import com.dainws.games.crm.usecase.dto.CommunicationMapper;
import com.dainws.games.crm.usecase.dto.ModelMapper;
import com.dainws.games.crm.usecase.dto.response.EventDto;

@Component
@ConditionalOnProperty(value = "crm.communication.socket-io.enabled", havingValue = "true", matchIfMissing = true)
public class CommunicationClient implements UserClient {
	public static final String GAME_EVENT_CHANNEL = "game:event";
	public static final String PARTY_INFO_CHANNEL = "party:info";
	public static final String USER_SYNCED_CHANNEL = "user:synced";

	private Logger logger;

	private SocketIOServer server;
	private UserRepository userRepository;

	public CommunicationClient(UserRepository userRepository, SocketIOServer server) {
		this.server = server;
		this.userRepository = userRepository;
		this.logger = LoggerFactory.getLogger(getClass());
	}

	public void sendEvent(Player player, EventDto eventDto) {
		if (this.canSendTo(player)) {
			for (SocketIOClient client : this.findClientsOf(player)) {
				this.trySendEvent(client, player, eventDto);
			}
		}
	}

	/** The action is already applied, so a failure to send it stops neither the game nor the other sockets. */
	private void trySendEvent(SocketIOClient client, Player player, EventDto eventDto) {
		try {
			this.sendEvent(client, player, eventDto);
		} catch (RuntimeException exception) {
			String gameCode = eventDto.getDetails().getGameDto().getCode();
			this.logger.error("Event {} with sequence {} of game {} could not be sent to player {}", eventDto.getCode(),
					eventDto.getSequence(), gameCode, player.getPlayerCode(), exception);
		}
	}

	public void sendEvent(String socketId, Player player, Event event) {
		Optional<SocketIOClient> client = this.findClient(socketId);
		if (client.isPresent() && this.canSendTo(player)) {
			this.sendEvent(client.get(), player, new CommunicationMapper().mapToDto(event, player));
		}
	}

	private void sendEvent(SocketIOClient client, Player player, EventDto eventDto) {
		this.logger.debug("Sending event {} to client {}", eventDto.getCode(), player.getName());

		client.sendEvent(GAME_EVENT_CHANNEL, eventDto);
	}

	public void sendPartyInfo(String socketId, Party party) {
		Optional<SocketIOClient> client = this.findClient(socketId);
		if (client.isPresent()) {
			this.sendPartyInfo(client.get(), party);
		}
	}

	private void sendPartyInfo(SocketIOClient client, Party party) {
		this.logger.trace("Sending party {} information to client {}", party.getCode(), client.getSessionId());

		client.sendEvent(PARTY_INFO_CHANNEL, ModelMapper.toPartyDto(party));
	}

	public void sendUserSynced(String socketId) {
		this.logger.trace("Sending the synced signal to client {}", socketId);

		Optional<SocketIOClient> client = this.findClient(socketId);
		if (client.isPresent()) {
			client.get().sendEvent(USER_SYNCED_CHANNEL);
		}
	}

	public void disconnect(String socketId) {
		Optional<SocketIOClient> client = this.findClient(socketId);
		if (client.isPresent()) {
			client.get().disconnect();
		}
	}

	private boolean canSendTo(Player player) {
		if (player.hasLeft()) {
			return false;
		}

		if (player instanceof UserPlayer userPlayer) {
			return userPlayer.isPlayingOn(UserPlatform.WEB);
		}

		return false;
	}

	private List<SocketIOClient> findClientsOf(Player player) {
		return this.findClientsOf(UserCode.from(player.getCode()));
	}

	private List<SocketIOClient> findClientsOf(UserCode code) {
		List<SocketIOClient> clients = new ArrayList<>();
		for (String socketId : this.findSocketIdsOf(code)) {
			Optional<SocketIOClient> client = this.findClient(socketId);
			if (client.isPresent()) {
				clients.add(client.get());
			}
		}

		if (clients.isEmpty()) {
			this.logger.debug("User {} has no open connection", code);
		}

		return clients;
	}

	/** Empty when the socket has already closed. */
	private Optional<SocketIOClient> findClient(String socketId) {
		return Optional.ofNullable(this.server.getClient(UUID.fromString(socketId)));
	}

	private Set<String> findSocketIdsOf(UserCode code) {
		try {
			return this.userRepository.find(code).getSocketIds();
		} catch (NotFoundException exception) {
			// Ignored on purpose: the user was deleted while their game goes on, so they have no sockets
			this.logger.debug("User {} was deleted, so nothing is sent to them", code);
			return Set.of();
		}
	}

	@Override
	public void sendPartyInfo(User to, Party party) {
		this.logger.trace("Sending party information to client {}", to.getName());

		for (SocketIOClient client : this.findClientsOf(to.getCode())) {
			this.sendPartyInfo(client, party);
		}
	}

	@Override
	public void disconnect(User user) {
		this.logger.debug("Closing the connections of user {}", user.getName());

		for (SocketIOClient client : this.findClientsOf(user.getCode())) {
			client.disconnect();
		}
	}
}
