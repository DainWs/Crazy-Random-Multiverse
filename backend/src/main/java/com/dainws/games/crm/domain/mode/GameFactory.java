package com.dainws.games.crm.domain.mode;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameMode;
import com.dainws.games.crm.domain.core.GameModeStrategy;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.repositories.GameRepository;

public class GameFactory {
	private final GameRepository gameRepository;
	private final Map<GameMode, Function<Party, GameModeStrategy>> strategyFactories;

	public GameFactory(GameRepository gameRepository) {
		this.gameRepository = gameRepository;
		this.strategyFactories = new HashMap<>();
	}

	public void register(GameMode gameMode, Function<Party, GameModeStrategy> strategyFactory) {
		this.strategyFactories.put(gameMode, strategyFactory);
	}

	public Game createGame(Party party) {
		GameMode gameMode = party.getGameMode();
		if (!this.strategyFactories.containsKey(gameMode)) {
			throw NotFoundException.gameModeNotFound();
		}

		GameModeStrategy strategy = this.strategyFactories.get(gameMode).apply(party);
		Game game = new Game(strategy);
		this.gameRepository.save(game);
		return game;
	}
}
