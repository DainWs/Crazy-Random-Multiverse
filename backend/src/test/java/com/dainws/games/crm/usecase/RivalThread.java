package com.dainws.games.crm.usecase;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

/** Another thread that acts in the middle of what the test does, always at the same moment. */
public class RivalThread implements AutoCloseable {
	private final ExecutorService executor;
	private Future<?> action;

	public RivalThread() {
		this.executor = Executors.newSingleThreadExecutor();
	}

	/** It returns when the task has ended or has to wait for a lock of the test. */
	public void act(Callable<?> task) {
		AtomicReference<Thread> thread = new AtomicReference<>();
		this.action = this.executor.submit(() -> {
			thread.set(Thread.currentThread());
			return task.call();
		});

		while (!this.action.isDone() && !this.isBlocked(thread.get()) && !Thread.currentThread().isInterrupted()) {
			Thread.onSpinWait();
		}
	}

	private boolean isBlocked(Thread thread) {
		return thread != null && thread.getState() == Thread.State.BLOCKED;
	}

	/** It waits until the task has ended, once the test has left its lock, and fails if the task was rejected. */
	public void finish() throws ExecutionException, InterruptedException, TimeoutException {
		int maxSeconds = 5;

		this.action.get(maxSeconds, TimeUnit.SECONDS);
	}

	@Override
	public void close() {
		this.executor.shutdownNow();
	}
}
