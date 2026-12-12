package com.dainws.games.crm.usecase.ai;

import java.time.Instant;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionResult;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.domain.repositories.GameRepository;
import com.dainws.games.crm.usecase.PlayerActionFacade;
import com.dainws.games.crm.usecase.ai.answer.AiAnswer;
import com.dainws.games.crm.usecase.ai.answer.AiFailure;
import com.dainws.games.crm.usecase.ai.prompt.AiPrompt;

/** Plays the turn of the AIs: one action at a time, asked to the model without holding the lock of the game (AI-14). */
@Component
public class AiUsecase {
	private final Logger logger;

	private GameRepository gameRepository;
	private PlayerActionFacade actionFacade;
	private AiSettings settings;
	private AiClient aiClient;
	private AiMapper aiMapper;
	private AiTurnScheduler turnScheduler;

	public AiUsecase(GameRepository gameRepository, PlayerActionFacade actionFacade, AiSettings settings) {
		this.gameRepository = gameRepository;
		this.actionFacade = actionFacade;
		this.settings = settings;
		this.aiClient = new AiClient(settings);
		this.aiMapper = new AiMapper();

		this.logger = LoggerFactory.getLogger(getClass());
	}

	public void scheduleTurn(Game game) {
		if (game.getPlayerWithTurn().isAi()) {
			AiRequest request = new AiRequest(game, game.getTurn(), this.turnScheduler.now());
			this.turnScheduler.runNow(() -> this.startRequest(request));
		}
	}

	private void startRequest(AiRequest request) {
		Optional<AiPrompt> prompt = this.writePrompt(request);
		if (prompt.isPresent()) {
			this.turnScheduler.runApart(() -> this.askModel(request, prompt.get()));
		}
	}

	private Optional<AiPrompt> writePrompt(AiRequest request) {
		Game game = request.getGame();

		// One writer at a time per game (docs/constitution.md, section 9)
		synchronized (game) {
			if (this.isOpen(request)) {
				Player player = game.getPlayerWithTurn();
				AiMenu menu = new AiMenu(game, player);
				AiPrompt prompt = this.aiMapper.toPrompt(game, player, menu);

				return Optional.of(prompt);
			}

			return Optional.empty();
		}
	}

	private void askModel(AiRequest request, AiPrompt prompt) {
		AiAnswer answer = this.ask(request.getGame(), prompt);
		this.logAnswer(prompt, answer);
		Instant earliest = request.getStartedAt()
				.plus(this.settings.getActionDelay());
	
		this.turnScheduler.runNotBefore(() -> this.apply(request, answer), earliest);
	}

	private AiAnswer ask(Game game, AiPrompt prompt) {
		try {
			return this.aiClient.ask(prompt);
		} 
		catch (RuntimeException exception) {
			this.logger.error("The model of game {} failed unexpectedly", game.getCode(), exception);
			return AiAnswer.failed(AiFailure.FAILED);
		}
	}

	private void logAnswer(AiPrompt prompt, AiAnswer answer) {
		if (answer.isReadable()) {
			ActionContextTemplate playerTemplate = prompt.getPlayerTemplate();
			// At trace: the action can name the cards of the hand (docs/constitution.md, section 8)
			this.logger.trace("The AI {} of game {} answers {}: {}", playerTemplate.getSourcePlayerCode(),
					playerTemplate.getGameCode(), answer.getAction(), answer.getReasoning());
		}
	}

	private void apply(AiRequest request, AiAnswer answer) {
		Game game = request.getGame();

		synchronized (game) {
			if (this.isOpen(request)) {
				this.applyAnswer(request, answer);
			} else {
				this.logger.info("Discarded the answer of the AI for game {}: its turn is over", game.getCode());
			}
		}
	}

	private boolean isOpen(AiRequest request) {
		Game game = request.getGame();
		boolean exists = this.gameRepository.exists(game.getCode()); 
		boolean isTurn = game.isInProgressWithTurn(request.getTurn());
		return exists && isTurn;
	}

	private void applyAnswer(AiRequest request, AiAnswer answer) {
		if (answer.isReadable()) {
			this.performAnswer(request, answer);
		} else {
			this.passTurn(request.getGame(), answer.getFailure().name());
		}
	}

	private void performAnswer(AiRequest request, AiAnswer answer) {
		Game game = request.getGame();
		ActionContextTemplate contextTemplate = answer.getTemplate();
		ActionResult result = this.actionFacade.perform(contextTemplate);
		if (result.isSuccessful()) {
			this.continueTurn(request, contextTemplate);
		} else {
			this.passTurn(game, result.getExceptionCode().value());
		}
	}

	private void continueTurn(AiRequest request, ActionContextTemplate contextTemplate) {
		Game game = request.getGame();
		ActionType type = contextTemplate.getType();

		if (type != ActionType.PASS_TURN && game.isInProgressWithTurn(request.getTurn())) {
			AiRequest nextRequest = new AiRequest(game, request.getTurn(), this.turnScheduler.now());
			this.turnScheduler.runNow(() -> this.startRequest(nextRequest));
		}
	}

	private void passTurn(Game game, String reason) {
		Player player = game.getPlayerWithTurn();
		PlayerCode playerCode = player.getPlayerCode();
		GameCode gameCode = game.getCode();
		this.logger.warn("The AI {} of game {} passes its turn: {}", playerCode, gameCode, reason);

		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setType(ActionType.PASS_TURN);
		contextTemplate.setGameCode(game.getCode());
		contextTemplate.setSourcePlayerCode(player.getPlayerCode());

		ActionResult result = this.actionFacade.perform(contextTemplate);

		if (!result.isSuccessful()) {
			this.logger.warn("The AI {} of game {} could not pass its turn: {}", 
					playerCode, gameCode, result.getExceptionCode());
		}
	}

	public void setAiClient(AiClient aiClient) {
		this.aiClient = aiClient;
	}

	public void setAiMapper(AiMapper aiMapper) {
		this.aiMapper = aiMapper;
	}

	@Autowired
	public void setTurnScheduler(AiTurnScheduler turnScheduler) {
		this.turnScheduler = turnScheduler;
	}
}
