package com.dainws.games.crm.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.Turn;
import com.dainws.games.crm.domain.core.TurnManager;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.player.PlayerActionFacade;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.usecase.LockObservingFacade;
import com.dainws.games.crm.usecase.RecordingPlayerActionFacade;
import com.dainws.games.crm.usecase.dto.ActionType;

class AiServiceTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private static final Duration ACTION_DELAY = Duration.ofSeconds(1);
	private static final int SEAT_OF_THE_PERSON = 1;

	MemoryGameRepository gameRepository;
	RecordingPlayerActionFacade actionFacade;
	ManualTaskScheduler scheduler;
	AiService aiService;
	Game game;

	@BeforeEach
	void beforeEach() {
		this.gameRepository = new MemoryGameRepository();
		this.actionFacade = new RecordingPlayerActionFacade();
		this.scheduler = new ManualTaskScheduler();
		this.aiService = this.createService(this.actionFacade);

		UserPlayer ai = new UserPlayer(new User("ai-1", "IA 1", UserPlatform.AI));
		UserPlayer person = new UserPlayer(new User("user-1", "Name", UserPlatform.WEB));
		this.game = new GameBuilder().withPlayers(ai, person).build();
		this.gameRepository.save(this.game);
	}

	// AI-16
	@Test
	void testGivenTurnOfAnAi_whenTurnChange_thenItsActionIsScheduledAfterTheDelay() {
		this.aiService.scheduleTurnOfAi(new Event(EventCode.TURN_CHANGE, this.game));

		assertEquals(NOW.plus(ACTION_DELAY), this.scheduler.getScheduledTime());
	}

	// AI-15
	@Test
	void testGivenScheduledTurnOfAnAi_whenTheDelayEnds_thenTheAiPassesItsTurn() {
		this.aiService.scheduleTurnOfAi(new Event(EventCode.TURN_CHANGE, this.game));

		this.scheduler.runScheduledTask();

		assertEquals(List.of(ActionType.PASS_TURN), this.actionFacade.getPerformedActions());
	}

	// AI-16
	@Test
	void testGivenTurnOfAPerson_whenTurnChange_thenNothingIsScheduled() {
		this.passTurnTo(SEAT_OF_THE_PERSON);

		this.aiService.scheduleTurnOfAi(new Event(EventCode.TURN_CHANGE, this.game));

		assertFalse(this.scheduler.hasScheduledTask());
	}

	// AI-16
	@Test
	void testGivenTurnOfAnAi_whenAnotherEvent_thenNothingIsScheduled() {
		this.aiService.scheduleTurnOfAi(new Event(EventCode.ROUND_CHANGE, this.game));

		assertFalse(this.scheduler.hasScheduledTask());
	}

	// AI-15
	@Test
	void testGivenTurnThatEndedBeforeTheDelay_whenTheDelayEnds_thenNothingIsPerformed() {
		this.aiService.scheduleTurnOfAi(new Event(EventCode.TURN_CHANGE, this.game));
		this.passTurnTo(SEAT_OF_THE_PERSON);

		this.scheduler.runScheduledTask();

		assertTrue(this.actionFacade.getPerformedActions().isEmpty());
	}

	// AI-17
	@Test
	void testGivenGameRemovedBeforeTheDelay_whenTheDelayEnds_thenNothingIsPerformed() {
		this.aiService.scheduleTurnOfAi(new Event(EventCode.TURN_CHANGE, this.game));
		this.gameRepository.delete(this.game.getCode());

		this.scheduler.runScheduledTask();

		assertTrue(this.actionFacade.getPerformedActions().isEmpty());
	}

	// One writer at a time per game (docs/constitution.md, section 9)
	@Test
	void testGivenScheduledTurnOfAnAi_whenTheDelayEnds_thenTheTurnIsPassedHoldingTheLockOfTheGame() {
		LockObservingFacade lockObservingFacade = new LockObservingFacade(this.game);
		AiService service = this.createService(lockObservingFacade);
		service.scheduleTurnOfAi(new Event(EventCode.TURN_CHANGE, this.game));

		this.scheduler.runScheduledTask();

		assertEquals(List.of(true), lockObservingFacade.getLockedWhilePerforming());
	}

	private AiService createService(PlayerActionFacade facade) {
		AiService service = new AiService(this.gameRepository, facade, this.scheduler);
		service.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
		service.setActionDelay(ACTION_DELAY);
		return service;
	}

	private void passTurnTo(int seat) {
		Turn turn = new Turn(seat, this.game.getRoundNumber());
		new TurnManager().beginTurn(this.game, turn);
	}
}
