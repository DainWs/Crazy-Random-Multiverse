package com.dainws.games.crm.usecase.ai.prompt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.usecase.ai.AiGameFixture;
import com.dainws.games.crm.usecase.ai.AiMenu;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

class AiMessageWriterTest {

	private static final String NUMBER = "\\d+(?:\\.\\d+)?";

	ObjectMapper objectMapper;
	Game game;
	Player ai;
	UserMessageDto message;

	@BeforeEach
	void beforeEach() {
		this.objectMapper = new ObjectMapper();
		this.game = AiGameFixture.createGame();
		this.ai = this.game.getPlayer(AiGameFixture.AI_CODE);
		this.message = this.write();
	}

	// AI-7, CON-24
	@Test
	void testGivenGame_whenWrite_thenYouIsTheCodeOfThePlayer() {
		assertEquals("ai-1", this.message.getYou());
	}

	// AI-8
	@Test
	void testGivenGame_whenWrite_thenTheStateCodeIsTheCodeOfTheGame() {
		assertEquals(this.game.getCode().text(), this.message.getState().getCode());
	}

	// AI-8
	@Test
	void testGivenThreeLivingPlayers_whenWrite_thenThereIsAZoneForEachOne() {
		assertEquals(3, this.message.getState().getZones().size());
	}

	// AI-8
	@Test
	void testGivenEliminatedPlayer_whenWrite_thenItsZoneIsNotSent() {
		this.game.eliminate(this.game.getPlayer(AiGameFixture.EXPOSED_RIVAL_CODE));

		UserMessageDto messageWithoutRival = this.write();

		assertEquals(2, messageWithoutRival.getState().getZones().size());
	}

	// AI-8
	@Test
	void testGivenZone_whenWrite_thenTheOwnerHasCodeNameAndIsAlive() throws JsonProcessingException {
		OwnerDto owner = this.message.getState().getZones().get(0).getOwner();

		String expected = "{\"code\":\"ai-1\",\"name\":\"%s\",\"isAlive\":true}".formatted(this.ai.getName());
		assertEquals(expected, this.objectMapper.writeValueAsString(owner));
	}

	// AI-8
	@Test
	void testGivenLeaderAndFourWarriors_whenWrite_thenOnlyTheOccupiedSlotsAreSent() {
		List<CardDto> combatants = this.message.getState().getZones().get(0).getCombatants();

		assertEquals(5, combatants.size());
	}

	// AI-8
	@Test
	void testGivenCardOfTheBoard_whenWrite_thenItHasOnlyTheFieldsOfTheListInOrder() throws JsonProcessingException {
		CardDto card = this.message.getState().getZones().get(0).getCombatants().get(0);

		String regex = "\\{\"position\":\\{\"row\":0,\"column\":0\\},\"catalogCode\":\\{\"code\":\"\\d+\",\"type\":\"LEADER\"\\},"
				+ "\"type\":\"LEADER\",\"damage\":" + NUMBER + ",\"damageType\":\"\\w+\",\"armor\":" + NUMBER
				+ ",\"armorType\":\"\\w+\",\"health\":" + NUMBER + ",\"maxHealth\":" + NUMBER + ",\"protected\":true\\}";
		assertTrue(this.objectMapper.writeValueAsString(card).matches(regex));
	}

	// AI-8, PROT-1
	@Test
	void testGivenLeaderWithWarriors_whenWrite_thenTheLeaderIsProtected() {
		CardDto leader = this.message.getState().getZones().get(0).getCombatants().get(0);

		assertTrue(leader.getProtectedCard());
	}

	// AI-8
	@Test
	void testGivenWarriorInHand_whenWrite_thenItHasTheFieldsOfTheBoardWithoutPositionNorProtected()
			throws JsonProcessingException {
		CardDto warrior = this.message.getHand().get(0);

		String regex = "\\{\"catalogCode\":\\{\"code\":\"5\",\"type\":\"WARRIOR\"\\},\"type\":\"WARRIOR\",\"damage\":" + NUMBER
				+ ",\"damageType\":\"\\w+\",\"armor\":" + NUMBER + ",\"armorType\":\"\\w+\",\"health\":" + NUMBER
				+ ",\"maxHealth\":" + NUMBER + "\\}";
		assertTrue(this.objectMapper.writeValueAsString(warrior).matches(regex));
	}

	// AI-8, CON-27
	@Test
	void testGivenEquipmentInHand_whenWrite_thenItHasOnlyItsValues() throws JsonProcessingException {
		CardDto equipment = this.message.getHand().get(1);

		String expected = "{\"catalogCode\":{\"code\":\"2\",\"type\":\"EQUIPMENT\"},\"type\":\"EQUIPMENT\","
				+ "\"damage\":5,\"armor\":0,\"health\":0}";
		assertEquals(expected, this.objectMapper.writeValueAsString(equipment));
	}

	// AI-8, CARD-8
	@Test
	void testGivenEquipmentWithDecimals_whenWrite_thenItsValuesKeepThem() {
		Equipment equipment = Equipment.builder().withCode(3L).withDamage(-0.75).build();
		this.ai.getHand().addCard(equipment);

		CardDto equipmentDto = this.write().getHand().get(2);

		assertEquals(-0.75, equipmentDto.getDamage());
	}

	// AI-8, EQUIP-9
	@Test
	void testGivenEquipmentThatChangesTheAttacks_whenWrite_thenItSaysThem() {
		Equipment equipment = Equipment.builder().withCode(3L).withExtraAttacksPerTurn(-1).build();
		this.ai.getHand().addCard(equipment);

		CardDto equipmentDto = this.write().getHand().get(2);

		assertEquals(-1, equipmentDto.getAttacks());
	}

	// AI-9
	@Test
	void testGivenGame_whenWrite_thenPlaceListsTheWarriorAndTheFreeSlots() {
		PlaceMenuDto place = this.message.getMenu().getPlace();

		assertEquals(List.of("WARRIOR:5"), place.getCards());
		assertEquals(List.of("2-1", "2-2"), place.getSlots());
	}

	// AI-9
	@Test
	void testGivenGame_whenWrite_thenMoveHasAListForEachWarrior() {
		List<String> warriorsToMove = List.copyOf(this.message.getMenu().getMove().keySet());

		assertEquals(List.of("1-0", "1-1", "1-2", "2-0"), warriorsToMove);
	}

	// AI-9
	@Test
	void testGivenGame_whenWrite_thenAttackListsTheAttackersAndTheTargetsOfTheRivals() {
		AttackMenuDto attack = this.message.getMenu().getAttack();

		assertEquals(List.of("1-0", "1-1", "1-2", "2-0"), attack.getAttackers());
		assertEquals(List.of("rival-1@1-0", "rival-2@0-0"), attack.getTargets());
	}

	// AI-9
	@Test
	void testGivenGame_whenWrite_thenEquipListsTheEquipmentAndEveryCardOfTheZone() {
		EquipMenuDto equip = this.message.getMenu().getEquip();

		assertEquals(List.of("EQUIPMENT:2"), equip.getEquipment());
		assertEquals(List.of("0-0", "1-0", "1-1", "1-2", "2-0"), equip.getCards());
	}

	// AI-9
	@Test
	void testGivenGame_whenWrite_thenPassIsOffered() {
		assertTrue(this.message.getMenu().getPass());
	}

	// AI-9
	@Test
	void testGivenHandWithoutEquipment_whenWrite_thenEquipIsLeftOut() throws JsonProcessingException {
		this.ai.getHand().remove(AiGameFixture.EQUIPMENT_IN_HAND);

		UserMessageDto messageWithoutEquip = this.write();

		assertFalse(this.objectMapper.writeValueAsString(messageWithoutEquip.getMenu()).contains("equip"));
	}

	private UserMessageDto write() {
		AiMenu menu = new AiMenu(this.game, this.ai);
		return new AiMessageWriter(new AiNotation()).write(this.game, this.ai, menu);
	}
}
