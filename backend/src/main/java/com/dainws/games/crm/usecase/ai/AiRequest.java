package com.dainws.games.crm.usecase.ai;

import java.time.Instant;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.Turn;

/** One action asked to the model: the game and turn it is for, and when the turn started or the last action was applied (AI-16). */
public class AiRequest {
	private final Game game;
	private final Turn turn;
	private final Instant startedAt;

	public AiRequest(Game game, Turn turn, Instant startedAt) {
		this.game = game;
		this.turn = turn;
		this.startedAt = startedAt;
	}

	public Game getGame() {
		return this.game;
	}

	public Turn getTurn() {
		return this.turn;
	}

	public Instant getStartedAt() {
		return this.startedAt;
	}
}
