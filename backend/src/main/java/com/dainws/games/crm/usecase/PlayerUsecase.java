package com.dainws.games.crm.usecase;

import org.springframework.stereotype.Component;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionResult;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.domain.repositories.GameRepository;
import com.dainws.games.crm.services.exception.AccessDeniedException;
import com.dainws.games.crm.usecase.dto.ActionType;

@Component
public class PlayerUsecase {

	private PlayerActionFacade actionFacade;
	private GameRepository gameRepository;

	public PlayerUsecase(PlayerActionFacade playerActionFacade, GameRepository gameRepository) {
		this.actionFacade = playerActionFacade;
		this.gameRepository = gameRepository;
	}

	public ActionResult performAction(User user, ActionType type, ActionContextTemplate contextTemplate) {
		PlayerCode userPlayerCode = user.getCode().toPlayerCode();
		if (!userPlayerCode.equals(contextTemplate.getSourcePlayerCode())) {
			throw AccessDeniedException.identityMismatch();
		}

		Game game = this.gameRepository.find(contextTemplate.getGameCode());
		if (game.getPlayer(userPlayerCode) == null) {
			throw AccessDeniedException.wrongGame();
		}

		if (this.hasTargetOutsideGame(game, contextTemplate)) {
			throw NotFoundException.playerNotFound();
		}

		// One writer at a time per game (docs/constitution.md, section 9)
		synchronized (game) {
			return this.actionFacade.perform(type, contextTemplate);
		}
	}

	private boolean hasTargetOutsideGame(Game game, ActionContextTemplate contextTemplate) {
		PlayerCode targetPlayerCode = contextTemplate.getTargetPlayerCode();
		return targetPlayerCode != null && game.getPlayer(targetPlayerCode) == null;
	}
}
