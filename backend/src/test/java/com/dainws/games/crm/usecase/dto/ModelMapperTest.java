package com.dainws.games.crm.usecase.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.builder.CardBuilder;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.builder.PlayerBuilder;
import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.GameStatusSetter;
import com.dainws.games.crm.domain.core.TurnManager;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.board.DummyZone;
import com.dainws.games.crm.domain.core.board.Zone;
import com.dainws.games.crm.domain.core.board.ZoneWithLeader;
import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.CardTexts;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.card.statistics.Armor;
import com.dainws.games.crm.domain.core.card.statistics.ArmorType;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.usecase.dto.response.CardDto;
import com.dainws.games.crm.usecase.dto.response.CardTextsDto;
import com.dainws.games.crm.usecase.dto.response.GameDto;
import com.dainws.games.crm.usecase.dto.response.GameModeDto;
import com.dainws.games.crm.usecase.dto.response.PartyDto;
import com.dainws.games.crm.usecase.dto.response.PartyListDto;
import com.dainws.games.crm.usecase.dto.response.PlayerDto;
import com.dainws.games.crm.usecase.dto.response.UserDto;
import com.dainws.games.crm.usecase.dto.response.ZoneDto;
import com.dainws.games.crm.usecase.dto.response.ZoneSlotDto;
import com.fasterxml.jackson.databind.ObjectMapper;

class ModelMapperTest {

	private static final Coordinate WARRIOR_COORDINATE = new Coordinate(1, 0);
	private static final Coordinate EMPTY_COORDINATE = new Coordinate(1, 1);

	// CON-38
	@Test
	void testGivenUser_whenMapToDto_thenIsNotAi() {
		User user = new User("user-1", "Name", UserPlatform.WEB);

		UserDto userDto = ModelMapper.toUserDto(user);

		assertFalse(userDto.isAi());
	}

	// CON-38
	@Test
	void testGivenAiMember_whenMapToDto_thenIsAi() {
		User ai = new User("ai-1", "IA 1", UserPlatform.AI);

		UserDto userDto = ModelMapper.toUserDto(ai);

		assertTrue(userDto.isAi());
	}

	@Test
	void testGivenPlayer_whenMapToDto_thenCodeIsThePlayerCode() {
		Player player = new PlayerBuilder().build();

		PlayerDto playerDto = ModelMapper.mapPlayerToDto(player);

		assertThat(playerDto.getCode()).isEqualTo(player.getCode());
	}

	@Test
	void testGivenDeadPlayer_whenMapToDto_thenIsNotAlive() {
		Player player = new PlayerBuilder().build();
		player.die();

		PlayerDto playerDto = ModelMapper.mapPlayerToDto(player);

		assertThat(playerDto.isAlive()).isFalse();
	}

	@Test
	void testGivenDeadPlayer_whenMapToDto_thenIsSpectator() {
		Player player = new PlayerBuilder().build();
		player.die();

		PlayerDto playerDto = ModelMapper.mapPlayerToDto(player);

		assertThat(playerDto.isSpectator()).isTrue();
	}

	@Test
	void testGivenAlivePlayer_whenMapToDto_thenIsAlive() {
		Player player = new PlayerBuilder().build();

		PlayerDto playerDto = ModelMapper.mapPlayerToDto(player);

		assertThat(playerDto.isAlive()).isTrue();
	}

	@Test
	void testGivenGameNotInProgress_whenMapGame_thenThereIsNoPlayerWithTurn() {
		Game game = new GameBuilder().withNRandomPlayers(2).build();
		GameStatusSetter.setStatus(game, Status.LOADING);

		GameDto gameDto = ModelMapper.mapGameToDto(game, game.getPlayers().get(0));

		assertThat(gameDto.getPlayerWithTurn()).isNull();
	}

	@Test
	void testGivenGameWithoutTurnChange_whenMapGame_thenThereIsNoPlayerWithTurn() {
		Game game = new GameBuilder().withNRandomPlayers(2).build();
		GameStatusSetter.setStatus(game, Status.IN_PROGRESS);

		GameDto gameDto = ModelMapper.mapGameToDto(game, game.getPlayers().get(0));

		assertThat(gameDto.getPlayerWithTurn()).isNull();
	}

	@Test
	void testGivenGameInProgress_whenMapGame_thenPlayerWithTurnIsSent() {
		Game game = new GameBuilder().withNRandomPlayers(2).build();
		GameStatusSetter.setStatus(game, Status.IN_PROGRESS);
		new TurnManager().beginTurn(game, game.getTurn());

		GameDto gameDto = ModelMapper.mapGameToDto(game, game.getPlayers().get(0));

		assertThat(gameDto.getPlayerWithTurn().getCode()).isEqualTo(game.getPlayerWithTurn().getCode());
	}

	// ELIM-5
	@Test
	void testGivenEliminatedPlayer_whenMapGame_thenTheirZoneStaysInZones() {
		Game game = new GameBuilder().withNRandomPlayers(3).build();
		game.getPlayers().get(1).die();

		GameDto gameDto = ModelMapper.mapGameToDto(game, game.getPlayers().get(0));

		assertThat(gameDto.getZones()).hasSize(3);
	}

	// ELIM-5
	@Test
	void testGivenEliminatedPlayer_whenMapGame_thenTheirZoneKeepsItsPosition() {
		Game game = new GameBuilder().withNRandomPlayers(3).build();
		Player eliminated = game.getPlayers().get(1);
		eliminated.die();

		GameDto gameDto = ModelMapper.mapGameToDto(game, game.getPlayers().get(0));

		assertThat(gameDto.getZones().get(1).getOwner().getCode()).isEqualTo(eliminated.getCode());
	}

	@Test
	void testGivenGameWithoutRound_whenMapGame_thenThereIsNoRound() {
		Game game = new GameBuilder().withNRandomPlayers(2).build();

		GameDto gameDto = ModelMapper.mapGameToDto(game, game.getPlayers().get(0));

		assertThat(gameDto.getRound()).isNull();
	}

	@Test
	void testGivenParty_whenMapToDto_thenMaxUsersIsThePartyCapacity() throws NotAllowedException {
		Party party = this.createParty();
		party.setMaxUsers(6);

		PartyDto partyDto = ModelMapper.toPartyDto(party);

		assertThat(partyDto.getMaxUsers()).isEqualTo(6);
	}

	// CON-41
	@Test
	void testGivenCardOfAnUploadedDeck_whenMapCardToDto_thenItHasItsTexts() {
		Card card = CardBuilder.buildEquipment();
		card.setTexts(new CardTexts("Dragon", "It sleeps"));

		CardTextsDto textsDto = ModelMapper.mapCardToDto(card).getTexts();

		assertEquals("Dragon: It sleeps", textsDto.getName() + ": " + textsDto.getDescription());
	}

	// CON-41
	@Test
	void testGivenCardOfAnUploadedDeck_whenMapCardToDto_thenItHasNoKeysOfTexts() {
		Card card = CardBuilder.buildEquipment();
		card.setTexts(new CardTexts("Dragon", "It sleeps"));

		CardDto cardDto = ModelMapper.mapCardToDto(card);

		assertNull(cardDto.getNameKey());
		assertNull(cardDto.getDescriptionKey());
	}

	// CON-41
	@Test
	void testGivenCardOfTheServer_whenMapCardToDto_thenItHasNoTexts() {
		assertNull(ModelMapper.mapCardToDto(CardBuilder.buildEquipment()).getTexts());
	}

	// UPLOAD-4, CON-38
	@Test
	void testGivenPartyWithUploadedDeck_whenMapToDto_thenItsNameAndItsCardsAreSentWithoutItsCode() throws Exception {
		Party party = this.createParty();
		party.changeDeck(new UploadedDeckBuilder().withName("Beasts").build(), Instant.EPOCH);

		PartyDto partyDto = ModelMapper.toPartyDto(party);

		assertEquals("{\"name\":\"Beasts\",\"cardCount\":1}", new ObjectMapper().writeValueAsString(partyDto.getDeck()));
	}

	// UPLOAD-4, CON-38
	@Test
	void testGivenPartyWithTheDeckOfTheServer_whenMapToDto_thenItHasNoDeck() {
		PartyDto partyDto = ModelMapper.toPartyDto(this.createParty());

		assertNull(partyDto.getDeck());
	}

	// UPLOAD-4, CON-38
	@Test
	void testGivenPartyWithUploadedDeck_whenMapTheListToDto_thenItHasNoDeck() throws NotAllowedException {
		Party party = this.createParty();
		party.changeDeck(new UploadedDeckBuilder().build(), Instant.EPOCH);

		PartyListDto partyListDto = ModelMapper.toPartyListDto(List.of(party));

		assertNull(partyListDto.getParties().get(0).getDeck());
	}

	// PARTY-11
	@Test
	void testGivenParty_whenMapToDto_thenNameIsTheNameOfTheOwner() {
		Party party = this.createParty();

		PartyDto partyDto = ModelMapper.toPartyDto(party);

		assertThat(partyDto.getName()).isEqualTo(party.getOwner().getName());
	}

	// PARTY-11
	@Test
	void testGivenOwnerWhoLeaves_whenMapToDto_thenNameIsTheNameOfTheNewOwner() throws NotAllowedException {
		Party party = this.createParty();
		User newcomer = new User("user-2", "Newcomer", UserPlatform.WEB);
		party.add(newcomer);
		party.remove(party.getOwner());

		PartyDto partyDto = ModelMapper.toPartyDto(party);

		assertThat(partyDto.getName()).isEqualTo("Newcomer");
	}

	// PARTY-3
	@Test
	void testGivenParty_whenMapToDto_thenGameModeIsTheOneOfTheParty() {
		PartyDto partyDto = ModelMapper.toPartyDto(this.createParty());

		assertThat(partyDto.getGameMode()).isEqualTo(GameModeDto.CLASSIC);
	}

	@Test
	void testGivenParty_whenMapToDto_thenOwnerCarriesThePublicUserId() {
		Party party = this.createParty();

		PartyDto partyDto = ModelMapper.toPartyDto(party);

		assertThat(partyDto.getOwner().getId()).isEqualTo(party.getOwner().getCode().text());
	}

	@Test
	void testGivenParty_whenMapToDto_thenUsersCarryThePublicUserId() {
		Party party = this.createParty();

		PartyDto partyDto = ModelMapper.toPartyDto(party);

		assertThat(partyDto.getUsers()).extracting(UserDto::getId).containsExactly(party.getOwner().getCode().text());
	}

	@Test
	void testGivenPartyWithoutGame_whenMapToDto_thenPartyIsNotLocked() {
		PartyDto partyDto = ModelMapper.toPartyDto(this.createParty());

		assertThat(partyDto.isLocked()).isFalse();
	}

	@Test
	void testGivenPartyWithGame_whenMapToDto_thenPartyIsLocked() {
		Party party = this.createParty();
		party.setCurrentGame(new GameCode());

		PartyDto partyDto = ModelMapper.toPartyDto(party);

		assertThat(partyDto.isLocked()).isTrue();
	}

	// AI-6, CON-38
	@Test
	void testGivenPartyWithoutAis_whenMapToDto_thenAiIsNotAvailable() {
		PartyDto partyDto = ModelMapper.toPartyDto(this.createParty());

		assertFalse(partyDto.isAiAvailable());
	}

	// AI-6, CON-38
	@Test
	void testGivenPartyThatAllowsAis_whenMapToDto_thenAiIsAvailable() {
		Party party = this.createParty();
		party.allowAis();

		PartyDto partyDto = ModelMapper.toPartyDto(party);

		assertTrue(partyDto.isAiAvailable());
	}

	@Test
	void testGivenAlivePlayer_whenMapToDto_thenIsNotSpectator() {
		Player player = new PlayerBuilder().build();

		PlayerDto playerDto = ModelMapper.mapPlayerToDto(player);

		assertThat(playerDto.isSpectator()).isFalse();
	}

	@Test
	void testGivenZoneWithLeader_whenMapZone_thenLeaderSlotAllowsLeader() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneSeenByAnotherPlayer();

		ZoneSlotDto leaderSlot = zoneDto.getCombatants()[0][0];

		assertThat(leaderSlot.getAllowedCombatant()).isEqualTo(CardType.LEADER);
	}

	@Test
	void testGivenZoneWithLeader_whenMapZone_thenWarriorSlotAllowsWarrior() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneSeenByAnotherPlayer();

		ZoneSlotDto warriorSlot = zoneDto.getCombatants()[1][0];

		assertThat(warriorSlot.getAllowedCombatant()).isEqualTo(CardType.WARRIOR);
	}

	@Test
	void testGivenEmptySlot_whenMapZone_thenSlotHasNoCombatant() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneSeenByAnotherPlayer();

		assertThat(this.combatantAt(zoneDto, EMPTY_COORDINATE)).isNull();
	}

	@Test
	void testGivenProtectedLeader_whenMapZone_thenLeaderIsProtected() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneSeenByAnotherPlayer();

		CardDto leaderDto = zoneDto.getCombatants()[0][0].getCombatant();

		assertThat(leaderDto.isProtectedCard()).isTrue();
	}

	@Test
	void testGivenProtectedLeader_whenMapZone_thenLeaderIsNotTargetable() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneSeenByAnotherPlayer();

		CardDto leaderDto = zoneDto.getCombatants()[0][0].getCombatant();

		assertThat(leaderDto.isTargetable()).isFalse();
	}

	@Test
	void testGivenExposedEnemyWarrior_whenMapZone_thenWarriorIsNotProtected() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneSeenByAnotherPlayer();

		CardDto warriorDto = this.combatantAt(zoneDto, WARRIOR_COORDINATE);

		assertThat(warriorDto.isProtectedCard()).isFalse();
	}

	@Test
	void testGivenExposedEnemyWarrior_whenMapZone_thenWarriorIsTargetableForViewer() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneSeenByAnotherPlayer();

		CardDto warriorDto = this.combatantAt(zoneDto, WARRIOR_COORDINATE);

		assertThat(warriorDto.isTargetable()).isTrue();
	}

	@Test
	void testGivenViewerIsOwner_whenMapZone_thenCardsAreNotTargetable() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneSeenByItsOwner();

		CardDto warriorDto = this.combatantAt(zoneDto, WARRIOR_COORDINATE);

		assertThat(warriorDto.isTargetable()).isFalse();
	}

	@Test
	void testGivenOwnWarriorThatCanAttackOnItsTurn_whenMapZone_thenAttackIsAvailable() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneOfThePlayerWithTurnSeenByItsOwner();

		CardDto warriorDto = this.combatantAt(zoneDto, WARRIOR_COORDINATE);

		assertThat(warriorDto.isAttackAvailable()).isTrue();
	}

	@Test
	void testGivenOwnWarriorOutsideItsTurn_whenMapZone_thenAttackIsNotAvailable() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneOfThePlayerWithoutTurnSeenByItsOwner();

		CardDto warriorDto = this.combatantAt(zoneDto, WARRIOR_COORDINATE);

		assertThat(warriorDto.isAttackAvailable()).isFalse();
	}

	@Test
	void testGivenRivalWarrior_whenMapZone_thenAttackIsNotAvailable() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneSeenByAnotherPlayer();

		CardDto warriorDto = this.combatantAt(zoneDto, WARRIOR_COORDINATE);

		assertThat(warriorDto.isAttackAvailable()).isFalse();
	}

	@Test
	void testGivenOwnProtectedLeaderOnItsTurn_whenMapZone_thenAttackIsNotAvailable() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneOfThePlayerWithTurnSeenByItsOwner();

		CardDto leaderDto = zoneDto.getCombatants()[0][0].getCombatant();

		assertThat(leaderDto.isAttackAvailable()).isFalse();
	}

	@Test
	void testGivenSpectatorViewer_whenMapZone_thenCardsAreNotTargetable() throws NotAllowedException {
		Player spectator = new PlayerBuilder().withCode("viewer").build();
		spectator.die();

		ZoneDto zoneDto = this.mapZoneSeenBy(spectator);

		assertThat(this.combatantAt(zoneDto, WARRIOR_COORDINATE).isTargetable()).isFalse();
	}

	@Test
	void testGivenWarrior_whenMapCard_thenCardCodeTravelsAsText() {
		Warrior warrior = CardBuilder.buildCommonWarrior();

		CardDto cardDto = ModelMapper.mapCardToDto(warrior);

		assertThat(cardDto.getCatalogCode().getCode())
				.isEqualTo(String.valueOf(warrior.getCode().code()));
	}

	@Test
	void testGivenLeader_whenMapCard_thenDtoHasNoDescription() {
		Leader leader = CardBuilder.buildLeader();

		CardDto cardDto = ModelMapper.mapCardToDto(leader);

		assertThat(cardDto.getDescriptionKey()).isNull();
	}

	@Test
	void testGivenWarrior_whenMapCard_thenDtoHasTheDescriptionKey() {
		Warrior warrior = CardBuilder.buildCommonWarrior();

		CardDto cardDto = ModelMapper.mapCardToDto(warrior);

		assertThat(cardDto.getDescriptionKey()).isEqualTo("card.%s.description".formatted(warrior.getCode()));
	}

	@Test
	void testGivenEquippedWarrior_whenMapCard_thenDtoContainsEquipment() {
		Warrior warrior = CardBuilder.buildCommonWarrior();
		warrior.equip(CardBuilder.buildEquipment());

		CardDto cardDto = ModelMapper.mapCardToDto(warrior);

		assertThat(cardDto.getEquipment().get(0).getType()).isEqualTo(CardType.EQUIPMENT);
	}

	@Test
	void testGivenWarriorWithTwoPieces_whenMapCard_thenDtoListsBothPieces() {
		Warrior warrior = CardBuilder.buildCommonWarrior();
		warrior.equip(CardBuilder.buildEquipment());
		warrior.equip(CardBuilder.buildEquipment());

		CardDto cardDto = ModelMapper.mapCardToDto(warrior);

		assertThat(cardDto.getEquipment()).hasSize(2);
	}

	// CardDto: the type of a statistic with value 0 is sent
	@Test
	void testGivenWarriorWithoutArmorOfMagicType_whenMapCard_thenDtoKeepsTheArmorType() {
		Warrior warrior = Warrior.commonWarriorBuilder() //
				.withCode(1L) //
				.withPhysicalDamage(5) //
				.withArmor(Armor.newInstance(0, ArmorType.MAGIC)) //
				.withHealth(10) //
				.build();

		CardDto cardDto = ModelMapper.mapCardToDto(warrior);

		assertThat(cardDto.getArmorType()).isEqualTo(ArmorType.MAGIC);
	}

	// CARD-9, CON-33
	@Test
	void testGivenWarriorWithoutHealth_whenMapCard_thenDtoHasTheZero() {
		Warrior warrior = Warrior.commonWarriorBuilder() //
				.withCode(1L) //
				.withPhysicalDamage(5) //
				.withPhysicalArmor(50) //
				.withHealth(0) //
				.build();

		CardDto cardDto = ModelMapper.mapCardToDto(warrior);

		assertThat(List.of(cardDto.getHealth(), cardDto.getMaxHealth())).containsOnly(0.0);
	}

	// CON-33
	@Test
	void testGivenWarriorWithoutDamageNorArmor_whenMapCard_thenDtoHasTheZeros() {
		Warrior warrior = Warrior.commonWarriorBuilder() //
				.withCode(1L) //
				.withPhysicalDamage(0) //
				.withPhysicalArmor(0) //
				.withHealth(10) //
				.build();

		CardDto cardDto = ModelMapper.mapCardToDto(warrior);

		assertThat(List.of(cardDto.getDamage(), cardDto.getArmor())).containsOnly(0.0);
	}

	// BOARD-9
	@Test
	void testGivenWarriorThatUsedOneOfThreeAttacks_whenMapCard_thenDtoHasTheAttacksAndTheOnesLeft() {
		Warrior warrior = Warrior.commonWarriorBuilder() //
				.withCode(1L) //
				.withPhysicalDamage(1) //
				.withNoneArmor() //
				.withHealth(10) //
				.withAttacksPerTurn(3) //
				.build();
		CardBuilder.buildLeader().receiveDamageFrom(warrior);

		CardDto cardDto = ModelMapper.mapCardToDto(warrior);

		assertThat(List.of(cardDto.getAttacks(), cardDto.getAttacksLeft())).containsExactly(3, 2);
	}

	// BOARD-9
	@Test
	void testGivenLeaderThatUsedItsAttack_whenMapCard_thenDtoHasNoneLeft() {
		Leader leader = CardBuilder.buildLeader();
		CardBuilder.buildLeader().receiveDamageFrom(leader);

		CardDto cardDto = ModelMapper.mapCardToDto(leader);

		assertThat(List.of(cardDto.getAttacks(), cardDto.getAttacksLeft())).containsExactly(1, 0);
	}

	// CON-34, EQUIP-9
	@Test
	void testGivenEquipmentThatTakesAnAttack_whenMapCard_thenDtoHasWhatItAdds() {
		Equipment equipment = Equipment.builder().withCode(1L).withExtraAttacksPerTurn(-1).build();

		CardDto cardDto = ModelMapper.mapCardToDto(equipment);

		assertThat(cardDto.getAttacks()).isEqualTo(-1);
	}

	// CON-34
	@Test
	void testGivenEquipment_whenMapCard_thenDtoHasNoAttacksLeft() {
		CardDto cardDto = ModelMapper.mapCardToDto(CardBuilder.buildEquipment());

		assertThat(cardDto.getAttacksLeft()).isNull();
	}

	// CARD-8
	@Test
	void testGivenWarriorWithDecimals_whenMapCard_thenDtoHasThem() {
		Warrior warrior = Warrior.commonWarriorBuilder() //
				.withCode(1L) //
				.withPhysicalDamage(0.8) //
				.withNoneArmor() //
				.withHealth(10) //
				.build();

		CardDto cardDto = ModelMapper.mapCardToDto(warrior);

		assertThat(cardDto.getDamage()).isEqualTo(0.8);
	}

	@Test
	void testGivenEquippedWarrior_whenMapCard_thenDamageIncludesTheEquipment() {
		Warrior warrior = Warrior.commonWarriorBuilder() //
				.withCode(1L) //
				.withPhysicalDamage(0.1) //
				.withNoneArmor() //
				.withHealth(10) //
				.build();
		warrior.equip(Equipment.builder().withCode(2L).withDamage(0.2).build());

		CardDto cardDto = ModelMapper.mapCardToDto(warrior);

		assertThat(cardDto.getDamage()).isEqualTo(0.3);
	}

	@Test
	void testGivenZoneWithLeader_whenMapZone_thenTypeIsBase() throws NotAllowedException {
		ZoneDto zoneDto = this.mapZoneSeenByAnotherPlayer();

		assertThat(zoneDto.getType()).isEqualTo("BASE");
	}

	@Test
	void testGivenZone_whenMapZone_thenTypeIsTheTextOfTheZoneType() {
		Player owner = new PlayerBuilder().withCode("owner").build();
		DummyZone zone = new DummyZone();
		zone.setOwner(owner);
		Player viewer = new PlayerBuilder().withCode("viewer").build();

		ZoneDto zoneDto = this.mapZone(zone, owner, viewer);

		assertThat(zoneDto.getType()).isEqualTo(zone.getType().text());
	}

	private CardDto combatantAt(ZoneDto zoneDto, Coordinate coordinate) {
		ZoneSlotDto[] row = zoneDto.getCombatants()[coordinate.getRow()];
		return row[coordinate.getColumn()].getCombatant();
	}

	private ZoneDto mapZoneSeenByAnotherPlayer() throws NotAllowedException {
		Player viewer = new PlayerBuilder().withCode("viewer").build();
		return this.mapZoneSeenBy(viewer);
	}

	private ZoneDto mapZoneSeenByItsOwner() throws NotAllowedException {
		return this.mapZoneSeenBy(this.createOwner());
	}

	private ZoneDto mapZoneOfThePlayerWithTurnSeenByItsOwner() throws NotAllowedException {
		Game game = this.createGameWithTwoPlayers();
		Player owner = game.getPlayerWithTurn();
		return this.mapZone(game, this.createZoneWithLeaderAndWarrior(owner), owner, owner);
	}

	private ZoneDto mapZoneOfThePlayerWithoutTurnSeenByItsOwner() throws NotAllowedException {
		Game game = this.createGameWithTwoPlayers();
		Player owner = game.getPlayers().stream() //
				.filter(player -> !player.equals(game.getPlayerWithTurn())) //
				.findFirst().orElseThrow();
		return this.mapZone(game, this.createZoneWithLeaderAndWarrior(owner), owner, owner);
	}

	private ZoneDto mapZoneSeenBy(Player viewer) throws NotAllowedException {
		Player owner = this.createOwner();
		return this.mapZone(this.createZoneWithLeaderAndWarrior(owner), owner, viewer);
	}

	private ZoneWithLeader createZoneWithLeaderAndWarrior(Player owner) throws NotAllowedException {
		ZoneWithLeader zone = new ZoneWithLeader(2, 2);
		zone.setOwner(owner);
		Leader leader = CardBuilder.buildLeader();
		Warrior warrior = CardBuilder.buildCommonWarrior();
		zone.putCombatant(ZoneWithLeader.LEADER_COORDINATE, leader);
		zone.putCombatant(WARRIOR_COORDINATE, warrior);
		return zone;
	}

	private ZoneDto mapZone(Zone zone, Player owner, Player viewer) {
		Game game = new GameBuilder().withPlayers(owner, viewer).build();
		return this.mapZone(game, zone, owner, viewer);
	}

	private ZoneDto mapZone(Game game, Zone zone, Player owner, Player viewer) {
		game.getBoard().setZone(owner, zone);
		return ModelMapper.mapPlayerZoneToDto(game, owner, viewer);
	}

	private Game createGameWithTwoPlayers() {
		return new GameBuilder().withNRandomPlayers(2).build();
	}

	private Party createParty() {
		User owner = new User("user-1", "Owner", UserPlatform.WEB);
		return new PartyBuilder() //
				.withOwner(owner) //
				.build();
	}

	private Player createOwner() {
		return new PlayerBuilder().withCode("owner").build();
	}
}
