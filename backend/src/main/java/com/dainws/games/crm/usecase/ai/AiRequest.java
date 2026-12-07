package com.dainws.games.crm.usecase.ai;

import java.time.Instant;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.Turn;

/** One action asked to the model: the game and turn it is for, and when the turn started or the last action was applied (AI-16). */
public record AiRequest(Game game, Turn turn, Instant startedAt) {
}
