package com.dainws.games.crm.usecase.ai;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.Turn;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionResult;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.repositories.GameRepository;
import com.dainws.games.crm.usecase.PlayerActionFacade;

/** Plays the turn of the AIs: one action at a time, asked to the model without holding the lock of the game (AI-14). */
@Component
public class AiUsecase {
	private final Logger logger;

	private GameRepository gameRepository;
	private PlayerActionFacade actionFacade;
	private AiClient aiClient;
	private TaskScheduler scheduler;
	private Executor executor;
	private Clock clock;

	@Value("${crm.ai.action-delay}")
	private Duration actionDelay;

	public AiUsecase(GameRepository gameRepository, PlayerActionFacade actionFacade, AiClient aiClient) {
		this.gameRepository = gameRepository;
		this.actionFacade = actionFacade;
		this.aiClient = aiClient;
		this.clock = Clock.systemUTC();

		this.logger = LoggerFactory.getLogger(getClass());
	}

	/** Starts the turn of an AI on a task, so the turns of several AIs never chain in the thread of the event. */
	public void scheduleTurn(Game game) {
		if (game.getPlayerWithTurn().isAi()) {
			Instant now = this.clock.instant();
			AiRequest request = new AiRequest(game, game.getTurn(), now);
			this.scheduler.schedule(() -> this.startRequest(request), now);
		}
	}

	private void startRequest(AiRequest request) {
		Optional<AiPrompt> prompt = this.writePrompt(request);
		if (prompt.isPresent()) {
			AiPrompt aiPrompt = prompt.get();
			this.executor.execute(() -> this.askModel(request, aiPrompt));
		}
	}

	private Optional<AiPrompt> writePrompt(AiRequest request) {
		Game game = request.getGame();
		Optional<AiPrompt> prompt = Optional.empty();
		// One writer at a time per game (docs/constitution.md, section 9)
		synchronized (game) {
			if (this.isOpen(request)) {
				Player player = game.getPlayerWithTurn();
				prompt = Optional.of(this.aiClient.write(game, player, new AiMenu(game, player)));
			}
		}

		return prompt;
	}

	private void askModel(AiRequest request, AiPrompt prompt) {
		AiAnswer answer = this.ask(request.getGame(), prompt);
		Instant earliest = request.getStartedAt().plus(this.actionDelay);
		Instant applyTime = Collections.max(List.of(this.clock.instant(), earliest));
		this.scheduler.schedule(() -> this.apply(request, answer), applyTime);
	}

	private AiAnswer ask(Game game, AiPrompt prompt) {
		AiAnswer answer;
		try {
			answer = this.aiClient.ask(prompt);
		} catch (RuntimeException exception) {
			this.logger.error("The model of game {} failed unexpectedly", game.getCode(), exception);
			answer = AiAnswer.failed(AiFailure.FAILED);
		}

		return answer;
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
		return this.gameRepository.exists(game.getCode()) && game.isInProgressWithTurn(request.getTurn());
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
		this.logger.trace("The AI {} of game {} answers {}: {}", game.getPlayerWithTurn().getPlayerCode(), game.getCode(),
				contextTemplate.getType(), answer.getReasoning());

		ActionResult result = this.actionFacade.perform(contextTemplate);
		if (result.isSuccessful()) {
			this.continueTurn(request, contextTemplate);
		} else {
			this.passTurn(game, result.getExceptionCode().value());
		}
	}

	private void continueTurn(AiRequest request, ActionContextTemplate contextTemplate) {
		Game game = request.getGame();
		boolean isTurnOver = contextTemplate.getType() == ActionType.PASS_TURN || !game.isInProgressWithTurn(request.getTurn());
		if (!isTurnOver) {
			Instant now = this.clock.instant();
			AiRequest nextRequest = new AiRequest(game, request.getTurn(), now);
			this.scheduler.schedule(() -> this.startRequest(nextRequest), now);
		}
	}

	private void passTurn(Game game, String reason) {
		Player player = game.getPlayerWithTurn();
		this.logger.warn("The AI {} of game {} passes its turn: {}", player.getPlayerCode(), game.getCode(), reason);

		ActionContextTemplate contextTemplate = this.createPassTurnTemplate(game, player);
		ActionResult result = this.actionFacade.perform(contextTemplate);
		this.logRejection(game, player, result);
	}

	private ActionContextTemplate createPassTurnTemplate(Game game, Player player) {
		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setType(ActionType.PASS_TURN);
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
	public void setScheduler(TaskScheduler scheduler) {
		this.scheduler = scheduler;
	}

	@Autowired
	public void setExecutor(@Qualifier("aiExecutor") Executor executor) {
		this.executor = executor;
	}

	@Autowired
	public void setClock(Clock clock) {
		this.clock = clock;
	}

	public void setActionDelay(Duration actionDelay) {
		this.actionDelay = actionDelay;
	}
}
