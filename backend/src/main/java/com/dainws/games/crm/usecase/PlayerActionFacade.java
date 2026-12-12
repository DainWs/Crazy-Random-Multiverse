package com.dainws.games.crm.usecase;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

import com.dainws.games.crm.domain.core.action.Action;
import com.dainws.games.crm.domain.core.action.ActionContext;
import com.dainws.games.crm.domain.core.action.ActionContextFactory;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionResult;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.action.AttackAction;
import com.dainws.games.crm.domain.core.action.EquipAction;
import com.dainws.games.crm.domain.core.action.MoveAction;
import com.dainws.games.crm.domain.core.action.PassTurnAction;
import com.dainws.games.crm.domain.core.action.PutAction;
import com.dainws.games.crm.domain.core.action.SurrenderAction;

/** The only door through which an action of a player reaches the game, for a person and for an AI. */
@Component
public class PlayerActionFacade {
	private final ActionContextFactory contextFactory;
	// An action keeps the track of its own run, so each run gets a new one
	private final Map<ActionType, Supplier<Action>> actionFactories;

	public PlayerActionFacade(ActionContextFactory actionContextFactory) {
		this.contextFactory = actionContextFactory;
		this.actionFactories = new EnumMap<>(ActionType.class);
		this.actionFactories.put(ActionType.PUT_ACTION, PutAction::new);
		this.actionFactories.put(ActionType.MOVE_ACTION, MoveAction::new);
		this.actionFactories.put(ActionType.ATTACK_ACTION, AttackAction::new);
		this.actionFactories.put(ActionType.EQUIP_ACTION, EquipAction::new);
		this.actionFactories.put(ActionType.SURRENDER_ACTION, SurrenderAction::new);
		this.actionFactories.put(ActionType.PASS_TURN, PassTurnAction::new);
		// TODO Post-MVP (SPELL-4): register UseSpellAction when ActionType has an entry for the spells
	}

	public ActionResult perform(ActionContextTemplate contextTemplate) {
		Action action = this.actionFactories.get(contextTemplate.getType()).get();
		ActionContext context = this.contextFactory.createContextFromTemplate(contextTemplate);
		return action.perform(context);
	}
}
