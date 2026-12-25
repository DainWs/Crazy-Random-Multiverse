package com.dainws.games.crm.usecase;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.GameLifeCycle;
import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.domain.mode.GameFactory;
import com.dainws.games.crm.domain.repositories.GameRepository;
import com.dainws.games.crm.domain.repositories.PartyRepository;
import com.dainws.games.crm.usecase.exception.AccessDeniedException;

@Service
public class GameService {

	private Logger logger;

	private GameFactory gameFactory;
	private GameLifeCycle gameLifeCycle;
	private GameRepository gameRepository;
	private PartyRepository partyRepository;

	public GameService(GameLifeCycle gameLifeCycle, GameRepository gameRepository, GameFactory gameFactory) {
		this.logger = LoggerFactory.getLogger(getClass());
		this.gameLifeCycle = gameLifeCycle;
		this.gameRepository = gameRepository;
		this.gameFactory = gameFactory;
	}

	public Game loadPartyGame(Party party) {
		this.logger.trace("Creating game for party {}", party.getCode());

		Game game = this.gameFactory.createGame(party);
		party.setCurrentGame(game.getCode());

		// One writer at a time per game (docs/constitution.md, section 9): a player can confirm before this ends
		synchronized (game) {
			this.gameLifeCycle.register(game, this::loadGameForUsers);
			this.gameLifeCycle.startLoading(game);
		}

		return game;
	}

	// AI-13: an AI has nothing to download, so the game does not wait for it
	private boolean loadGameForUsers(Player player) {
		return player instanceof UserPlayer userPlayer && !userPlayer.isAi();
	}

	public void loadCompleteFor(GameCode gameCode, PlayerCode playerCode) {
		Game game = this.gameRepository.find(gameCode);
		if (game.getPlayer(playerCode) == null) {
			throw AccessDeniedException.wrongGame();
		}
		synchronized (game) {
			this.gameLifeCycle.loadCompleteFor(game, playerCode);
		}
	}
	
	@EventListener
	public void updateEventGame(Event event) {
		if (event.getCode() != EventCode.PLAYER_DIE) {
			return;
		}

		Game game = event.getDetails().getGame();
		if (game.inStatus(Status.IN_PROGRESS)) {
			this.gameLifeCycle.updateGameProgress(game);
		}
	}

	public void eliminate(User user) {
		Optional<Game> activeGame = this.findActiveGameOf(user);
		if (activeGame.isEmpty()) {
			return;
		}

		Game game = activeGame.get();
		Player player = game.getPlayer(PlayerCode.from(user.getCode().text()));
		if (player != null) {
			synchronized (game) {
				this.gameLifeCycle.eliminate(game, player);
			}
		}
	}

	public Game getActiveGame(GameCode gameCode) {
		return this.gameRepository.find(gameCode);
	}

	public Optional<Game> findActiveGameOf(User user) {
		if (!this.partyRepository.hasPartyWhereUserIsMember(user)) {
			return Optional.empty();
		}

		Party party = this.partyRepository.findPartyWhereUserIsMember(user.getCode());
		GameCode gameCode = party.getCurrentGame();
		if (!this.gameRepository.exists(gameCode)) {
			return Optional.empty();
		}

		Game game = this.gameRepository.find(gameCode);
		if (!game.inStatus(Status.LOADING) && !game.inStatus(Status.IN_PROGRESS)) {
			return Optional.empty();
		}

		return Optional.of(game);
	}

	@Autowired
	public void setPartyRepository(PartyRepository partyRepository) {
		this.partyRepository = partyRepository;
	}
}
