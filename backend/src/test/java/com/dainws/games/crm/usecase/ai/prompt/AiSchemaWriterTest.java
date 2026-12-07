package com.dainws.games.crm.usecase.ai.prompt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.usecase.ai.AiGameFixture;
import com.dainws.games.crm.usecase.ai.AiMenu;
import com.dainws.games.crm.usecase.ai.AiNotation;

class AiSchemaWriterTest {

	Game game;
	Player ai;
	ObjectSchemaDto schema;

	@BeforeEach
	void beforeEach() {
		this.game = AiGameFixture.createGame();
		this.ai = this.game.getPlayer(AiGameFixture.AI_CODE);
		this.schema = this.write();
	}

	// AI-10
	@Test
	void testGivenMenu_whenWrite_thenThereIsABranchForEachKindAndOneForEachWarriorToMove() {
		List<String> expected = List.of("PUT_ACTION", "MOVE_ACTION", "MOVE_ACTION", "MOVE_ACTION", "MOVE_ACTION",
				"ATTACK_ACTION", "EQUIP_ACTION", "PASS_TURN");

		assertEquals(expected, this.kinds());
	}

	// AI-10
	@Test
	void testGivenMenu_whenWrite_thenTheAnswerRequiresTheReasoningAndTheAction() {
		assertEquals(List.of("reasoning", "action"), this.schema.getRequired());
	}

	// AI-10
	@Test
	void testGivenMenu_whenWrite_thenTheAnswerAdmitsNothingElse() {
		assertFalse(this.schema.isAdditionalProperties());
	}

	// AI-10
	@Test
	void testGivenMenu_whenWrite_thenEveryBranchAdmitsNothingElse() {
		List<ObjectSchemaDto> openBranches = this.branches().stream() //
				.filter(ObjectSchemaDto::isAdditionalProperties) //
				.toList();

		assertEquals(List.of(), openBranches);
	}

	// AI-10
	@Test
	void testGivenMenu_whenWrite_thenEveryBranchRequiresItsKind() {
		List<ObjectSchemaDto> branchesWithoutKind = this.branches().stream() //
				.filter(branch -> !branch.getRequired().contains("kind")) //
				.toList();

		assertEquals(List.of(), branchesWithoutKind);
	}

	// AI-9, AI-10
	@Test
	void testGivenMenu_whenWrite_thenPutHasTheWarriorAndTheFreeSlots() {
		Map<String, FieldSchemaDto> put = this.branches().get(0).getProperties();

		assertEquals(List.of("WARRIOR:5"), put.get("card").getValues());
		assertEquals(List.of("2-1", "2-2"), put.get("slot").getValues());
	}

	// AI-9, AI-10
	@Test
	void testGivenMenu_whenWrite_thenPutRequiresItsFields() {
		assertEquals(List.of("kind", "card", "slot"), this.branches().get(0).getRequired());
	}

	// AI-9, AI-10
	@Test
	void testGivenMenu_whenWrite_thenEachMoveBranchFixesItsWarrior() {
		Map<String, FieldSchemaDto> move = this.branches().get(1).getProperties();

		assertEquals("1-0", move.get("card").getConstant());
	}

	// AI-9, AI-10
	@Test
	void testGivenMenu_whenWrite_thenEachMoveBranchNeverListsItsOwnSlot() {
		Map<String, FieldSchemaDto> move = this.branches().get(1).getProperties();

		assertEquals(List.of("1-1", "1-2", "2-0", "2-1", "2-2"), move.get("slot").getValues());
	}

	// AI-9, AI-10
	@Test
	void testGivenMenu_whenWrite_thenAttackHasTheAttackersAndTheTargetsOfTheRivals() {
		Map<String, FieldSchemaDto> attack = this.branches().get(5).getProperties();

		assertEquals(List.of("1-0", "1-1", "1-2", "2-0"), attack.get("attacker").getValues());
		assertEquals(List.of("rival-1@1-0", "rival-2@0-0"), attack.get("target").getValues());
	}

	// AI-9, AI-10
	@Test
	void testGivenMenu_whenWrite_thenEquipHasTheEquipmentAndEveryCardOfTheZone() {
		Map<String, FieldSchemaDto> equip = this.branches().get(6).getProperties();

		assertEquals(List.of("EQUIPMENT:2"), equip.get("equipment").getValues());
		assertEquals(List.of("0-0", "1-0", "1-1", "1-2", "2-0"), equip.get("card").getValues());
	}

	// AI-9
	@Test
	void testGivenHandWithoutEquipment_whenWrite_thenEquipHasNoBranch() {
		this.ai.getHand().remove(AiGameFixture.EQUIPMENT_IN_HAND);

		this.schema = this.write();

		assertFalse(this.kinds().contains("EQUIP_ACTION"));
	}

	// AI-9
	@Test
	void testGivenHandWithoutWarriors_whenWrite_thenPutHasNoBranch() {
		this.ai.getHand().remove(AiGameFixture.WARRIOR_IN_HAND);

		this.schema = this.write();

		assertFalse(this.kinds().contains("PUT_ACTION"));
	}

	// AI-9
	@Test
	void testGivenAnyMenu_whenWrite_thenSurrenderHasNoBranch() {
		assertFalse(this.kinds().contains("SURRENDER_ACTION"));
	}

	private ObjectSchemaDto write() {
		AiMenu menu = new AiMenu(this.game, this.ai);
		return new AiSchemaWriter(new AiNotation()).write(menu);
	}

	private List<ObjectSchemaDto> branches() {
		return this.schema.getProperties().get("action").getAnyOf();
	}

	private List<String> kinds() {
		return this.branches().stream() //
				.map(branch -> branch.getProperties().get("kind").getConstant()) //
				.toList();
	}
}
