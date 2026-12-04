package com.dainws.games.crm.services;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.Turn;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionResult;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.core.player.PlayerActionFacade;
import com.dainws.games.crm.domain.repositories.GameRepository;

/** Plays the turn of the AIs. Until Phase 14.2 the AI asks no model and passes its turn (AI-15). */
@Service
public class AiService {
	private final Logger logger;

	private GameRepository gameRepository;
	private PlayerActionFacade actionFacade;
	private TaskScheduler scheduler;
	private Clock clock;

	@Value("${crm.ai.action-delay}")
	private Duration actionDelay;

	public AiService(GameRepository gameRepository, PlayerActionFacade actionFacade, TaskScheduler scheduler) {
		this.gameRepository = gameRepository;
		this.actionFacade = actionFacade;
		this.scheduler = scheduler;
		this.clock = Clock.systemUTC();

		this.logger = LoggerFactory.getLogger(getClass());
	}

	/**
	 * AI-16: the turn is passed on a task after the delay and outside the lock of the action that started it, so the
	 * turns of several AIs in a row never chain inside one thread.
	 */
	@EventListener
	public void scheduleTurnOfAi(Event event) {
		if (event.getCode() != EventCode.TURN_CHANGE) {
			return;
		}

		Game game = event.getDetails().getGame();
		if (!this.isAi(game.getPlayerWithTurn())) {
			return;
		}

		Turn turn = game.getTurn();
		Instant actionTime = this.clock.instant().plus(this.actionDelay);
		this.scheduler.schedule(() -> this.passTurn(game, turn), actionTime);
	}

	private boolean isAi(Player player) {
		return player instanceof UserPlayer userPlayer && userPlayer.isAi();
	}

	private void passTurn(Game game, Turn turn) {
		// One writer at a time per game (docs/constitution.md, section 9)
		synchronized (game) {
			if (this.isStillTheTurn(game, turn)) {
				Player player = game.getPlayerWithTurn();
				ActionContextTemplate contextTemplate = this.createPassTurnTemplate(game, player);
				ActionResult result = this.actionFacade.playerPassTurn(contextTemplate);
				this.logRejection(game, player, result);
			}
		}
	}

	private boolean isStillTheTurn(Game game, Turn turn) {
		return this.gameRepository.exists(game.getCode())
				&& game.inStatus(Status.IN_PROGRESS)
				&& game.getTurn().equals(turn);
	}

	private ActionContextTemplate createPassTurnTemplate(Game game, Player player) {
		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setGameCode(game.getCode());
		contextTemplate.setSourcePlayerCode(player.getPlayerCode());
		return contextTemplate;
	}

	private void logRejection(Game game, Player player, ActionResult result) {
		if (!result.isSuccessful()) {
			this.logger.warn("The AI {} of game {} could not pass its turn: {}", player.getPlayerCode(), game.getCode(),
					result.getExceptionCode());
		}
	}

	@Autowired
	public void setClock(Clock clock) {
		this.clock = clock;
	}

	public void setActionDelay(Duration actionDelay) {
		this.actionDelay = actionDelay;
	}
}
