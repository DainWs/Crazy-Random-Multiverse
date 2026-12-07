package com.dainws.games.crm.controller.events;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.services.ManualTaskScheduler;
import com.dainws.games.crm.usecase.RecordingPlayerActionFacade;
import com.dainws.games.crm.usecase.ai.AiSettings;
import com.dainws.games.crm.usecase.ai.AiTurnScheduler;
import com.dainws.games.crm.usecase.ai.AiUsecase;

class AiEventControllerTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

	ManualTaskScheduler scheduler;
	AiEventController controller;
	Game game;

	@BeforeEach
	void beforeEach() {
		MemoryGameRepository gameRepository = new MemoryGameRepository();
		this.scheduler = new ManualTaskScheduler();
		AiTurnScheduler turnScheduler = new AiTurnScheduler(this.scheduler, Runnable::run);
		turnScheduler.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
		AiUsecase aiUsecase = new AiUsecase(gameRepository, new RecordingPlayerActionFacade(), new AiSettings());
		aiUsecase.setTurnScheduler(turnScheduler);
		this.controller = new AiEventController(aiUsecase);

		UserPlayer ai = new UserPlayer(new User("ai-1", "IA 1", UserPlatform.AI));
		UserPlayer person = new UserPlayer(new User("user-1", "Name", UserPlatform.WEB));
		this.game = new GameBuilder().withPlayers(ai, person).build();
		gameRepository.save(this.game);
	}

	// AI-16
	@Test
	void testGivenTurnOfAnAi_whenTurnChange_thenItsActionIsScheduled() {
		this.controller.handleEvent(new Event(EventCode.TURN_CHANGE, this.game));

		assertTrue(this.scheduler.hasScheduledTask());
	}

	// AI-16
	@Test
	void testGivenTurnOfAnAi_whenAnotherEvent_thenNothingIsScheduled() {
		this.controller.handleEvent(new Event(EventCode.ROUND_CHANGE, this.game));

		assertFalse(this.scheduler.hasScheduledTask());
	}
}
