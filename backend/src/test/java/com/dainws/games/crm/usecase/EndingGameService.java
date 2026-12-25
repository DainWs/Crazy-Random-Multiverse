package com.dainws.games.crm.usecase;

import java.util.Optional;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.GameStatusSetter;
import com.dainws.games.crm.domain.mode.GameFactory;
import com.dainws.games.crm.domain.repositories.GameRepository;

/** Ends the game right after finding it, as another thread can do before the caller locks it. */
public class EndingGameService extends GameService {

	public EndingGameService(GameRepository gameRepository) {
		super(null, gameRepository, new GameFactory(gameRepository));
	}

	@Override
	public Optional<Game> findActiveGameOf(User user) {
		Optional<Game> game = super.findActiveGameOf(user);
		if (game.isPresent()) {
			GameStatusSetter.setStatus(game.get(), Status.ENDED);
		}

		return game;
	}
}
