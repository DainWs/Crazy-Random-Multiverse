package com.dainws.games.crm.usecase;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.action.Action;
import com.dainws.games.crm.domain.core.action.ActionContext;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionResult;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.action.AttackAction;
import com.dainws.games.crm.domain.core.action.EquipAction;
import com.dainws.games.crm.domain.core.action.MoveAction;
import com.dainws.games.crm.domain.core.action.PassTurnAction;
import com.dainws.games.crm.domain.core.action.PutAction;
import com.dainws.games.crm.domain.core.action.SurrenderAction;
import com.dainws.games.crm.domain.repositories.CardRepository;

/** The only door through which an action of a player reaches the game, for a person and for an AI. */
@Component
public class PlayerActionFacade {
	private final CardRepository cardRepository;
	// An action keeps the track of its own run, so each run gets a new one
	private final Map<ActionType, Supplier<Action>> actionFactories;

	public PlayerActionFacade(CardRepository cardRepository) {
		this.cardRepository = cardRepository;
		this.actionFactories = new EnumMap<>(ActionType.class);
		this.actionFactories.put(ActionType.PUT_ACTION, PutAction::new);
		this.actionFactories.put(ActionType.MOVE_ACTION, MoveAction::new);
		this.actionFactories.put(ActionType.ATTACK_ACTION, AttackAction::new);
		this.actionFactories.put(ActionType.EQUIP_ACTION, EquipAction::new);
		this.actionFactories.put(ActionType.SURRENDER_ACTION, SurrenderAction::new);
		this.actionFactories.put(ActionType.PASS_TURN, PassTurnAction::new);
		// TODO Post-MVP (SPELL-4): register UseSpellAction when ActionType has an entry for the spells
	}

	/** The game is the one the caller loaded and locked, so the action runs on the locked instance. */
	public ActionResult perform(Game game, ActionContextTemplate contextTemplate) {
		Action action = this.actionFactories.get(contextTemplate.getType()).get();
		ActionContext context = this.createContext(game, contextTemplate);
		return action.perform(context);
	}

	private ActionContext createContext(Game game, ActionContextTemplate contextTemplate) {
		ActionContext context = new ActionContext();
		context.setGame(game);

		if (contextTemplate.isSourcePlayerRequired()) {
			context.setSourcePlayer(game.getPlayer(contextTemplate.getSourcePlayerCode()));
		}

		if (contextTemplate.isTargetPlayerRequired()) {
			context.setTargetPlayer(game.getPlayer(contextTemplate.getTargetPlayerCode()));
		}

		if (contextTemplate.getSourceCardCode() != null) {
			context.setSourceCard(this.cardRepository.find(contextTemplate.getSourceCardCode()));
		}

		if (contextTemplate.getTargetCardCode() != null) {
			context.setTargetCard(this.cardRepository.find(contextTemplate.getTargetCardCode()));
		}

		context.setSourceCoordinate(contextTemplate.getSourceCoordinate());
		context.setTargetCoordinate(contextTemplate.getTargetCoordinate());
		return context;
	}
}
