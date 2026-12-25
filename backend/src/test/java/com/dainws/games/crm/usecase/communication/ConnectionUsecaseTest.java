package com.dainws.games.crm.usecase.communication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.session.MapSession;
import org.springframework.session.MapSessionRepository;
import org.springframework.session.Session;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.builder.PlayerBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.GameStatusSetter;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.mode.GameFactory;
import com.dainws.games.crm.persistence.memory.MemoryEventSequence;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.persistence.memory.MemoryUserRepository;
import com.dainws.games.crm.usecase.EndingGameService;
import com.dainws.games.crm.usecase.GameService;
import com.dainws.games.crm.usecase.PartyService;
import com.dainws.games.crm.usecase.RemovingGameService;
import com.dainws.games.crm.usecase.UserService;

class ConnectionUsecaseTest {

	private static final String SOCKET_ID = "00000000-0000-0000-0000-000000000001";
	private static final String OTHER_SOCKET_ID = "00000000-0000-0000-0000-000000000002";
	private static final String UNKNOWN_SESSION = "unknown";
	private static final String USER_CODE = "user-1";
	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private static final Duration GRACE_PERIOD = Duration.ofMinutes(5);
	private static final int THREADS = 2;
	private static final int EVENTS = 500;

	MapSessionRepository sessionRepository;
	MemoryUserRepository userRepository;
	MemoryPartyRepository partyRepository;
	MemoryGameRepository gameRepository;
	MemoryEventSequence eventSequence;
	RecordingCommunicationClient communicationClient;
	UserService userService;
	ConnectionUsecase connectionUsecase;

	MapSession session;
	User user;

	@BeforeEach
	void beforeEach() {
		Map<String, Session> sessions = new ConcurrentHashMap<>();
		this.sessionRepository = new MapSessionRepository(sessions);
		this.userRepository = new MemoryUserRepository();
		this.partyRepository = new MemoryPartyRepository();
		this.gameRepository = new MemoryGameRepository();
		this.eventSequence = new MemoryEventSequence();
		this.communicationClient = new RecordingCommunicationClient();

		PartyService partyService = new PartyService(this.partyRepository);
		this.userService = new UserService(this.userRepository, partyService);
		GameFactory gameFactory = new GameFactory(this.gameRepository);
		GameService gameService = new GameService(null, this.gameRepository, gameFactory);
		gameService.setPartyRepository(this.partyRepository);

		this.connectionUsecase = this.createConnectionUsecase(gameService);

		this.session = this.sessionRepository.createSession();
		this.session.setAttribute(SessionUserResolver.USER_CODE_ATTRIBUTE, USER_CODE);
		this.sessionRepository.save(this.session);
		this.user = new User(USER_CODE, "Name", UserPlatform.WEB);
	}

	@Test
	void testGivenRegisteredUser_whenConnect_thenSocketIsBoundToTheUser() {
		this.userRepository.save(this.user);

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertThat(this.user.getSocketIds()).containsExactly(SOCKET_ID);
	}

	@Test
	void testGivenUserWithASocket_whenConnectAnotherOne_thenBothSocketsAreBound() {
		this.userRepository.save(this.user);
		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		this.connectionUsecase.connect(OTHER_SOCKET_ID, this.sessionCookie());

		assertThat(this.user.getSocketIds()).hasSize(2);
	}

	@Test
	void testGivenUnknownSession_whenConnect_thenClientIsDisconnected() {
		String cookie = "SESSION=" + this.encode(UNKNOWN_SESSION);

		this.connectionUsecase.connect(SOCKET_ID, cookie);

		assertEquals(List.of(SOCKET_ID), this.communicationClient.getDisconnectedSockets());
	}

	@Test
	void testGivenUnregisteredUser_whenConnect_thenClientIsDisconnected() {
		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertEquals(List.of(SOCKET_ID), this.communicationClient.getDisconnectedSockets());
	}

	@Test
	void testGivenRegisteredUser_whenConnect_thenClientIsNotDisconnected() {
		this.userRepository.save(this.user);

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertEquals(List.of(), this.communicationClient.getDisconnectedSockets());
	}

	@Test
	void testGivenUserWithGameInProgress_whenConnect_thenOneEventIsSent() {
		this.createGameInProgressWithTheUser();

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertThat(this.communicationClient.getSentEvents()).hasSize(1);
	}

	@Test
	void testGivenUserWithGameInProgress_whenConnect_thenTheEventIsGameSync() {
		this.createGameInProgressWithTheUser();

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		SentEvent sentEvent = this.communicationClient.getSentEvents().get(0);
		assertThat(sentEvent.eventDto().getCode()).isEqualTo(EventCode.GAME_SYNC);
	}

	@Test
	void testGivenUserWithGameInProgress_whenConnect_thenTheEventIsSentToThePlayerOfTheUser() {
		this.createGameInProgressWithTheUser();

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		SentEvent sentEvent = this.communicationClient.getSentEvents().get(0);
		String playerCode = sentEvent.player().getCode();
		assertThat(playerCode).isEqualTo(this.user.getCode().text());
	}

	@Test
	void testGivenUserWithGameInProgress_whenConnect_thenGameSyncCarriesTheCurrentSequence() {
		Game game = this.createGameInProgressWithTheUser();
		this.eventSequence.next(game.getCode());
		this.eventSequence.next(game.getCode());

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		SentEvent sentEvent = this.communicationClient.getSentEvents().get(0);
		assertThat(sentEvent.eventDto().getSequence()).isEqualTo(2);
	}

	// CON-12
	@Test
	void testGivenUserWithGameInProgress_whenConnect_thenTheStateIsSentWithTheGameLocked() {
		this.createGameInProgressWithTheUser();

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertEquals(List.of(true), this.communicationClient.getLockedWhenSent());
	}

	// CON-23
	@Test
	void testGivenGameThatEndsWhileConnecting_whenConnect_thenNoGameEventIsSent() {
		this.createGameInProgressWithTheUser();
		EndingGameService endingGameService = new EndingGameService(this.gameRepository);
		endingGameService.setPartyRepository(this.partyRepository);
		this.connectionUsecase = this.createConnectionUsecase(endingGameService);

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertEquals(List.of(), this.communicationClient.getSentEvents());
	}

	// CON-23
	@Test
	void testGivenGameRemovedWhileConnecting_whenConnect_thenNoGameEventIsSent() {
		this.createGameInProgressWithTheUser();
		RemovingGameService removingGameService = new RemovingGameService(this.gameRepository);
		removingGameService.setPartyRepository(this.partyRepository);
		this.connectionUsecase = this.createConnectionUsecase(removingGameService);

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertEquals(List.of(), this.communicationClient.getSentEvents());
	}

	// CON-12
	@Test
	@Timeout(30)
	void testGivenEventsPublishedWhileConnecting_whenConnect_thenNoEventCrossesTheState() throws Exception {
		Game game = this.createGameInProgressWithTheUser();
		SpringEventPublisher publisher =
				new SpringEventPublisher(event -> {
				}, this.eventSequence, this.communicationClient);
		ExecutorService executor = Executors.newFixedThreadPool(THREADS);
		CountDownLatch start = new CountDownLatch(1);
		Future<?> publications = executor.submit(() -> {
			start.await();
			for (int i = 0; i < EVENTS; i++) {
				synchronized (game) {
					publisher.publish(new Event(EventCode.TURN_CHANGE, game));
				}
			}
			return null;
		});
		Future<?> connections = executor.submit(() -> {
			start.await();
			for (int i = 0; i < EVENTS; i++) {
				this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());
			}
			return null;
		});

		start.countDown();
		publications.get();
		connections.get();
		executor.shutdownNow();

		List<Integer> sequences = this.communicationClient.getSentEvents().stream() //
				.map(sentEvent -> sentEvent.eventDto().getSequence()) //
				.toList();
		List<Integer> publicationOrder = sequences.stream() //
				.sorted() //
				.toList();
		assertEquals(publicationOrder, sequences);
	}

	@Test
	void testGivenUserWithGameLoading_whenConnect_thenTheEventIsGameLoading() {
		this.createGameWithTheUser(Status.LOADING);

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		SentEvent sentEvent = this.communicationClient.getSentEvents().get(0);
		assertThat(sentEvent.eventDto().getCode()).isEqualTo(EventCode.GAME_LOADING);
	}

	@Test
	void testGivenUserWithoutGameNorParty_whenConnect_thenOnlyUserSyncedIsSent() {
		this.userRepository.save(this.user);

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertThat(this.communicationClient.getSentChannels())
				.containsExactly(CommunicationClient.USER_SYNCED_CHANNEL);
	}

	@Test
	void testGivenUserInPartyWithoutGame_whenConnect_thenPartyInfoIsSentBeforeUserSynced() {
		this.userRepository.save(this.user);
		Party party = new PartyBuilder() //
				.withOwner(this.user) //
				.build();
		this.partyRepository.save(party);

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertThat(this.communicationClient.getSentChannels()).containsExactly( //
				CommunicationClient.PARTY_INFO_CHANNEL, //
				CommunicationClient.USER_SYNCED_CHANNEL);
	}

	@Test
	void testGivenUserWithGameAndParty_whenConnect_thenGameThenPartyThenUserSyncedAreSent() {
		this.createGameInProgressWithTheUser();

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertThat(this.communicationClient.getSentChannels()).containsExactly( //
				CommunicationClient.GAME_EVENT_CHANNEL, //
				CommunicationClient.PARTY_INFO_CHANNEL, //
				CommunicationClient.USER_SYNCED_CHANNEL);
	}

	@Test
	void testGivenUnknownSession_whenConnect_thenNothingIsSent() {
		String cookie = "SESSION=" + this.encode(UNKNOWN_SESSION);

		this.connectionUsecase.connect(SOCKET_ID, cookie);

		assertThat(this.communicationClient.getSentChannels()).isEmpty();
	}

	@Test
	void testGivenUserWithoutGame_whenConnect_thenNoGameEventIsSent() {
		this.userRepository.save(this.user);

		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		assertThat(this.communicationClient.getSentEvents()).isEmpty();
	}

	@Test
	void testGivenConnectedUser_whenDisconnect_thenSocketIsUnbound() {
		this.userRepository.save(this.user);
		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		this.connectionUsecase.disconnect(SOCKET_ID, this.sessionCookie());

		assertThat(this.user.getSocketIds()).isEmpty();
	}

	@Test
	void testGivenConnectedUser_whenLastSocketDisconnects_thenGracePeriodStartsNow() {
		this.userRepository.save(this.user);
		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		this.connectionUsecase.disconnect(SOCKET_ID, this.sessionCookie());

		Instant afterGracePeriod = NOW.plus(GRACE_PERIOD).plusSeconds(1);
		assertThat(this.user.hasBeenWithoutSocketLongerThan(GRACE_PERIOD, afterGracePeriod)).isTrue();
	}

	@Test
	void testGivenConnectedUser_whenDisconnect_thenUserIsKept() {
		this.userRepository.save(this.user);
		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		this.connectionUsecase.disconnect(SOCKET_ID, this.sessionCookie());

		assertThat(this.userRepository.has(this.user.getCode())).isTrue();
	}

	@Test
	void testGivenUserInParty_whenDisconnect_thenUserStaysInTheParty() {
		this.userRepository.save(this.user);
		Party party = new PartyBuilder() //
				.withOwner(this.user) //
				.build();
		this.partyRepository.save(party);
		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());

		this.connectionUsecase.disconnect(SOCKET_ID, this.sessionCookie());

		assertThat(party.has(this.user)).isTrue();
	}

	@Test
	void testGivenUserReconnected_whenOldSocketDisconnects_thenNewSocketStaysBound() {
		this.userRepository.save(this.user);
		this.connectionUsecase.connect(SOCKET_ID, this.sessionCookie());
		this.connectionUsecase.connect(OTHER_SOCKET_ID, this.sessionCookie());

		this.connectionUsecase.disconnect(SOCKET_ID, this.sessionCookie());

		assertThat(this.user.getSocketIds()).containsExactly(OTHER_SOCKET_ID);
	}

	private ConnectionUsecase createConnectionUsecase(GameService gameService) {
		SessionUserResolver resolver = new SessionUserResolver(this.sessionRepository);
		ConnectionService connectionService = new ConnectionService(resolver, this.userService, gameService);
		connectionService.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
		return new ConnectionUsecase(connectionService, this.communicationClient, this.eventSequence);
	}

	private Game createGameInProgressWithTheUser() {
		return this.createGameWithTheUser(Status.IN_PROGRESS);
	}

	private Game createGameWithTheUser(Status status) {
		this.userRepository.save(this.user);
		Player userPlayer = new UserPlayer(this.user);
		Player rival = new PlayerBuilder().build();
		Game game = new GameBuilder() //
				.withPlayers(userPlayer, rival) //
				.build();
		GameStatusSetter.setStatus(game, status);
		this.gameRepository.save(game);

		Party party = new PartyBuilder() //
				.withOwner(this.user) //
				.build();
		party.setCurrentGame(game.getCode());
		this.partyRepository.save(party);
		return game;
	}

	private String sessionCookie() {
		return "SESSION=" + this.encode(this.session.getId());
	}

	private String encode(String sessionId) {
		byte[] bytes = sessionId.getBytes(StandardCharsets.UTF_8);
		return Base64.getEncoder().encodeToString(bytes);
	}
}
