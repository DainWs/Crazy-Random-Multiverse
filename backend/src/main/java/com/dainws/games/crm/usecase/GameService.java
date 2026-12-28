package com.dainws.games.crm.usecase;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.GameLifeCycle;
import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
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

	public Game loadPartyGame(Party party) throws NotAllowedException {
		this.logger.trace("Creating game for party {}", party.getCode());

		Game game = this.createGame(party);

		// One writer at a time per game (docs/constitution.md, section 9): a player can confirm before this ends
		synchronized (game) {
			this.gameLifeCycle.register(game, this::loadGameForUsers);
			this.gameLifeCycle.startLoading(game);
		}

		return game;
	}

	// PARTY-9, UPLOAD-2: another start or a deck that arrives now is rejected, so the party has one game and its deck
	private Game createGame(Party party) throws NotAllowedException {
		synchronized (party) {
			party.ensureCanStart();

			Game game = this.gameFactory.createGame(party);
			party.setCurrentGame(game.getCode());
			return game;
		}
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

	public boolean exists(GameCode gameCode) {
		return this.gameRepository.exists(gameCode);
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
