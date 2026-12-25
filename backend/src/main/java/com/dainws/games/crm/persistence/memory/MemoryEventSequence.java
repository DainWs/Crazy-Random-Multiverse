package com.dainws.games.crm.persistence.memory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.repositories.EventSequence;

public class MemoryEventSequence implements EventSequence {
	private Map<GameCode, AtomicInteger> sequences;

	public MemoryEventSequence() {
		this.sequences = new ConcurrentHashMap<>();
	}

	@Override
	public int next(GameCode gameCode) {
		return this.counterOf(gameCode).incrementAndGet();
	}

	public void remove(GameCode gameCode) {
		this.sequences.remove(gameCode);
	}

	@Override
	public int current(GameCode gameCode) {
		return this.counterOf(gameCode).get();
	}

	private AtomicInteger counterOf(GameCode gameCode) {
		return this.sequences.computeIfAbsent(gameCode, code -> new AtomicInteger());
	}
}
