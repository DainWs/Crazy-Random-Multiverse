package com.dainws.games.crm.usecase.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.dainws.games.crm.usecase.ai.AiGameFixture.AI_CODE;
import static com.dainws.games.crm.usecase.ai.AiGameFixture.ARMED_RIVAL_CODE;
import static com.dainws.games.crm.usecase.ai.AiGameFixture.EQUIPMENT_IN_HAND;
import static com.dainws.games.crm.usecase.ai.AiGameFixture.EXPOSED_RIVAL_CODE;
import static com.dainws.games.crm.usecase.ai.AiGameFixture.WARRIOR_IN_HAND;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.dainws.games.crm.domain.builder.CardBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionResult;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;
import com.dainws.games.crm.usecase.PlayerActionFacade;

class AiMenuTest {

	private static final Coordinate LEADER = new Coordinate(0, 0);
	private static final Coordinate BACK_LEFT = new Coordinate(1, 0);
	private static final Coordinate BACK_MIDDLE = new Coordinate(1, 1);
	private static final Coordinate BACK_RIGHT = new Coordinate(1, 2);
	private static final Coordinate FRONT_LEFT = new Coordinate(2, 0);
	private static final Coordinate FRONT_MIDDLE = new Coordinate(2, 1);
	private static final Coordinate FRONT_RIGHT = new Coordinate(2, 2);

	Game game;
	AiMenu menu;

	@BeforeEach
	void beforeEach() {
		this.game = AiGameFixture.createGame();
		this.menu = new AiMenu(this.game, this.game.getPlayer(AI_CODE));
	}

	// AI-9
	@Test
	void testGivenHandWithAWarriorAndAnEquipment_whenGetPlaceCards_thenOnlyTheWarriorIsListed() {
		assertEquals(List.of(WARRIOR_IN_HAND), this.menu.getPlaceCards());
	}

	// AI-9, BOARD-5
	@Test
	void testGivenFullBackRowAndOneFrontCard_whenGetPlaceSlots_thenTheTwoFreeFrontSlotsAreListed() {
		assertEquals(List.of(FRONT_MIDDLE, FRONT_RIGHT), this.menu.getPlaceSlots());
	}

	// AI-9
	@Test
	void testGivenHandWithoutWarriors_whenHasPlace_thenReturnFalse() {
		this.game.getPlayer(AI_CODE).getHand().remove(WARRIOR_IN_HAND);

		assertFalse(this.menu.hasPlace());
	}

	// AI-9
	@Test
	void testGivenFullBackRowAndOneFrontCard_whenGetMoves_thenEveryWarriorHasItsOwnList() {
		Set<Coordinate> expected = Set.of(BACK_LEFT, BACK_MIDDLE, BACK_RIGHT, FRONT_LEFT);

		assertEquals(expected, this.menu.getMoves().keySet());
	}

	// AI-9, BOARD-7
	@ParameterizedTest
	@MethodSource("destinationsOfEachWarrior")
	void testGivenWarrior_whenGetMoves_thenItsListHasTheFreeSlotsAndTheOtherWarriorsWithoutItsOwn(Coordinate from,
			List<Coordinate> expected) {
		Map<Coordinate, List<Coordinate>> moves = this.menu.getMoves();

		assertEquals(Set.copyOf(expected), Set.copyOf(moves.get(from)));
	}

	// AI-9
	@Test
	void testGivenLeaderProtectedByWarriors_whenGetAttackers_thenOnlyTheWarriorsAreListed() {
		Set<Coordinate> expected = Set.of(BACK_LEFT, BACK_MIDDLE, BACK_RIGHT, FRONT_LEFT);

		assertEquals(expected, Set.copyOf(this.menu.getAttackers()));
	}

	// AI-9, UPLOAD-11
	@Test
	void testGivenWarriorWithAnAttackLeft_whenGetAttackers_thenItIsStillListed() {
		this.putFrontWarriorThatAttackedOnce(2);

		assertTrue(this.menu.getAttackers().contains(FRONT_MIDDLE));
	}

	// AI-9, UPLOAD-11
	@Test
	void testGivenWarriorWithoutAttacksLeft_whenGetAttackers_thenItIsNotListed() {
		this.putFrontWarriorThatAttackedOnce(1);

		assertFalse(this.menu.getAttackers().contains(FRONT_MIDDLE));
	}

	// AI-9
	@Test
	void testGivenTurnOfAnotherPlayer_whenGetAttackers_thenNothingIsListed() {
		Game gameOfAnotherTurn = AiGameFixture.createGameWithTheArmedRivalFirst();
		AiMenu menuOutOfTurn = new AiMenu(gameOfAnotherTurn, gameOfAnotherTurn.getPlayer(AI_CODE));

		assertTrue(menuOutOfTurn.getAttackers().isEmpty());
	}

	// AI-9, PROT-1
	@Test
	void testGivenRivalsWithProtectedAndExposedCards_whenGetTargets_thenOnlyTheTargetableOnesAreListed() {
		Map<PlayerCode, List<Coordinate>> expected = Map.of( //
				ARMED_RIVAL_CODE, List.of(BACK_LEFT), //
				EXPOSED_RIVAL_CODE, List.of(LEADER));

		assertEquals(expected, this.menu.getTargets());
	}

	// AI-9
	@Test
	void testGivenEliminatedRival_whenGetTargets_thenItIsNotListed() {
		this.game.eliminate(this.game.getPlayer(EXPOSED_RIVAL_CODE));

		assertEquals(Set.of(ARMED_RIVAL_CODE), this.menu.getTargets().keySet());
	}

	// AI-9, EQUIP-3
	@Test
	void testGivenHandWithAWarriorAndAnEquipment_whenGetEquipment_thenOnlyTheEquipmentIsListed() {
		assertEquals(List.of(EQUIPMENT_IN_HAND), this.menu.getEquipment());
	}

	// AI-9, EQUIP-3
	@Test
	void testGivenLeaderAndWarriors_whenGetEquipSlots_thenEveryCardOfTheZoneIsListed() {
		Set<Coordinate> expected = Set.of(LEADER, BACK_LEFT, BACK_MIDDLE, BACK_RIGHT, FRONT_LEFT);

		assertEquals(expected, Set.copyOf(this.menu.getEquipSlots()));
	}

	// AI-9
	@Test
	void testGivenHandWithoutEquipment_whenHasEquip_thenReturnFalse() {
		this.game.getPlayer(AI_CODE).getHand().remove(EQUIPMENT_IN_HAND);

		assertFalse(this.menu.hasEquip());
	}

	// AI-9, AI-14
	@ParameterizedTest
	@MethodSource("placeCombinations")
	void testGivenPlaceOfTheMenu_whenPerform_thenTheActionIsAccepted(CardCode card, Coordinate slot) {
		ActionContextTemplate template = this.createTemplate(ActionType.PUT_ACTION, AI_CODE);
		template.setSourceCardCode(card);
		template.setTargetCoordinate(slot);

		assertTrue(this.perform(template).isSuccessful());
	}

	// AI-9, AI-14
	@ParameterizedTest
	@MethodSource("moveCombinations")
	void testGivenMoveOfTheMenu_whenPerform_thenTheActionIsAccepted(Coordinate from, Coordinate to) {
		ActionContextTemplate template = this.createTemplate(ActionType.MOVE_ACTION, AI_CODE);
		template.setSourceCoordinate(from);
		template.setTargetCoordinate(to);

		assertTrue(this.perform(template).isSuccessful());
	}

	// AI-9, AI-14
	@ParameterizedTest
	@MethodSource("attackCombinations")
	void testGivenAttackOfTheMenu_whenPerform_thenTheActionIsAccepted(Coordinate attacker, PlayerCode rival,
			Coordinate target) {
		ActionContextTemplate template = this.createTemplate(ActionType.ATTACK_ACTION, rival);
		template.setSourceCoordinate(attacker);
		template.setTargetCoordinate(target);

		assertTrue(this.perform(template).isSuccessful());
	}

	// AI-9, AI-14
	@ParameterizedTest
	@MethodSource("equipCombinations")
	void testGivenEquipOfTheMenu_whenPerform_thenTheActionIsAccepted(CardCode equipment, Coordinate slot) {
		ActionContextTemplate template = this.createTemplate(ActionType.EQUIP_ACTION, AI_CODE);
		template.setSourceCardCode(equipment);
		template.setTargetCoordinate(slot);

		assertTrue(this.perform(template).isSuccessful());
	}

	static Stream<Arguments> destinationsOfEachWarrior() {
		return Stream.of(
				Arguments.of(BACK_LEFT, List.of(BACK_MIDDLE, BACK_RIGHT, FRONT_LEFT, FRONT_MIDDLE, FRONT_RIGHT)),
				Arguments.of(BACK_MIDDLE, List.of(BACK_LEFT, BACK_RIGHT, FRONT_LEFT, FRONT_MIDDLE, FRONT_RIGHT)),
				Arguments.of(BACK_RIGHT, List.of(BACK_LEFT, BACK_MIDDLE, FRONT_LEFT, FRONT_MIDDLE, FRONT_RIGHT)),
				Arguments.of(FRONT_LEFT, List.of(BACK_LEFT, BACK_MIDDLE, BACK_RIGHT, FRONT_MIDDLE, FRONT_RIGHT))
		);
	}

	static Stream<Arguments> placeCombinations() {
		AiMenu menu = createMenu();
		return menu.getPlaceCards().stream() //
				.flatMap(card -> menu.getPlaceSlots().stream().map(slot -> Arguments.of(card, slot)));
	}

	static Stream<Arguments> moveCombinations() {
		AiMenu menu = createMenu();
		return menu.getMoves().entrySet().stream() //
				.flatMap(move -> move.getValue().stream().map(to -> Arguments.of(move.getKey(), to)));
	}

	static Stream<Arguments> attackCombinations() {
		AiMenu menu = createMenu();
		return menu.getAttackers().stream() //
				.flatMap(attacker -> menu.getTargets().entrySet().stream() //
						.flatMap(rival -> rival.getValue().stream() //
								.map(target -> Arguments.of(attacker, rival.getKey(), target))));
	}

	static Stream<Arguments> equipCombinations() {
		AiMenu menu = createMenu();
		return menu.getEquipment().stream() //
				.flatMap(equipment -> menu.getEquipSlots().stream().map(slot -> Arguments.of(equipment, slot)));
	}

	private void putFrontWarriorThatAttackedOnce(int attacksPerTurn) {
		Warrior warrior = Warrior.commonWarriorBuilder() //
				.withCode(1L) //
				.withPhysicalDamage(1) //
				.withNoneArmor() //
				.withHealth(10) //
				.withAttacksPerTurn(attacksPerTurn) //
				.build();
		CardBuilder.buildLeader().receiveDamageFrom(warrior);

		this.game.getPlayerZone(this.game.getPlayer(AI_CODE)).putCombatant(FRONT_MIDDLE, warrior);
	}

	private static AiMenu createMenu() {
		Game game = AiGameFixture.createGame();
		return new AiMenu(game, game.getPlayer(AI_CODE));
	}

	private ActionResult perform(ActionContextTemplate template) {
		MemoryCardRepository cardRepository = new MemoryCardRepository();
		cardRepository.set(AiGameFixture.createWarriorInHand());
		cardRepository.set(AiGameFixture.createEquipmentInHand());
		return new PlayerActionFacade(cardRepository).perform(this.game, template);
	}

	private ActionContextTemplate createTemplate(ActionType type, PlayerCode targetPlayerCode) {
		ActionContextTemplate template = new ActionContextTemplate();
		template.setType(type);
		template.setGameCode(this.game.getCode());
		template.setSourcePlayerCode(AI_CODE);
		template.setTargetPlayerCode(targetPlayerCode);
		return template;
	}
}
