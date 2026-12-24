package com.dainws.games.crm.persistence.memory;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;

/** Its games are removed right after they are found, as when another thread removes them before the caller locks them. */
public class RemovedOnFindGameRepository extends MemoryGameRepository {

	@Override
	public Game find(GameCode gameCode) {
		Game game = super.find(gameCode);
		this.delete(gameCode);
		return game;
	}
}
