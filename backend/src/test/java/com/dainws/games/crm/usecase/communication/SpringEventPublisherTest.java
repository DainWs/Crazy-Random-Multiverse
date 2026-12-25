package com.dainws.games.crm.usecase.communication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.builder.CardBuilder;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameLifeCycle;
import com.dainws.games.crm.domain.core.TurnManager;
import com.dainws.games.crm.domain.core.action.ActionContext;
import com.dainws.games.crm.domain.core.action.PassTurnAction;
import com.dainws.games.crm.domain.core.dealer.MemoryDeckPopulator;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.event.EventDetails;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.mode.classic.ClassicModeStrategy;
import com.dainws.games.crm.persistence.memory.MemoryEventSequence;
import com.dainws.games.crm.persistence.memory.MemoryUserRepository;
import com.dainws.games.crm.usecase.dto.response.EventDto;
import com.dainws.games.crm.usecase.dto.response.PlayerDto;

class SpringEventPublisherTest {

	private static final int PLAYERS = 2;
	private static final int ROUND_AFTER_PUBLISHING = 4;
	private static final String GAME_EVENT_CHANNEL = "game:event";

	RecordingCommunicationClient communicationClient;
	SpringEventPublisher publisher;
	Game game;

	@BeforeEach
	void beforeEach() {
		this.communicationClient = new RecordingCommunicationClient();
		this.publisher = this.createPublisher(this.communicationClient);
		this.game = new GameBuilder().withNRandomPlayers(PLAYERS).build();
	}

	// CON-9
	@Test
	void testGivenTwoEventsOfSameGame_whenPublish_thenSequencesAreConsecutive() {
		Event turnChange = new Event(EventCode.TURN_CHANGE, this.game);
		Event roundChange = new Event(EventCode.ROUND_CHANGE, this.game);

		this.publisher.publish(turnChange);
		this.publisher.publish(roundChange);

		assertEquals(List.of(1, 2), List.of(turnChange.getSequence(), roundChange.getSequence()));
	}

	// CON-9
	@Test
	void testGivenEventsOfDifferentGames_whenPublish_thenEachGameHasItsOwnSequence() {
		Game otherGame = new GameBuilder().withNRandomPlayers(PLAYERS).build();
		Event eventOfGame = new Event(EventCode.TURN_CHANGE, this.game);
		Event eventOfOtherGame = new Event(EventCode.TURN_CHANGE, otherGame);

		this.publisher.publish(eventOfGame);
		this.publisher.publish(eventOfOtherGame);

		assertEquals(List.of(1, 1), List.of(eventOfGame.getSequence(), eventOfOtherGame.getSequence()));
	}

	@Test
	void testGivenEvent_whenPublish_thenEveryPlayerOfTheGameReceivesIt() {
		this.publisher.publish(new Event(EventCode.TURN_CHANGE, this.game));

		List<Player> receivers = this.communicationClient.getSentEvents().stream() //
				.map(SentEvent::player) //
				.toList();
		assertEquals(List.copyOf(this.game.getPlayers()), receivers);
	}

	@Test
	void testGivenEvent_whenPublish_thenItIsSentWithItsSequence() {
		Event event = new Event(EventCode.TURN_CHANGE, this.game);

		this.publisher.publish(event);

		EventDto eventDto = this.communicationClient.getSentEvents().get(0).eventDto();
		assertEquals(event.getSequence(), eventDto.getSequence());
	}

	@Test
	void testGivenGameThatChangesAfterPublishing_whenReadTheSentEvent_thenItKeepsTheStateOfThePublication() {
		this.publisher.publish(new Event(EventCode.TURN_CHANGE, this.game));

		new TurnManager().startRound(this.game, ROUND_AFTER_PUBLISHING);

		EventDto eventDto = this.communicationClient.getSentEvents().get(0).eventDto();
		assertNull(eventDto.getDetails().getGameDto().getRound());
	}

	// CON-13
	@Test
	void testGivenCardDealt_whenPublish_thenOnlyTheReceiverGetsTheCard() {
		Player receiver = this.game.getPlayers().get(0);
		EventDetails details = new EventDetails(this.game);
		details.setTargetPlayer(receiver);
		details.setTargetCard(CardBuilder.buildCommonWarrior());

		this.publisher.publish(new Event(EventCode.PLAYER_RECEIVE_CARD, details));

		List<Player> playersWithTheCard = this.communicationClient.getSentEvents().stream() //
				.filter(sentEvent -> sentEvent.eventDto().getDetails().getTargetCard() != null) //
				.map(SentEvent::player) //
				.toList();
		assertEquals(List.of(receiver), playersWithTheCard);
	}

	// CON-9: the events of the start and the ones they cause
	@Test
	void testGivenClassicGame_whenItStarts_thenAPlayerReceivesItsEventsInPublicationOrder() throws NotAllowedException {
		Game classicGame = this.createStartedClassicGame();

		List<Integer> sequences = this.eventsSentTo(classicGame.getPlayerWithTurn()).stream() //
				.map(EventDto::getSequence) //
				.toList();
		List<Integer> publicationOrder = IntStream.rangeClosed(1, sequences.size()) //
				.boxed() //
				.toList();
		assertEquals(publicationOrder, sequences);
	}

	// CON-22: party:info is sent by a listener of GAME_CANCELLED
	@Test
	void testGivenCancelledLoading_whenPublish_thenThePlayersReceiveItBeforeTheListenersHearIt() {
		List<Integer> sentWhenHeard = new ArrayList<>();
		ApplicationEventPublisher listener =
				event -> sentWhenHeard.add(this.communicationClient.getSentEvents().size());
		SpringEventPublisher heardPublisher =
				new SpringEventPublisher(listener, new MemoryEventSequence(), this.communicationClient);

		heardPublisher.publish(new Event(EventCode.GAME_CANCELLED, this.game));

		assertEquals(List.of(PLAYERS), sentWhenHeard);
	}

	// CON-22
	@Test
	void testGivenClassicGame_whenPassTurn_thenTheCauseIsSentBeforeItsConsequence() throws NotAllowedException {
		Game classicGame = this.createStartedClassicGame();
		Player player = classicGame.getPlayerWithTurn();

		List<EventDto> sentEvents = this.passTurn(classicGame, player);

		List<EventCode> codes = sentEvents.stream() //
				.map(EventDto::getCode) //
				.toList();
		assertEquals(List.of(EventCode.PLAYER_PASS_TURN, EventCode.TURN_CHANGE), codes);
	}

	// CON-32
	@Test
	void testGivenClassicGame_whenPassTurn_thenThePassNamesThePlayerWhoPassed() throws NotAllowedException {
		Game classicGame = this.createStartedClassicGame();
		Player player = classicGame.getPlayerWithTurn();

		List<EventDto> sentEvents = this.passTurn(classicGame, player);

		PlayerDto playerWithTurn = sentEvents.get(0).getDetails().getGameDto().getPlayerWithTurn();
		assertEquals(player.getCode(), playerWithTurn.getCode());
	}

	@Test
	void testGivenPlayerWithABrokenConnection_whenPublish_thenTheOtherPlayerReceivesTheEvent() {
		MemoryUserRepository userRepository = new MemoryUserRepository();
		StubSocketIOServer server = new StubSocketIOServer();
		User first = this.createUser("user-1", userRepository);
		User second = this.createUser("user-2", userRepository);
		RecordingSocketIOClient brokenClient = this.bindSocket(first, server);
		RecordingSocketIOClient openClient = this.bindSocket(second, server);
		brokenClient.breakConnection();
		Game gameOfUsers = new GameBuilder() //
				.withPlayers(new UserPlayer(first), new UserPlayer(second)) //
				.build();
		SpringEventPublisher realPublisher = this.createPublisher(new CommunicationClient(userRepository, server));

		realPublisher.publish(new Event(EventCode.TURN_CHANGE, gameOfUsers));

		assertEquals(List.of(GAME_EVENT_CHANNEL), openClient.getSentChannels());
	}

	private SpringEventPublisher createPublisher(CommunicationClient client) {
		return new SpringEventPublisher(event -> {
		}, new MemoryEventSequence(), client);
	}

	private Game createStartedClassicGame() throws NotAllowedException {
		Party party = new PartyBuilder() //
				.withDeck(new MemoryDeckPopulator().populate()) //
				.build();
		party.add(new User("user-2", "Name", UserPlatform.WEB));
		ClassicModeStrategy strategy = new ClassicModeStrategy(party);
		strategy.setEventPublisher(this.publisher);
		Game classicGame = new Game(strategy);

		GameLifeCycle gameLifeCycle = new GameLifeCycle();
		gameLifeCycle.register(classicGame, player -> true);
		gameLifeCycle.startLoading(classicGame);
		for (Player player : classicGame.getPlayers()) {
			gameLifeCycle.loadCompleteFor(classicGame, player.getPlayerCode());
		}

		return classicGame;
	}

	/** Returns the events that the player who passes receives because of it. */
	private List<EventDto> passTurn(Game classicGame, Player player) {
		int sentBefore = this.eventsSentTo(player).size();
		ActionContext context = new ActionContext();
		context.setGame(classicGame);
		context.setSourcePlayer(player);

		new PassTurnAction().perform(context);

		List<EventDto> sentEvents = this.eventsSentTo(player);
		return new ArrayList<>(sentEvents.subList(sentBefore, sentEvents.size()));
	}

	private List<EventDto> eventsSentTo(Player player) {
		return this.communicationClient.getSentEvents().stream() //
				.filter(sentEvent -> sentEvent.player().equals(player)) //
				.map(SentEvent::eventDto) //
				.toList();
	}

	private User createUser(String code, MemoryUserRepository userRepository) {
		User user = new User(code, "Name", UserPlatform.WEB);
		userRepository.save(user);
		return user;
	}

	private RecordingSocketIOClient bindSocket(User user, StubSocketIOServer server) {
		UUID socketId = UUID.randomUUID();
		RecordingSocketIOClient client = new RecordingSocketIOClient(socketId, null);
		server.addClient(socketId, client.asClient());
		user.bindSocket(socketId.toString());
		return client;
	}
}
