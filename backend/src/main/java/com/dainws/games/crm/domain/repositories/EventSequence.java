package com.dainws.games.crm.domain.repositories;

import com.dainws.games.crm.domain.core.GameCode;

public interface EventSequence {
	int next(GameCode gameCode);

	int current(GameCode gameCode);
}
