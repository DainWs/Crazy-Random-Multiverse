package com.dainws.games.crm.domain.core;

public interface GameFlow {

	void onStartGame(Game game);

	void onEndGame(Game game);

	void onNextTurn(Game game);

	void onPlayerDie(Game game);

	void updateGame(Game game);

}
