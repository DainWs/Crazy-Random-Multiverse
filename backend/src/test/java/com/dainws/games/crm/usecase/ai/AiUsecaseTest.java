package com.dainws.games.crm.usecase.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.slf4j.LoggerFactory;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.Turn;
import com.dainws.games.crm.domain.core.TurnManager;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionResult;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.exception.PlayerActionExceptionCode.Code;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.services.ManualTaskScheduler;
import com.dainws.games.crm.usecase.LockObservingFacade;
import com.dainws.games.crm.usecase.PlayerActionFacade;
import com.dainws.games.crm.usecase.RecordingPlayerActionFacade;
import com.dainws.games.crm.usecase.ai.answer.AiAnswer;
import com.dainws.games.crm.usecase.ai.answer.AiFailure;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class AiUsecaseTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private static final Duration ACTION_DELAY = Duration.ofSeconds(1);
	private static final int SEAT_OF_THE_PERSON = 1;
	private static final String AI_CODE = "ai-1";
	private static final String PUT_ANSWER_LOG = "answers {\"kind\":\"PUT_ACTION\"}: reasoning";

	MemoryGameRepository gameRepository;
	RecordingPlayerActionFacade actionFacade;
	ManualTaskScheduler scheduler;
	AdjustableClock clock;
	RecordingAiClient aiClient;
	RecordingAiMapper aiMapper;
	AiUsecase aiUsecase;
	Game game;
	Logger usecaseLogger;
	ListAppender<ILoggingEvent> logAppender;

	@BeforeEach
	void beforeEach() {
		this.gameRepository = new MemoryGameRepository();
		this.actionFacade = new RecordingPlayerActionFacade();
		this.scheduler = new ManualTaskScheduler();
		this.clock = new AdjustableClock(NOW);
		this.aiClient = new RecordingAiClient(this.clock);
		this.aiMapper = new RecordingAiMapper();
		this.aiUsecase = this.createUsecase(this.actionFacade);

		UserPlayer ai = new UserPlayer(new User(AI_CODE, "IA 1", UserPlatform.AI));
		UserPlayer person = new UserPlayer(new User("user-1", "Name", UserPlatform.WEB));
		this.game = new GameBuilder().withPlayers(ai, person).build();
		this.gameRepository.save(this.game);
		this.aiClient.setGame(this.game);
		this.aiMapper.setGame(this.game);

		this.usecaseLogger = (Logger) LoggerFactory.getLogger(AiUsecase.class);
		this.usecaseLogger.setLevel(Level.TRACE);
		this.logAppender = new ListAppender<>();
		this.logAppender.start();
		this.usecaseLogger.addAppender(this.logAppender);
	}

	@AfterEach
	void afterEach() {
		this.usecaseLogger.detachAppender(this.logAppender);
	}

	// AI-14
	@Test
	void testGivenTurnOfAnAi_whenScheduleTurn_thenTheRequestIsScheduledAtOnce() {
		this.aiUsecase.scheduleTurn(this.game);

		assertEquals(NOW, this.scheduler.getScheduledTime());
	}

	// AI-14
	@Test
	void testGivenTurnOfAPerson_whenScheduleTurn_thenNothingIsScheduled() {
		this.passTurnTo(SEAT_OF_THE_PERSON);

		this.aiUsecase.scheduleTurn(this.game);

		assertFalse(this.scheduler.hasScheduledTask());
	}

	// One writer at a time per game (docs/constitution.md, section 9)
	@Test
	void testGivenScheduledRequest_whenRun_thenThePromptIsWrittenHoldingTheLockOfTheGame() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(1);

		assertEquals(List.of(true), this.aiMapper.getLockedWhileWriting());
	}

	// Waiting for the model never holds the lock (docs/constitution.md, section 9)
	@Test
	void testGivenScheduledRequest_whenRun_thenTheModelIsAskedWithoutTheLockOfTheGame() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(1);

		assertEquals(List.of(false), this.aiClient.getLockedWhileAsking());
	}

	// AI-16
	@Test
	void testGivenModelFasterThanTheDelay_whenItAnswers_thenTheActionIsScheduledAfterTheDelay() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiClient.setModelTime(Duration.ofMillis(200));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(1);

		assertEquals(NOW.plus(ACTION_DELAY), this.scheduler.getScheduledTime());
	}

	// AI-16
	@Test
	void testGivenModelSlowerThanTheDelay_whenItAnswers_thenTheActionIsScheduledAtOnce() {
		Duration modelTime = Duration.ofSeconds(5);
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiClient.setModelTime(modelTime);
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(1);

		assertEquals(NOW.plus(modelTime), this.scheduler.getScheduledTime());
	}

	// AI-14
	@Test
	void testGivenAnswerWithAnAction_whenTheDelayEnds_thenTheActionIsPerformed() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(2);

		assertEquals(List.of(ActionType.PUT_ACTION), this.actionFacade.getPerformedActions());
	}

	// AI-14
	@Test
	void testGivenSeveralAnswers_whenTheDelaysEnd_thenTheActionsArePerformedInOrder() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiClient.addAnswer(this.answerWith(ActionType.ATTACK_ACTION));
		this.aiClient.addAnswer(this.answerWith(ActionType.PASS_TURN));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(6);

		List<ActionType> expected = List.of(ActionType.PUT_ACTION, ActionType.ATTACK_ACTION, ActionType.PASS_TURN);
		assertEquals(expected, this.actionFacade.getPerformedActions());
	}

	// AI-14
	@Test
	void testGivenAnswerThatPassesTheTurn_whenTheDelayEnds_thenTheModelIsNotAskedAgain() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PASS_TURN));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(2);

		assertEquals(List.of(false), this.aiClient.getLockedWhileAsking());
	}

	// AI-16
	@Test
	void testGivenPerformedAction_whenTheModelIsAskedAgain_thenTheNextActionWaitsAnotherDelay() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiClient.addAnswer(this.answerWith(ActionType.ATTACK_ACTION));
		this.aiUsecase.scheduleTurn(this.game);
		this.runScheduledTasks(1);
		this.clock.advance(ACTION_DELAY);

		this.runScheduledTasks(2);

		assertEquals(NOW.plus(ACTION_DELAY.multipliedBy(2)), this.scheduler.getScheduledTime());
	}

	// AI-15
	@ParameterizedTest
	@EnumSource(AiFailure.class)
	void testGivenAnswerWithoutAction_whenTheDelayEnds_thenTheAiPassesItsTurn(AiFailure failure) {
		this.aiClient.addAnswer(AiAnswer.failed(failure));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(2);

		assertEquals(List.of(ActionType.PASS_TURN), this.actionFacade.getPerformedActions());
	}

	// AI-15
	@Test
	void testGivenModelThatThrows_whenTheDelayEnds_thenTheAiPassesItsTurn() {
		this.aiClient.setFailure(new IllegalStateException("model down"));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(2);

		assertEquals(List.of(ActionType.PASS_TURN), this.actionFacade.getPerformedActions());
	}

	// AI-15
	@Test
	void testGivenRejectedAction_whenTheDelayEnds_thenTheAiPassesItsTurn() {
		this.actionFacade.setResult(ActionResult.playerActionFailed(Code.SELECTED_TARGET_IS_PROTECTED));
		this.aiClient.addAnswer(this.answerWith(ActionType.ATTACK_ACTION));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(2);

		List<ActionType> expected = List.of(ActionType.ATTACK_ACTION, ActionType.PASS_TURN);
		assertEquals(expected, this.actionFacade.getPerformedActions());
	}

	// AI-15
	@Test
	void testGivenTurnThatEndedBeforeTheAnswer_whenTheDelayEnds_thenNothingIsPerformed() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiUsecase.scheduleTurn(this.game);
		this.runScheduledTasks(1);
		this.passTurnTo(SEAT_OF_THE_PERSON);

		this.runScheduledTasks(1);

		assertTrue(this.actionFacade.getPerformedActions().isEmpty());
	}

	// AI-15, AI-17
	@Test
	void testGivenGameRemovedBeforeTheAnswer_whenTheDelayEnds_thenNothingIsPerformed() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiUsecase.scheduleTurn(this.game);
		this.runScheduledTasks(1);
		this.gameRepository.delete(this.game.getCode());

		this.runScheduledTasks(1);

		assertTrue(this.actionFacade.getPerformedActions().isEmpty());
	}

	// AI-17
	@Test
	void testGivenGameRemovedBeforeTheRequest_whenRun_thenTheModelIsNotAsked() {
		this.aiUsecase.scheduleTurn(this.game);
		this.gameRepository.delete(this.game.getCode());

		this.runScheduledTasks(1);

		assertTrue(this.aiClient.getLockedWhileAsking().isEmpty());
	}

	// AI-12
	@Test
	void testGivenAnswerWithAnAction_whenTheDelayEnds_thenItsActionAndItsReasoningAreLogged() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(2);

		assertTrue(this.loggedMessages().stream().anyMatch(message -> message.contains(PUT_ANSWER_LOG)));
	}

	// AI-12, AI-15
	@Test
	void testGivenTurnThatEndedBeforeTheAnswer_whenTheDelayEnds_thenTheDiscardedAnswerIsLogged() {
		this.aiClient.addAnswer(this.answerWith(ActionType.PUT_ACTION));
		this.aiUsecase.scheduleTurn(this.game);
		this.runScheduledTasks(1);
		this.passTurnTo(SEAT_OF_THE_PERSON);

		this.runScheduledTasks(1);

		assertTrue(this.loggedMessages().stream().anyMatch(message -> message.contains(PUT_ANSWER_LOG)));
	}

	// AI-12
	@Test
	void testGivenAnswerWithoutAction_whenTheDelayEnds_thenTheReasonToPassIsLogged() {
		this.aiClient.addAnswer(AiAnswer.failed(AiFailure.TIMED_OUT));
		this.aiUsecase.scheduleTurn(this.game);

		this.runScheduledTasks(2);

		assertTrue(this.loggedMessages().stream().anyMatch(message -> message.contains("passes its turn: TIMED_OUT")));
	}

	// One writer at a time per game (docs/constitution.md, section 9)
	@Test
	void testGivenAnswerWithAnAction_whenTheDelayEnds_thenTheActionIsPerformedHoldingTheLockOfTheGame() {
		LockObservingFacade lockObservingFacade = new LockObservingFacade(this.game);
		AiUsecase usecase = this.createUsecase(lockObservingFacade);
		this.aiClient.addAnswer(this.answerWith(ActionType.PASS_TURN));
		usecase.scheduleTurn(this.game);

		this.runScheduledTasks(2);

		assertEquals(List.of(true), lockObservingFacade.getLockedWhilePerforming());
	}

	private AiUsecase createUsecase(PlayerActionFacade facade) {
		AiSettings settings = new AiSettings();
		settings.setActionDelay(ACTION_DELAY);

		AiTurnScheduler turnScheduler = new AiTurnScheduler(this.scheduler, Runnable::run);
		turnScheduler.setClock(this.clock);

		AiUsecase usecase = new AiUsecase(this.gameRepository, facade, settings);
		usecase.setAiClient(this.aiClient);
		usecase.setAiMapper(this.aiMapper);
		usecase.setTurnScheduler(turnScheduler);
		return usecase;
	}

	private void runScheduledTasks(int times) {
		for (int run = 0; run < times; run++) {
			this.scheduler.runScheduledTask();
		}
	}

	private AiAnswer answerWith(ActionType type) {
		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setType(type);
		contextTemplate.setGameCode(this.game.getCode());
		return AiAnswer.of("reasoning", "{\"kind\":\"%s\"}".formatted(type), contextTemplate);
	}

	private List<String> loggedMessages() {
		return this.logAppender.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
	}

	private void passTurnTo(int seat) {
		Turn turn = new Turn(seat, this.game.getRoundNumber());
		new TurnManager().beginTurn(this.game, turn);
	}
}
