package com.dainws.games.crm.usecase;

import java.util.Optional;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.mode.GameFactory;
import com.dainws.games.crm.domain.repositories.GameRepository;

/** Removes the game right after finding it, as another thread can do before the caller locks it. */
public class RemovingGameService extends GameService {
	private final GameRepository removableGames;

	public RemovingGameService(GameRepository gameRepository) {
		super(null, gameRepository, new GameFactory(gameRepository));
		this.removableGames = gameRepository;
	}

	@Override
	public Optional<Game> findActiveGameOf(User user) {
		Optional<Game> game = super.findActiveGameOf(user);
		if (game.isPresent()) {
			this.removableGames.delete(game.get().getCode());
		}

		return game;
	}
}
