package com.dainws.games.crm.usecase.ai;

import java.time.Clock;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;

/** When and on which thread each step of the turn of an AI runs (AI-14, AI-16). */
@Component
public class AiTurnScheduler {
	private final TaskScheduler scheduler;
	private final Executor executor;
	private Clock clock;

	public AiTurnScheduler(TaskScheduler scheduler, @Qualifier("aiExecutor") Executor executor) {
		this.scheduler = scheduler;
		this.executor = executor;
		this.clock = Clock.systemUTC();
	}

	public Instant now() {
		return this.clock.instant();
	}

	/** On a task of its own, so the turns of several AIs never chain in the thread that asked for them. */
	public void runNow(Runnable step) {
		this.scheduler.schedule(step, this.clock.instant());
	}

	/** Off the scheduler, so waiting for the model never holds one of its threads. */
	public void runApart(Runnable step) {
		this.executor.execute(step);
	}

	public void runNotBefore(Runnable step, Instant earliest) {
		Instant now = this.clock.instant();
		Instant runTime = Collections.max(List.of(now, earliest));
		this.scheduler.schedule(step, runTime);
	}

	@Autowired
	public void setClock(Clock clock) {
		this.clock = clock;
	}
}
