package com.dainws.games.crm.domain.mode.classic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.builder.CardBuilder;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PlayerBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameLifeCycle;
import com.dainws.games.crm.domain.core.GameTurnSetter;
import com.dainws.games.crm.domain.core.Turn;
import com.dainws.games.crm.domain.core.action.Action;
import com.dainws.games.crm.domain.core.action.ActionContext;
import com.dainws.games.crm.domain.core.action.AttackAction;
import com.dainws.games.crm.domain.core.action.EquipAction;
import com.dainws.games.crm.domain.core.action.PassTurnAction;
import com.dainws.games.crm.domain.core.action.SurrenderAction;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.board.ZoneWithLeader;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.dealer.Dealer;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.event.EventPublisherMonitor;
import com.dainws.games.crm.domain.core.player.Player;

/** One test for each row of the table of CON-22, with the actions and the load of a real game. */
class ClassicEventOrderTest {

	private static final int FIRST_SEAT = 0;
	private static final int LAST_SEAT = 2;
	private static final int FIRST_ROUND = 1;
	private static final int DEADLY_DAMAGE = 1_000_000;
	private static final long DEADLY_PIECE_CODE = 1L;
	private static final Coordinate WARRIOR_COORDINATE = new Coordinate(1, 0);

	Player first;
	Player second;
	Player third;
	EventPublisherMonitor eventMonitor;
	GameLifeCycle gameLifeCycle;

	@BeforeEach
	void beforeEach() {
		this.first = new PlayerBuilder().withCode("first").build();
		this.second = new PlayerBuilder().withCode("second").build();
		this.third = new PlayerBuilder().withCode("third").build();
		this.eventMonitor = new EventPublisherMonitor();
		this.gameLifeCycle = new GameLifeCycle();
	}

	// CON-22: start of a game
	@Test
	void testGivenCreatedGame_whenEveryPlayerConfirms_thenTheGameStartsWithItsFirstRound() {
		Game game = this.createGame(this.first, this.second);

		this.startLoading(game);
		this.confirm(game, this.first, this.second);

		assertEquals(List.of( //
				EventCode.GAME_CREATED, //
				EventCode.GAME_LOADING, //
				EventCode.GAME_START, //
				EventCode.ROUND_CHANGE, //
				EventCode.PLAYER_RECEIVE_CARD, EventCode.PLAYER_RECEIVE_CARD, //
				EventCode.TURN_CHANGE), this.publishedCodes());
	}

	// CON-22: start of a round
	@Test
	void testGivenTurnOfTheLastSeat_whenPassTurn_thenANewRoundStarts() {
		Game game = this.createGame(this.first, this.second, this.third);
		GameTurnSetter.setTurn(game, new Turn(LAST_SEAT, FIRST_ROUND));

		this.perform(new PassTurnAction(), game);

		assertEquals(List.of( //
				EventCode.PLAYER_PASS_TURN, //
				EventCode.ROUND_CHANGE, //
				EventCode.PLAYER_RECEIVE_CARD, EventCode.PLAYER_RECEIVE_CARD, EventCode.PLAYER_RECEIVE_CARD, //
				EventCode.TURN_CHANGE), this.publishedCodes());
	}

	// CON-22: turn passed
	@Test
	void testGivenTurnInTheMiddleOfARound_whenPassTurn_thenTheTurnChanges() {
		Game game = this.createGame(this.first, this.second, this.third);
		GameTurnSetter.setTurn(game, new Turn(FIRST_SEAT, FIRST_ROUND));

		this.perform(new PassTurnAction(), game);

		assertEquals(List.of(EventCode.PLAYER_PASS_TURN, EventCode.TURN_CHANGE), this.publishedCodes());
	}

	// CON-22: elimination of a player without the turn
	@Test
	void testGivenThreePlayers_whenAttackKillsALeader_thenTheAttackIsFollowedByTheDeath() {
		Game game = this.createGame(this.first, this.second, this.third);

		this.killLeaderOf(this.second, game);

		assertEquals(List.of(EventCode.PLAYER_ATTACK_CARD, EventCode.PLAYER_DIE), this.publishedCodes());
	}

	// CON-22, EQUIP-5: elimination of the player with the turn by its own equipment
	@Test
	void testGivenThreePlayers_whenEquipmentKillsTheOwnLeader_thenTheTurnChangesAfterTheDeath() {
		Game game = this.createGame(this.first, this.second, this.third);

		this.killOwnLeaderWithEquipment(game);

		assertEquals(List.of( //
				EventCode.PLAYER_EQUIP_CARD, //
				EventCode.PLAYER_DIE, //
				EventCode.TURN_CHANGE), this.publishedCodes());
	}

	// CON-22, EQUIP-5, WIN-1: end of a game by the own equipment
	@Test
	void testGivenTwoPlayers_whenEquipmentKillsTheOwnLeader_thenTheGameEndsWithItsWinner() {
		Game game = this.createGame(this.first, this.second);

		this.killOwnLeaderWithEquipment(game);

		assertEquals(List.of( //
				EventCode.PLAYER_EQUIP_CARD, //
				EventCode.PLAYER_DIE, //
				EventCode.GAME_END, //
				EventCode.GAME_END_WITH_WINNER), this.publishedCodes());
	}

	// CON-22: elimination of the player with the turn
	@Test
	void testGivenThreePlayers_whenThePlayerWithTurnSurrenders_thenTheTurnChangesAfterTheDeath() {
		Game game = this.createGame(this.first, this.second, this.third);

		this.perform(new SurrenderAction(), game);

		assertEquals(List.of( //
				EventCode.PLAYER_SURRENDER, //
				EventCode.PLAYER_DIE, //
				EventCode.TURN_CHANGE), this.publishedCodes());
	}

	// CON-22, ABSENT-3: elimination without a cause
	@Test
	void testGivenThreePlayers_whenThePlayerWithTurnIsDeleted_thenTheTurnChangesAfterTheDeath() {
		Game game = this.createGame(this.first, this.second, this.third);

		this.gameLifeCycle.eliminate(game, this.first);

		assertEquals(List.of(EventCode.PLAYER_DIE, EventCode.TURN_CHANGE), this.publishedCodes());
	}

	// CON-22, LOAD-4: cancelled loading
	@Test
	void testGivenLoadingGameOfTwo_whenAPlayerIsDeleted_thenTheLoadingIsCancelledAfterTheDeath() {
		Game game = this.createGame(this.first, this.second);
		this.startLoading(game);

		this.gameLifeCycle.eliminate(game, this.second);

		assertEquals(List.of( //
				EventCode.GAME_CREATED, //
				EventCode.GAME_LOADING, //
				EventCode.PLAYER_DIE, //
				EventCode.GAME_CANCELLED), this.publishedCodes());
	}

	// CON-22, LOAD-2: elimination of the last player to confirm
	@Test
	void testGivenLoadingGameOfThree_whenTheOnlyPlayerNotReadyIsDeleted_thenTheGameStartsAfterTheDeath() {
		Game game = this.createGame(this.first, this.second, this.third);
		this.startLoading(game);
		this.confirm(game, this.first, this.second);

		this.gameLifeCycle.eliminate(game, this.third);

		assertEquals(List.of( //
				EventCode.GAME_CREATED, //
				EventCode.GAME_LOADING, //
				EventCode.PLAYER_DIE, //
				EventCode.GAME_START, //
				EventCode.ROUND_CHANGE, //
				EventCode.PLAYER_RECEIVE_CARD, EventCode.PLAYER_RECEIVE_CARD, //
				EventCode.TURN_CHANGE), this.publishedCodes());
	}

	// CON-22, WIN-1: end of a game
	@Test
	void testGivenTwoPlayers_whenAttackKillsTheRivalLeader_thenTheGameEndsWithItsWinner() {
		Game game = this.createGame(this.first, this.second);

		this.killLeaderOf(this.second, game);

		assertEquals(List.of( //
				EventCode.PLAYER_ATTACK_CARD, //
				EventCode.PLAYER_DIE, //
				EventCode.GAME_END, //
				EventCode.GAME_END_WITH_WINNER), this.publishedCodes());
	}

	private Game createGame(Player... players) {
		Dealer dealer = new Dealer(null);
		dealer.setDealStrategyFactory(round -> deck -> List.of(CardBuilder.buildEquipment()));

		Game game = new GameBuilder() //
				.withPlayers(players) //
				.withDealer(dealer) //
				.withZoneFactory(ZoneWithLeader::new) //
				.withEventPublisher(this.eventMonitor) //
				.withGameFlow(new ClassicGameFlow()) //
				.build();
		for (Player player : players) {
			game.getPlayerZone(player).putCombatant(ZoneWithLeader.LEADER_COORDINATE, CardBuilder.buildLeader());
		}

		return game;
	}

	private void startLoading(Game game) {
		this.gameLifeCycle.register(game, player -> true);
		this.gameLifeCycle.startLoading(game);
	}

	private void confirm(Game game, Player... players) {
		for (Player player : players) {
			this.gameLifeCycle.loadCompleteFor(game, player.getPlayerCode());
		}
	}

	private void perform(Action action, Game game) {
		ActionContext context = new ActionContext();
		context.setGame(game);
		context.setSourcePlayer(game.getPlayerWithTurn());

		action.perform(context);
	}

	private void killLeaderOf(Player target, Game game) {
		Player attacker = game.getPlayerWithTurn();
		Warrior warrior = new CardBuilder().useWarrior() //
				.useCommonWarrior() //
				.withPhysicalDamage(DEADLY_DAMAGE) //
				.build();
		game.getPlayerZone(attacker).putCombatant(WARRIOR_COORDINATE, warrior);

		ActionContext context = new ActionContext();
		context.setGame(game);
		context.setSourcePlayer(attacker);
		context.setSourceCoordinate(WARRIOR_COORDINATE);
		context.setTargetPlayer(target);
		context.setTargetCoordinate(ZoneWithLeader.LEADER_COORDINATE);

		new AttackAction().perform(context);
	}

	private void killOwnLeaderWithEquipment(Game game) {
		Player player = game.getPlayerWithTurn();
		Equipment deadlyPiece = Equipment.builder().withCode(DEADLY_PIECE_CODE).withHealthDebuff(DEADLY_DAMAGE).build();
		player.getHand().addCard(deadlyPiece);

		ActionContext context = new ActionContext();
		context.setGame(game);
		context.setSourcePlayer(player);
		context.setSourceCard(deadlyPiece);
		context.setTargetPlayer(player);
		context.setTargetCoordinate(ZoneWithLeader.LEADER_COORDINATE);

		new EquipAction().perform(context);
	}

	private List<EventCode> publishedCodes() {
		return this.eventMonitor.getPublishedEvents().stream() //
				.map(Event::getCode) //
				.toList();
	}
}
