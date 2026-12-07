package com.dainws.games.crm.usecase.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.dainws.games.crm.domain.builder.CardBuilder;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PlayerBuilder;
import com.dainws.games.crm.domain.builder.WarriorBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionResult;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.board.Zone;
import com.dainws.games.crm.domain.core.board.ZoneWithLeader;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.persistence.PersistenceActionContextFactory;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.usecase.PlayerActionFacade;

class AiMenuTest {

	private static final PlayerCode AI_CODE = PlayerCode.from("ai-1");
	private static final PlayerCode ARMED_RIVAL_CODE = PlayerCode.from("rival-1");
	private static final PlayerCode EXPOSED_RIVAL_CODE = PlayerCode.from("rival-2");
	private static final CardCode WARRIOR_IN_HAND = new CardCode(5, CardType.WARRIOR);
	private static final CardCode EQUIPMENT_IN_HAND = new CardCode(2, CardType.EQUIPMENT);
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
		this.game = createGame();
		this.menu = new AiMenu(this.game, this.game.getPlayer(AI_CODE));
	}

	// AI-9
	@Test
	void testGivenHandWithAWarriorAndAnEquipment_whenGetPlaceCards_thenOnlyTheWarriorIsListed() {
		assertThat(this.menu.getPlaceCards()).containsExactly(WARRIOR_IN_HAND);
	}

	// AI-9, BOARD-5
	@Test
	void testGivenFullBackRowAndOneFrontCard_whenGetPlaceSlots_thenTheTwoFreeFrontSlotsAreListed() {
		assertThat(this.menu.getPlaceSlots()).containsExactly(FRONT_MIDDLE, FRONT_RIGHT);
	}

	// AI-9
	@Test
	void testGivenHandWithoutWarriors_whenHasPlace_thenReturnFalse() {
		this.game.getPlayer(AI_CODE).getHand().remove(WARRIOR_IN_HAND);

		assertThat(this.menu.hasPlace()).isFalse();
	}

	// AI-9
	@Test
	void testGivenFullBackRowAndOneFrontCard_whenGetMoves_thenEveryWarriorHasItsOwnList() {
		assertThat(this.menu.getMoves().keySet()) //
				.containsExactlyInAnyOrder(BACK_LEFT, BACK_MIDDLE, BACK_RIGHT, FRONT_LEFT);
	}

	// AI-9, BOARD-7
	@ParameterizedTest
	@MethodSource("destinationsOfEachWarrior")
	void testGivenWarrior_whenGetMoves_thenItsListHasTheFreeSlotsAndTheOtherWarriorsWithoutItsOwn(Coordinate from,
			List<Coordinate> expected) {
		Map<Coordinate, List<Coordinate>> moves = this.menu.getMoves();

		assertThat(moves.get(from)).containsExactlyInAnyOrderElementsOf(expected);
	}

	// AI-9
	@Test
	void testGivenLeaderProtectedByWarriors_whenGetAttackers_thenOnlyTheWarriorsAreListed() {
		assertThat(this.menu.getAttackers()) //
				.containsExactlyInAnyOrder(BACK_LEFT, BACK_MIDDLE, BACK_RIGHT, FRONT_LEFT);
	}

	// AI-9
	@Test
	void testGivenTurnOfAnotherPlayer_whenGetAttackers_thenNothingIsListed() {
		Game gameOfAnotherTurn = createGame(createArmedRival(), createAi(), createExposedRival());
		AiMenu menuOutOfTurn = new AiMenu(gameOfAnotherTurn, gameOfAnotherTurn.getPlayer(AI_CODE));

		assertThat(menuOutOfTurn.getAttackers()).isEmpty();
	}

	// AI-9, PROT-1
	@Test
	void testGivenRivalsWithProtectedAndExposedCards_whenGetTargets_thenOnlyTheTargetableOnesAreListed() {
		Map<PlayerCode, List<Coordinate>> expected = Map.of( //
				ARMED_RIVAL_CODE, List.of(BACK_LEFT), //
				EXPOSED_RIVAL_CODE, List.of(LEADER));

		assertThat(this.menu.getTargets()).isEqualTo(expected);
	}

	// AI-9
	@Test
	void testGivenEliminatedRival_whenGetTargets_thenItIsNotListed() {
		this.game.eliminate(this.game.getPlayer(EXPOSED_RIVAL_CODE));

		assertThat(this.menu.getTargets().keySet()).containsExactly(ARMED_RIVAL_CODE);
	}

	// AI-9, EQUIP-3
	@Test
	void testGivenHandWithAWarriorAndAnEquipment_whenGetEquipment_thenOnlyTheEquipmentIsListed() {
		assertThat(this.menu.getEquipment()).containsExactly(EQUIPMENT_IN_HAND);
	}

	// AI-9, EQUIP-3
	@Test
	void testGivenLeaderAndWarriors_whenGetEquipSlots_thenEveryCardOfTheZoneIsListed() {
		assertThat(this.menu.getEquipSlots()) //
				.containsExactlyInAnyOrder(LEADER, BACK_LEFT, BACK_MIDDLE, BACK_RIGHT, FRONT_LEFT);
	}

	// AI-9
	@Test
	void testGivenHandWithoutEquipment_whenHasEquip_thenReturnFalse() {
		this.game.getPlayer(AI_CODE).getHand().remove(EQUIPMENT_IN_HAND);

		assertThat(this.menu.hasEquip()).isFalse();
	}

	// AI-9, AI-14
	@ParameterizedTest
	@MethodSource("placeCombinations")
	void testGivenPlaceOfTheMenu_whenPerform_thenTheActionIsAccepted(CardCode card, Coordinate slot) {
		ActionContextTemplate template = this.createTemplate(ActionType.PUT_ACTION, AI_CODE);
		template.setSourceCardCode(card);
		template.setTargetCoordinate(slot);

		assertThat(this.perform(template).isSuccessful()).isTrue();
	}

	// AI-9, AI-14
	@ParameterizedTest
	@MethodSource("moveCombinations")
	void testGivenMoveOfTheMenu_whenPerform_thenTheActionIsAccepted(Coordinate from, Coordinate to) {
		ActionContextTemplate template = this.createTemplate(ActionType.MOVE_ACTION, AI_CODE);
		template.setSourceCoordinate(from);
		template.setTargetCoordinate(to);

		assertThat(this.perform(template).isSuccessful()).isTrue();
	}

	// AI-9, AI-14
	@ParameterizedTest
	@MethodSource("attackCombinations")
	void testGivenAttackOfTheMenu_whenPerform_thenTheActionIsAccepted(Coordinate attacker, PlayerCode rival,
			Coordinate target) {
		ActionContextTemplate template = this.createTemplate(ActionType.ATTACK_ACTION, rival);
		template.setSourceCoordinate(attacker);
		template.setTargetCoordinate(target);

		assertThat(this.perform(template).isSuccessful()).isTrue();
	}

	// AI-9, AI-14
	@ParameterizedTest
	@MethodSource("equipCombinations")
	void testGivenEquipOfTheMenu_whenPerform_thenTheActionIsAccepted(CardCode equipment, Coordinate slot) {
		ActionContextTemplate template = this.createTemplate(ActionType.EQUIP_ACTION, AI_CODE);
		template.setSourceCardCode(equipment);
		template.setTargetCoordinate(slot);

		assertThat(this.perform(template).isSuccessful()).isTrue();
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

	private static AiMenu createMenu() {
		Game game = createGame();
		return new AiMenu(game, game.getPlayer(AI_CODE));
	}

	private ActionResult perform(ActionContextTemplate template) {
		MemoryGameRepository gameRepository = new MemoryGameRepository();
		gameRepository.save(this.game);
		MemoryCardRepository cardRepository = new MemoryCardRepository();
		cardRepository.set(createWarriorInHand());
		cardRepository.set(createEquipmentInHand());
		PersistenceActionContextFactory contextFactory = new PersistenceActionContextFactory(gameRepository, cardRepository);
		return new PlayerActionFacade(contextFactory).perform(template);
	}

	private ActionContextTemplate createTemplate(ActionType type, PlayerCode targetPlayerCode) {
		ActionContextTemplate template = new ActionContextTemplate();
		template.setType(type);
		template.setGameCode(this.game.getCode());
		template.setSourcePlayerCode(AI_CODE);
		template.setTargetPlayerCode(targetPlayerCode);
		return template;
	}

	private static Game createGame() {
		return createGame(createAi(), createArmedRival(), createExposedRival());
	}

	private static Game createGame(Player first, Player second, Player third) {
		Game game = new GameBuilder() //
				.withZoneFactory(ZoneWithLeader::new) //
				.withPlayers(first, second, third) //
				.build();

		Zone aiZone = game.getPlayerZone(game.getPlayer(AI_CODE));
		fillZone(aiZone, BACK_LEFT, BACK_MIDDLE, BACK_RIGHT, FRONT_LEFT);
		Zone armedRivalZone = game.getPlayerZone(game.getPlayer(ARMED_RIVAL_CODE));
		fillZone(armedRivalZone, BACK_LEFT);
		Zone exposedRivalZone = game.getPlayerZone(game.getPlayer(EXPOSED_RIVAL_CODE));
		fillZone(exposedRivalZone);
		return game;
	}

	private static void fillZone(Zone zone, Coordinate... warriorCoordinates) {
		zone.putCombatant(LEADER, CardBuilder.buildLeader());
		for (Coordinate coordinate : warriorCoordinates) {
			zone.putCombatant(coordinate, CardBuilder.buildCommonWarrior());
		}
	}

	private static Player createAi() {
		return new PlayerBuilder().withCode(AI_CODE) //
				.withCardsInHand(createWarriorInHand(), createEquipmentInHand()) //
				.build();
	}

	private static Player createArmedRival() {
		return new PlayerBuilder().withCode(ARMED_RIVAL_CODE).build();
	}

	private static Player createExposedRival() {
		return new PlayerBuilder().withCode(EXPOSED_RIVAL_CODE).build();
	}

	private static Warrior createWarriorInHand() {
		return new WarriorBuilder().useCommonWarrior().withCode(WARRIOR_IN_HAND.code()).build();
	}

	private static Equipment createEquipmentInHand() {
		return Equipment.builder().withCode(EQUIPMENT_IN_HAND.code()).withDamageBuff(5).build();
	}
}
