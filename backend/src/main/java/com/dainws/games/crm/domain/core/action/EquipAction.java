package com.dainws.games.crm.domain.core.action;

import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.board.Zone;
import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.CombatResult;
import com.dainws.games.crm.domain.core.card.Combatant;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.event.EventDetails;
import com.dainws.games.crm.domain.core.exception.PlayerActionExceptionCode.Code;
import com.dainws.games.crm.domain.core.exception.ZoneExceptionCode;
import com.dainws.games.crm.domain.core.player.Hand;
import com.dainws.games.crm.domain.core.player.Player;

public class EquipAction extends PlayerTurnAction {

	@Override
	protected ActionResult performPlayerAction(ActionContext context) {
		ActionResult checkResult = this.checkContext(context);
		if (!checkResult.isSuccessful()) {
			return checkResult;
		}

		Combatant combatant = this.getTargetCombatantFrom(context);
		Equipment equipment = this.grabEquipmentFromHand(context);
		CombatResult combatResult = combatant.equip(equipment);

		this.logTrace("{} ha sido equipado en el combatiente {}", equipment, combatant);

		if (!combatant.isAlive()) {
			this.logTrace("Card {} died with its equipment", combatant.getCode());
			this.removeDeadTargetFromZone(context);
		}

		EventDetails eventDetails = this.createEventDetailsFrom(context);
		eventDetails.setActionOutcome(ActionOutcome.from(combatResult));
		this.notifyActionEvent(EventCode.PLAYER_EQUIP_CARD, eventDetails);
		context.getGame().update();
		return ActionResult.successful();
	}

	private Combatant getTargetCombatantFrom(ActionContext context) {
		Zone targetZone = context.getTargetZone();
		return targetZone.getCombatant(context.getTargetCoordinate());
	}

	private Equipment grabEquipmentFromHand(ActionContext context) {
		Hand hand = context.getSourcePlayer().getHand();
		CardCode equipmentCode = context.getSourceCard().getCode();

		return (Equipment) hand.grab(equipmentCode);
	}

	private void removeDeadTargetFromZone(ActionContext context) {
		Zone targetZone = context.getTargetZone();
		targetZone.removeCombatant(context.getTargetCoordinate());
	}

	private ActionResult checkContext(ActionContext context) {
		Player sourcePlayer = context.getSourcePlayer();
		Hand playerHand = sourcePlayer.getHand();
		Card card = context.getSourceCard();

		if (!playerHand.contains(card)) {
			return ActionResult.playerActionFailed(Code.SELECTED_CARD_NOT_FOUND);
		}

		if (!card.isType(CardType.EQUIPMENT)) {
			return ActionResult.playerActionFailed(Code.SELECTED_CARD_IS_NOT_EQUIPMENT);
		}

		return this.checkTarget(context);
	}

	private ActionResult checkTarget(ActionContext context) {
		Player sourcePlayer = context.getSourcePlayer();
		Player targetPlayer = context.getTargetPlayer();
		if (!sourcePlayer.equals(targetPlayer)) {
			return ActionResult.playerActionFailed(Code.EQUIP_TARGET_NOT_OWNED);
		}

		Zone targetZone = context.getTargetZone();
		Coordinate targetCoordinate = context.getTargetCoordinate();
		if (!targetZone.isInside(targetCoordinate)) {
			return ActionResult.failed(new ZoneExceptionCode(ZoneExceptionCode.Code.COORDINATE_OUT_OF_BOUNDS));
		}

		if (!targetZone.hasCombatant(targetCoordinate)) {
			return ActionResult.playerActionFailed(Code.SELECTED_TARGET_POSITION_HAS_NONE_COMBATANT);
		}

		return ActionResult.successful();
	}
}
