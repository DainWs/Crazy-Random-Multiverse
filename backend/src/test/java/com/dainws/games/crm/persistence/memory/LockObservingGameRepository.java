package com.dainws.games.crm.persistence.memory;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;

/** Observes whether the lock of the game is held while the game is deleted. */
public class LockObservingGameRepository extends MemoryGameRepository {
	private final Game game;
	private final List<Boolean> lockedWhileDeleting;

	public LockObservingGameRepository(Game game) {
		this.game = game;
		this.lockedWhileDeleting = new CopyOnWriteArrayList<>();
	}

	@Override
	public void delete(GameCode gameCode) {
		this.lockedWhileDeleting.add(Thread.holdsLock(this.game));
		super.delete(gameCode);
	}

	public List<Boolean> getLockedWhileDeleting() {
		return List.copyOf(this.lockedWhileDeleting);
	}
}
