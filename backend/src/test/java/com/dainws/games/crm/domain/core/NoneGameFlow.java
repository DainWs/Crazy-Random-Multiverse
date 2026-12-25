package com.dainws.games.crm.domain.core;

/** The flow of a mode without consequences, for the tests that only look at the event they cause. */
public class NoneGameFlow implements GameFlow {

	@Override
	public void onStartGame(Game game) {
	}

	@Override
	public void onEndGame(Game game) {
	}

	@Override
	public void onNextTurn(Game game) {
	}

	@Override
	public void onPlayerDie(Game game) {
	}

	@Override
	public void updateGame(Game game) {
	}
}
