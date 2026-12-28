package com.dainws.games.crm.domain.core.action;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.builder.CardBuilder;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.board.Zone;
import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.Combatant;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.event.EventDetails;
import com.dainws.games.crm.domain.core.event.EventPublisherMonitor;
import com.dainws.games.crm.domain.core.exception.ExceptionCode;
import com.dainws.games.crm.domain.core.exception.GameException;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.PlayerActionExceptionCode;
import com.dainws.games.crm.domain.core.exception.PlayerActionExceptionCode.Code;
import com.dainws.games.crm.domain.core.exception.ZoneExceptionCode;
import com.dainws.games.crm.domain.core.player.Hand;
import com.dainws.games.crm.domain.core.player.Player;

class EquipActionTest extends PlayerTurnActionTest {

	private static final int OUTSIDE_INDEX = 100;
	private static final long DEADLY_PIECE_CODE = 1L;
	private static final double DEADLY_HEALTH = -1_000_000;

	private final EventPublisherMonitor eventMonitor = new EventPublisherMonitor();

	@Test
	void testGivenContext_whenPerform_thenCombatantHasTheEquipment() throws GameException {
		ActionContext actionContext = this.createActionContext();

		this.createPlayerTurnAction().perform(actionContext);

		Zone targetZone = actionContext.getTargetZone();
		Coordinate targetCoordinate = actionContext.getTargetCoordinate();
		Combatant combatant = targetZone.getCombatant(targetCoordinate);
		assertThat(combatant.getEquipment()).hasSize(1);
	}

	// HAND-2
	@Test
	void testGivenContext_whenPerform_thenEquipmentLeavesTheHand() throws GameException {
		ActionContext actionContext = this.createActionContext();

		this.createPlayerTurnAction().perform(actionContext);

		Hand hand = actionContext.getSourcePlayer().getHand();
		boolean isEquipmentInHand = hand.contains(actionContext.getSourceCard());
		assertThat(isEquipmentInHand).isFalse();
	}

	// EQUIP-4
	@Test
	void testGivenCombatantWithEquipment_whenPerformWithAnotherPiece_thenCombatantHasBothPieces() throws GameException {
		ActionContext actionContext = this.createActionContext();
		this.createPlayerTurnAction().perform(actionContext);
		Equipment anotherPiece = new CardBuilder().buildFullValidEquipment();
		actionContext.getSourcePlayer().getHand().addCard(anotherPiece);
		actionContext.setSourceCard(anotherPiece);

		this.createPlayerTurnAction().perform(actionContext);

		Zone targetZone = actionContext.getTargetZone();
		Coordinate targetCoordinate = actionContext.getTargetCoordinate();
		Combatant combatant = targetZone.getCombatant(targetCoordinate);
		assertThat(combatant.getEquipment()).hasSize(2);
	}

	// EQUIP-5, COMBAT-7
	@Test
	void testGivenEquipmentThatTakesAllTheHealth_whenPerform_thenTheCardLeavesTheZone() throws GameException {
		ActionContext actionContext = this.createActionContextWithDeadlyEquipment();

		this.createPlayerTurnAction().perform(actionContext);

		assertFalse(actionContext.getTargetZone().hasCombatant(actionContext.getTargetCoordinate()));
	}

	// EQUIP-5, CON-21
	@Test
	void testGivenEquipmentThatTakesAllTheHealth_whenPerform_thenTheEventSaysTheCardIsDead() throws GameException {
		ActionContext actionContext = this.createActionContextWithDeadlyEquipment();

		this.createPlayerTurnAction().perform(actionContext);

		EventDetails eventDetails = this.eventMonitor.getPublishedEvents().get(0).getDetails();
		assertTrue(eventDetails.getActionOutcome().isTargetDead());
	}

	// EQUIP-5
	@Test
	void testGivenEquipmentThatTakesAllTheHealth_whenPerform_thenEquipmentLeavesTheHand() throws GameException {
		ActionContext actionContext = this.createActionContextWithDeadlyEquipment();

		this.createPlayerTurnAction().perform(actionContext);

		Hand hand = actionContext.getSourcePlayer().getHand();
		assertFalse(hand.contains(actionContext.getSourceCard()));
	}

	@Test
	void testGivenCardOutsideTheHand_whenPerform_thenCodeIsCardNotFound() throws GameException {
		ActionContext actionContext = this.createActionContext();
		actionContext.getSourcePlayer().getHand().remove(actionContext.getSourceCard());

		ExceptionCode code = this.performAndGetCode(actionContext);

		assertThat(code).isEqualTo(new PlayerActionExceptionCode(Code.SELECTED_CARD_NOT_FOUND));
	}

	@Test
	void testGivenWarriorCard_whenPerform_thenCodeIsCardIsNotEquipment() throws GameException {
		ActionContext actionContext = this.createActionContext();
		Card warrior = new CardBuilder().buildFullValidWarrior();
		actionContext.getSourcePlayer().getHand().addCard(warrior);
		actionContext.setSourceCard(warrior);

		ExceptionCode code = this.performAndGetCode(actionContext);

		assertThat(code).isEqualTo(new PlayerActionExceptionCode(Code.SELECTED_CARD_IS_NOT_EQUIPMENT));
	}

	// EQUIP-3
	@Test
	void testGivenCombatantOfAnotherPlayer_whenPerform_thenCodeIsEquipTargetNotOwned() throws GameException {
		ActionContext actionContext = this.createActionContextOnCombatantOfAnotherPlayer();

		ExceptionCode code = this.performAndGetCode(actionContext);

		assertThat(code).isEqualTo(new PlayerActionExceptionCode(Code.EQUIP_TARGET_NOT_OWNED));
	}

	@Test
	void testGivenCombatantOfAnotherPlayer_whenPerform_thenEquipmentStaysInTheHand() throws GameException {
		ActionContext actionContext = this.createActionContextOnCombatantOfAnotherPlayer();

		this.createPlayerTurnAction().perform(actionContext);

		Hand hand = actionContext.getSourcePlayer().getHand();
		boolean isEquipmentInHand = hand.contains(actionContext.getSourceCard());
		assertThat(isEquipmentInHand).isTrue();
	}

	@Test
	void testGivenEmptySlot_whenPerform_thenCodeIsTargetPositionHasNoneCombatant() throws GameException {
		ActionContext actionContext = this.createActionContext();
		Game game = actionContext.getGame();
		Player sourcePlayer = actionContext.getSourcePlayer();
		Coordinate emptyCoordinate = this.getAvaibleCoordinateOnPlayerZone(game, sourcePlayer);
		actionContext.setTargetCoordinate(emptyCoordinate);

		ExceptionCode code = this.performAndGetCode(actionContext);

		assertThat(code).isEqualTo(new PlayerActionExceptionCode(Code.SELECTED_TARGET_POSITION_HAS_NONE_COMBATANT));
	}

	@Test
	void testGivenCoordinateOutsideTheZone_whenPerform_thenCodeIsOutOfBounds() throws GameException {
		ActionContext actionContext = this.createActionContext();
		actionContext.setTargetCoordinate(new Coordinate(OUTSIDE_INDEX, OUTSIDE_INDEX));

		ExceptionCode code = this.performAndGetCode(actionContext);

		assertThat(code).isEqualTo(new ZoneExceptionCode(ZoneExceptionCode.Code.COORDINATE_OUT_OF_BOUNDS));
	}

	private ExceptionCode performAndGetCode(ActionContext actionContext) {
		return this.createPlayerTurnAction().perform(actionContext).getExceptionCode();
	}

	private ActionContext createActionContextWithDeadlyEquipment() throws NotAllowedException {
		ActionContext actionContext = this.createActionContext();
		Equipment deadlyPiece = Equipment.builder().withCode(DEADLY_PIECE_CODE).withHealth(DEADLY_HEALTH).build();
		actionContext.getSourcePlayer().getHand().addCard(deadlyPiece);
		actionContext.setSourceCard(deadlyPiece);
		return actionContext;
	}

	private ActionContext createActionContextOnCombatantOfAnotherPlayer() throws NotAllowedException {
		ActionContext actionContext = this.createActionContext();
		Game game = actionContext.getGame();
		Player otherPlayer = this.getPlayerWithoutTurn(game);
		Coordinate coordinate = this.getAvaibleCoordinateOnPlayerZone(game, otherPlayer);
		this.putWarrior(game, otherPlayer, coordinate);
		actionContext.setTargetPlayer(otherPlayer);
		actionContext.setTargetCoordinate(coordinate);
		return actionContext;
	}

	private Warrior putWarrior(Game game, Player player, Coordinate coordinate) throws NotAllowedException {
		Warrior warrior = new CardBuilder().buildFullValidWarrior();
		Zone zone = this.getZoneOfPlayer(game, player);
		zone.putCombatant(coordinate, warrior);
		return warrior;
	}

	@Override
	protected PlayerTurnAction createPlayerTurnAction() {
		return new EquipAction();
	}

	@Override
	protected ActionContext createActionContext() throws NotAllowedException {
		Game game = new GameBuilder().withNRandomPlayers(5).withEventPublisher(this.eventMonitor).build();
		Player playerWithTurn = this.getPlayerWithTurn(game);
		Coordinate coordinate = this.getAvaibleCoordinateOnPlayerZone(game, playerWithTurn);
		this.putWarrior(game, playerWithTurn, coordinate);

		Equipment equipment = new CardBuilder().buildFullValidEquipment();
		playerWithTurn.getHand().addCard(equipment);

		ActionContext actionContext = new ActionContext();
		actionContext.setGame(game);
		actionContext.setSourcePlayer(playerWithTurn);
		actionContext.setSourceCard(equipment);

		actionContext.setTargetPlayer(playerWithTurn);
		actionContext.setTargetCoordinate(coordinate);
		return actionContext;
	}
}
