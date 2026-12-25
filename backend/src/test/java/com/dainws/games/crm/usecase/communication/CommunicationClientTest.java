package com.dainws.games.crm.usecase.communication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.persistence.memory.MemoryUserRepository;
import com.dainws.games.crm.usecase.dto.CommunicationMapper;
import com.dainws.games.crm.usecase.dto.response.EventDto;

class CommunicationClientTest {

	private static final String GAME_EVENT_CHANNEL = "game:event";
	private static final String PARTY_INFO_CHANNEL = "party:info";
	private static final String USER_SYNCED_CHANNEL = "user:synced";

	CommunicationClient communicationClient;
	StubSocketIOServer server;
	User user;
	UserPlayer player;
	EventDto eventDto;

	@BeforeEach
	void beforeEach() {
		MemoryUserRepository userRepository = new MemoryUserRepository();
		this.user = new User("user-1", "Name", UserPlatform.WEB);
		userRepository.save(this.user);

		this.server = new StubSocketIOServer();
		this.communicationClient =
				new CommunicationClient(userRepository, this.server);

		this.player = new UserPlayer(this.user);
		Game game = new GameBuilder().withPlayers(this.player).build();
		Event event = new Event(EventCode.TURN_CHANGE, game);
		this.eventDto = new CommunicationMapper().mapToDto(event, this.player);
	}

	@Test
	void testGivenUserWithoutOpenSocket_whenSendEvent_thenDoesNotFail() {
		assertDoesNotThrow(
				() -> this.communicationClient.sendEvent(this.player, this.eventDto));
	}

	@Test
	void testGivenUserWithoutOpenSocket_whenSendPartyInfo_thenDoesNotFail() {
		Party party = new PartyBuilder() //
				.withOwner(this.user) //
				.build();

		assertDoesNotThrow(
				() -> this.communicationClient.sendPartyInfo(this.user, party));
	}

	@Test
	void testGivenUserWhoseSocketIsGone_whenSendEvent_thenDoesNotFail() {
		this.user.bindSocket(UUID.randomUUID().toString());

		assertDoesNotThrow(
				() -> this.communicationClient.sendEvent(this.player, this.eventDto));
	}

	@Test
	void testGivenUserWithTwoSockets_whenSendEvent_thenBothReceiveIt() {
		RecordingSocketIOClient first = this.bindSocket();
		RecordingSocketIOClient second = this.bindSocket();

		this.communicationClient.sendEvent(this.player, this.eventDto);

		assertThat(first.getSentChannels()).containsExactly(GAME_EVENT_CHANNEL);
		assertThat(second.getSentChannels()).containsExactly(GAME_EVENT_CHANNEL);
	}

	// CON-25
	@Test
	void testGivenUserWithTwoSocketsAndOneBroken_whenSendEvent_thenTheOtherReceivesIt() {
		RecordingSocketIOClient broken = this.bindSocket();
		RecordingSocketIOClient open = this.bindSocket();
		broken.breakConnection();

		this.communicationClient.sendEvent(this.player, this.eventDto);

		assertEquals(List.of(GAME_EVENT_CHANNEL), open.getSentChannels());
	}

	@Test
	void testGivenDeletedUser_whenSendEvent_thenDoesNotFail() {
		User deletedUser = new User("user-2", "Name", UserPlatform.WEB);
		UserPlayer deletedPlayer = new UserPlayer(deletedUser);

		assertDoesNotThrow(
				() -> this.communicationClient.sendEvent(deletedPlayer, this.eventDto));
	}

	// SPEC-3
	@Test
	void testGivenSpectatorWhoLeft_whenSendEvent_thenNothingIsSent() {
		RecordingSocketIOClient client = this.bindSocket();
		this.player.die();
		this.player.leave();

		this.communicationClient.sendEvent(this.player, this.eventDto);

		assertThat(client.getSentChannels()).isEmpty();
	}

	@Test
	void testGivenUserWithTwoSockets_whenSendPartyInfo_thenBothReceiveIt() {
		RecordingSocketIOClient first = this.bindSocket();
		RecordingSocketIOClient second = this.bindSocket();
		Party party = new PartyBuilder() //
				.withOwner(this.user) //
				.build();

		this.communicationClient.sendPartyInfo(this.user, party);

		assertThat(first.getSentChannels()).containsExactly(PARTY_INFO_CHANNEL);
		assertThat(second.getSentChannels()).containsExactly(PARTY_INFO_CHANNEL);
	}

	// CON-23
	@Test
	void testGivenOpenSocket_whenSendUserSynced_thenItReceivesIt() {
		UUID socketId = UUID.randomUUID();
		RecordingSocketIOClient client = this.openSocket(socketId);

		this.communicationClient.sendUserSynced(socketId.toString());

		assertEquals(List.of(USER_SYNCED_CHANNEL), client.getSentChannels());
	}

	// CON-25
	@Test
	void testGivenUserWithAnotherSocket_whenSendPartyInfoToOne_thenTheOtherReceivesNothing() {
		RecordingSocketIOClient other = this.bindSocket();
		UUID socketId = UUID.randomUUID();
		this.openSocket(socketId);
		Party party = new PartyBuilder() //
				.withOwner(this.user) //
				.build();

		this.communicationClient.sendPartyInfo(socketId.toString(), party);

		assertEquals(List.of(), other.getSentChannels());
	}

	@Test
	void testGivenOpenSocket_whenDisconnect_thenItIsClosed() {
		UUID socketId = UUID.randomUUID();
		RecordingSocketIOClient client = this.openSocket(socketId);

		this.communicationClient.disconnect(socketId.toString());

		assertTrue(client.isDisconnected());
	}

	@Test
	void testGivenSocketThatClosed_whenSendUserSynced_thenDoesNotFail() {
		assertDoesNotThrow(
				() -> this.communicationClient.sendUserSynced(UUID.randomUUID().toString()));
	}

	private RecordingSocketIOClient openSocket(UUID socketId) {
		RecordingSocketIOClient client = new RecordingSocketIOClient(socketId, null);
		this.server.addClient(socketId, client.asClient());
		return client;
	}

	private RecordingSocketIOClient bindSocket() {
		UUID socketId = UUID.randomUUID();
		RecordingSocketIOClient client = this.openSocket(socketId);
		this.user.bindSocket(socketId.toString());
		return client;
	}
}
