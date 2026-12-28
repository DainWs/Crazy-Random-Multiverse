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
import com.dainws.games.crm.domain.core.board.ZoneWithLeader;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.event.EventDetails;
import com.dainws.games.crm.domain.core.event.EventPublisherMonitor;
import com.dainws.games.crm.domain.core.exception.GameException;
import com.dainws.games.crm.domain.core.exception.PlayerActionExceptionCode;
import com.dainws.games.crm.domain.core.exception.PlayerActionExceptionCode.Code;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.player.Player;

class AttackActionTest extends PlayerTurnActionTest {

	private static final Coordinate ATTACKER_COORDINATE = new Coordinate(0, 0);
	private static final Coordinate TARGET_COORDINATE = new Coordinate(0, 0);
	private static final Coordinate FRONT_ROW_COORDINATE = new Coordinate(1, 0);

	private final EventPublisherMonitor eventMonitor = new EventPublisherMonitor();

	@Test
	void testGivenTargetWithCombatantInFrontRow_whenPerform_thenDoNotPerformAction() throws GameException {
		PlayerTurnAction turnAction = this.createPlayerTurnAction();
		ActionContext actionContext = this.createActionContext();
		this.fillRowAndPutInFrontRow(actionContext.getTargetZone());

		assertFalse(turnAction.perform(actionContext).isSuccessful());
	}

	@Test
	void testGivenTargetWithCombatantInFrontRow_whenPerform_thenCodeIsTargetIsProtected() throws GameException {
		PlayerTurnAction turnAction = this.createPlayerTurnAction();
		ActionContext actionContext = this.createActionContext();
		this.fillRowAndPutInFrontRow(actionContext.getTargetZone());

		ActionResult result = turnAction.perform(actionContext);

		assertThat(result.getExceptionCode()).isEqualTo(new PlayerActionExceptionCode(Code.SELECTED_TARGET_IS_PROTECTED));
	}

	@Test
	void testGivenLeaderProtectedByAWarrior_whenPerform_thenCodeIsSourceLeaderIsProtected() throws GameException {
		ActionContext actionContext = this.createLeaderAttackContext();
		Zone sourceZone = actionContext.getSourceZone();
		sourceZone.putCombatant(FRONT_ROW_COORDINATE, new CardBuilder().buildFullValidWarrior());

		ActionResult result = this.createPlayerTurnAction().perform(actionContext);

		assertThat(result.getExceptionCode()).isEqualTo(new PlayerActionExceptionCode(Code.SELECTED_SOURCE_LEADER_IS_PROTECTED));
	}

	@Test
	void testGivenLeaderWithoutWarriors_whenPerform_thenAttackIsPerformed() throws GameException {
		ActionContext actionContext = this.createLeaderAttackContext();

		assertTrue(this.createPlayerTurnAction().perform(actionContext).isSuccessful());
	}

	// CON-21
	@Test
	void testGivenContext_whenPerform_thenTheEventHasTheAttackedCard() throws GameException {
		ActionContext actionContext = this.createActionContext();

		this.createPlayerTurnAction().perform(actionContext);

		EventDetails eventDetails = this.eventMonitor.getPublishedEvents().get(0).getDetails();
		assertThat(eventDetails.getTargetCombatant()).isSameAs(actionContext.getTargetCard());
	}

	@Test
	void testGivenTargetOfTheSamePlayer_whenPerform_thenCodeIsTargetIsOwn() throws GameException {
		ActionContext actionContext = this.createActionContext();
		actionContext.setTargetPlayer(actionContext.getSourcePlayer());

		ActionResult result = this.createPlayerTurnAction().perform(actionContext);

		assertThat(result.getExceptionCode()).isEqualTo(new PlayerActionExceptionCode(Code.SELECTED_TARGET_IS_OWN));
	}

	@Test
	void testGivenEmptyTargetSlot_whenPerform_thenCodeIsTargetPositionHasNoneCombatant() throws GameException {
		ActionContext actionContext = this.createActionContext();
		actionContext.getTargetZone().removeCombatant(TARGET_COORDINATE);

		ActionResult result = this.createPlayerTurnAction().perform(actionContext);

		assertThat(result.getExceptionCode()).isEqualTo(new PlayerActionExceptionCode(Code.SELECTED_TARGET_POSITION_HAS_NONE_COMBATANT));
	}

	@Test
	void testGivenEmptySourceSlot_whenPerform_thenCodeIsSourcePositionHasNoneCombatant() throws GameException {
		ActionContext actionContext = this.createActionContext();
		actionContext.getSourceZone().removeCombatant(ATTACKER_COORDINATE);

		ActionResult result = this.createPlayerTurnAction().perform(actionContext);

		assertThat(result.getExceptionCode()).isEqualTo(new PlayerActionExceptionCode(Code.SELECTED_SOURCE_POSITION_HAS_NONE_COMBATANT));
	}

	@Override
	protected PlayerTurnAction createPlayerTurnAction() {
		return new AttackAction();
	}

	@Override
	protected ActionContext createActionContext()
			throws NotAllowedException {
		Game game = new GameBuilder().withNRandomPlayers(5).withEventPublisher(this.eventMonitor).build();
		Player attacker = this.getPlayerWithTurn(game);
		Player defender = this.getPlayerWithoutTurn(game);
		Warrior attackerCard = new CardBuilder().buildFullValidWarrior();
		Warrior defenderCard = new CardBuilder().buildFullValidWarrior();
		this.getZoneOfPlayer(game, attacker)
				.putCombatant(ATTACKER_COORDINATE, attackerCard);
		this.getZoneOfPlayer(game, defender)
				.putCombatant(TARGET_COORDINATE, defenderCard);

		ActionContext actionContext = new ActionContext();
		actionContext.setGame(game);
		actionContext.setSourcePlayer(attacker);
		actionContext.setSourceCard(attackerCard);
		actionContext.setSourceCoordinate(ATTACKER_COORDINATE);
		actionContext.setTargetPlayer(defender);
		actionContext.setTargetCard(defenderCard);
		actionContext.setTargetCoordinate(TARGET_COORDINATE);
		return actionContext;
	}

	private ActionContext createLeaderAttackContext() throws NotAllowedException {
		Game game = new GameBuilder().withNRandomPlayers(2).withZoneFactory(ZoneWithLeader::new).build();
		Player attacker = this.getPlayerWithTurn(game);
		Player defender = this.getPlayerWithoutTurn(game);
		Leader attackerLeader = CardBuilder.buildLeader();
		Leader defenderLeader = CardBuilder.buildLeader();
		this.getZoneOfPlayer(game, attacker).putCombatant(ZoneWithLeader.LEADER_COORDINATE, attackerLeader);
		this.getZoneOfPlayer(game, defender).putCombatant(ZoneWithLeader.LEADER_COORDINATE, defenderLeader);

		ActionContext actionContext = new ActionContext();
		actionContext.setGame(game);
		actionContext.setSourcePlayer(attacker);
		actionContext.setSourceCard(attackerLeader);
		actionContext.setSourceCoordinate(ZoneWithLeader.LEADER_COORDINATE);
		actionContext.setTargetPlayer(defender);
		actionContext.setTargetCard(defenderLeader);
		actionContext.setTargetCoordinate(ZoneWithLeader.LEADER_COORDINATE);
		return actionContext;
	}

	private void fillRowAndPutInFrontRow(Zone zone) throws NotAllowedException {
		for (int column = 1; column < zone.getHorizontalDimension(0); column++) {
			Coordinate coordinate = new Coordinate(0, column);
			Warrior warrior = new CardBuilder().buildFullValidWarrior();
			zone.putCombatant(coordinate, warrior);
		}

		Warrior frontWarrior = new CardBuilder().buildFullValidWarrior();
		zone.putCombatant(FRONT_ROW_COORDINATE, frontWarrior);
	}
}
