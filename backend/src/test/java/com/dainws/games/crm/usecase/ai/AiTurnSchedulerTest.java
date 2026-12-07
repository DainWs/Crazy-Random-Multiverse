package com.dainws.games.crm.usecase.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.services.ManualTaskScheduler;

class AiTurnSchedulerTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private static final Duration DELAY = Duration.ofSeconds(1);

	ManualTaskScheduler scheduler;
	AiTurnScheduler turnScheduler;

	@BeforeEach
	void beforeEach() {
		this.scheduler = new ManualTaskScheduler();
		this.turnScheduler = new AiTurnScheduler(this.scheduler, Runnable::run);
		this.turnScheduler.setClock(new AdjustableClock(NOW));
	}

	// AI-14
	@Test
	void testGivenStep_whenRunNow_thenItIsScheduledAtTheCurrentTime() {
		this.turnScheduler.runNow(() -> {
		});

		assertEquals(NOW, this.scheduler.getScheduledTime());
	}

	@Test
	void testGivenStep_whenRunApart_thenTheExecutorRunsIt() {
		AtomicBoolean hasRun = new AtomicBoolean();

		this.turnScheduler.runApart(() -> hasRun.set(true));

		assertTrue(hasRun.get());
	}

	// AI-16
	@Test
	void testGivenEarliestTimeInTheFuture_whenRunNotBefore_thenItIsScheduledAtTheEarliestTime() {
		this.turnScheduler.runNotBefore(() -> {
		}, NOW.plus(DELAY));

		assertEquals(NOW.plus(DELAY), this.scheduler.getScheduledTime());
	}

	// AI-16
	@Test
	void testGivenEarliestTimeInThePast_whenRunNotBefore_thenItIsScheduledAtTheCurrentTime() {
		this.turnScheduler.runNotBefore(() -> {
		}, NOW.minus(DELAY));

		assertEquals(NOW, this.scheduler.getScheduledTime());
	}
}
