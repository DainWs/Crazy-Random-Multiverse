package com.dainws.games.crm.domain.core.card;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.core.card.statistics.Armor;
import com.dainws.games.crm.domain.core.card.statistics.ArmorType;
import com.dainws.games.crm.domain.core.card.statistics.Damage;
import com.dainws.games.crm.domain.core.card.statistics.DamageType;

class CombatantEquipmentTest {

	private static final long CODE = 1L;

	@Test
	void testGivenSeveralPieces_whenEquip_thenDamageAddsUp() {
		Warrior warrior = this.warriorWith(5, 0, 10);

		warrior.equip(this.equipmentWithDamage(5));
		warrior.equip(this.equipmentWithDamage(10));

		assertEquals(20, warrior.getDamage().getValue().number());
	}

	@Test
	void testGivenSeveralPieces_whenGetEquipment_thenAllOfThemAreListed() {
		Warrior warrior = this.warriorWith(5, 0, 10);

		warrior.equip(this.equipmentWithDamage(5));
		warrior.equip(this.equipmentWithDamage(10));

		assertEquals(2, warrior.getEquipment().size());
	}

	// CON-21
	@Test
	void testGivenWarrior_whenEquipPieceThatTakesHealth_thenOutcomeHasTheHealthLost() {
		Warrior warrior = this.warriorWith(5, 0, 10);

		CombatResult outcome = warrior.equip(this.equipmentWithHealth(-4));

		assertEquals(4, outcome.getTargetHealthDamage().number());
	}

	// CON-21, EQUIP-5
	@Test
	void testGivenWarriorWithTwoHealth_whenEquipPieceThatTakesMore_thenOutcomeHasOnlyTheHealthItHad() {
		Warrior warrior = this.warriorWith(5, 0, 2);

		CombatResult outcome = warrior.equip(this.equipmentWithHealth(-5));

		assertEquals(2, outcome.getTargetHealthDamage().number());
	}

	// CON-21
	@Test
	void testGivenWarriorWithArmor_whenEquipPieceThatTakesArmor_thenOutcomeHasTheArmorLost() {
		Warrior warrior = this.warriorWith(5, 10, 10);

		CombatResult outcome = warrior.equip(this.equipmentWithArmor(-3));

		assertEquals(3, outcome.getTargetArmorDamage().number());
	}

	// CON-21
	@Test
	void testGivenWarrior_whenEquipPieceThatAddsHealth_thenOutcomeHasNoHealthLost() {
		Warrior warrior = this.warriorWith(5, 0, 10);

		CombatResult outcome = warrior.equip(this.equipmentWithHealth(5));

		assertEquals(0, outcome.getTargetHealthDamage().number());
	}

	// CON-21, EQUIP-5
	@Test
	void testGivenWarriorWithTwoHealth_whenEquipPieceThatTakesIt_thenOutcomeSaysTheTargetIsDead() {
		Warrior warrior = this.warriorWith(5, 0, 2);

		CombatResult outcome = warrior.equip(this.equipmentWithHealth(-2));

		assertTrue(outcome.isTargetDead());
	}

	// EQUIP-9
	@Test
	void testGivenSeveralPieces_whenEquip_thenAttacksPerTurnAddUp() {
		Warrior warrior = this.warriorWith(5, 0, 10);

		warrior.equip(this.equipmentWithAttacks(3));
		warrior.equip(this.equipmentWithAttacks(-1));

		assertEquals(3, warrior.getAttacksPerTurn());
	}

	// EQUIP-9
	@Test
	void testGivenWarriorThatHasAttacked_whenEquipPieceWithOneAttack_thenItCanAttackAgain() {
		Warrior warrior = this.warriorWith(5, 0, 10);
		this.attackWith(warrior);

		warrior.equip(this.equipmentWithAttacks(1));

		assertEquals(1, warrior.getAttacksLeft());
	}

	// EQUIP-9, BOARD-8
	@Test
	void testGivenWarriorInPlacementCooldown_whenEquipPieceWithOneAttack_thenItCannotAttack() {
		Warrior warrior = this.warriorWith(5, 0, 10);
		warrior.startPlacementCooldown();

		warrior.equip(this.equipmentWithAttacks(1));

		assertFalse(warrior.canAttack());
	}

	// EQUIP-9, BOARD-9
	@Test
	void testGivenWarriorWithPieceOfOneAttack_whenRestoreAttacks_thenItHasTheTotal() {
		Warrior warrior = this.warriorWith(5, 0, 10);
		warrior.startPlacementCooldown();
		warrior.equip(this.equipmentWithAttacks(1));

		warrior.restoreAttacks();

		assertEquals(2, warrior.getAttacksLeft());
	}

	// EQUIP-9
	@Test
	void testGivenLeader_whenEquipPieceThatTakesItsAttack_thenItCannotAttack() {
		Leader leader = new Leader(CODE);

		leader.equip(this.equipmentWithAttacks(-1));

		assertFalse(leader.canAttack());
	}

	// EQUIP-9
	@Test
	void testGivenWarrior_whenEquipPieceThatTakesMoreAttacksThanItHas_thenAttacksPerTurnAreZero() {
		Warrior warrior = this.warriorWith(5, 0, 10);

		warrior.equip(this.equipmentWithAttacks(-5));

		assertEquals(0, warrior.getAttacksPerTurn());
	}

	// EQUIP-9
	@Test
	void testGivenWarriorThatHasAttacked_whenEquipPiecesThatCancelOut_thenItCannotAttackAgain() {
		Warrior warrior = this.warriorWith(5, 0, 10);
		this.attackWith(warrior);

		warrior.equip(this.equipmentWithAttacks(-1));
		warrior.equip(this.equipmentWithAttacks(1));

		assertFalse(warrior.canAttack());
	}

	// EQUIP-5
	@Test
	void testGivenWarriorWithTwoHealth_whenEquipPieceWithHealthPenalty_thenHealthIsZero() {
		Warrior warrior = this.warriorWith(5, 0, 2);

		warrior.equip(this.equipmentWithHealth(-5));

		assertEquals(0, warrior.getHealth().getValue().number());
	}

	// EQUIP-5
	@Test
	void testGivenWarriorWithArmorAndTwoHealth_whenEquipPieceWithHealthPenalty_thenWarriorIsDead() {
		Warrior warrior = this.warriorWith(5, 10, 2);

		warrior.equip(this.equipmentWithHealth(-5));

		assertFalse(warrior.isAlive());
	}

	// EQUIP-5
	@Test
	void testGivenWarriorWithHalfAPointOfHealth_whenEquipPieceWithoutHealth_thenHealthDoesNotChange() {
		Warrior warrior = this.warriorWith(5, 0, 10);
		warrior.receiveDamageFrom(this.warriorWith(9.5, 0, 10));

		warrior.equip(this.equipmentWithDamage(5));

		assertEquals(0.5, warrior.getHealth().getValue().number());
	}

	// EQUIP-5
	@Test
	void testGivenWarriorWithSixOfTenHealth_whenEquipPenaltyThenBonus_thenHealthIsSixAgain() {
		Warrior warrior = this.warriorWith(5, 0, 10);
		warrior.receiveDamageFrom(this.warriorWith(4, 0, 10));

		warrior.equip(this.equipmentWithHealth(-5));
		warrior.equip(this.equipmentWithHealth(5));

		assertEquals(6, warrior.getHealth().getValue().number());
	}

	// EQUIP-5
	@Test
	void testGivenWarriorWithHealth_whenEquipmentTakesItsArmor_thenWarriorIsAlive() {
		Warrior warrior = this.warriorWith(5, 10, 10);

		warrior.equip(this.equipmentWithArmor(-10));

		assertTrue(warrior.isAlive());
	}

	// CARD-9
	@Test
	void testGivenWarriorWithoutHealth_whenItHasArmor_thenWarriorIsAlive() {
		Warrior warrior = this.warriorWith(5, 50, 0);

		assertTrue(warrior.isAlive());
	}

	// CARD-9, COMBAT-7
	@Test
	void testGivenWarriorWithoutHealth_whenAnAttackTakesItsArmor_thenWarriorIsDead() {
		Warrior warrior = this.warriorWith(5, 2, 0);

		warrior.receiveDamageFrom(this.warriorWith(2, 0, 10));

		assertFalse(warrior.isAlive());
	}

	// CARD-9
	@Test
	void testGivenWarriorWithoutHealth_whenDamageIgnoresItsArmor_thenWarriorIsAlive() {
		Warrior warrior = this.warriorWith(5, 50, 0);

		warrior.receiveDamageFrom(this.magicWarriorWithDamage(100));

		assertTrue(warrior.isAlive());
	}

	// CARD-9, EQUIP-5
	@Test
	void testGivenWarriorWithoutHealth_whenEquipmentTakesItsArmor_thenWarriorIsDead() {
		Warrior warrior = this.warriorWith(5, 50, 0);

		warrior.equip(this.equipmentWithArmor(-50));

		assertFalse(warrior.isAlive());
	}

	// CARD-9
	@Test
	void testGivenWarriorWithoutHealth_whenEquipHealthAndLoseItsArmor_thenWarriorIsAlive() {
		Warrior warrior = this.warriorWith(5, 2, 0);
		warrior.equip(this.equipmentWithHealth(5));

		warrior.receiveDamageFrom(this.warriorWith(2, 0, 10));

		assertTrue(warrior.isAlive());
	}

	// CARD-9
	@Test
	void testGivenWarriorWithoutHealthThatGotSome_whenAnAttackTakesIt_thenWarriorIsDead() {
		Warrior warrior = this.warriorWith(5, 50, 0);
		warrior.equip(this.equipmentWithHealth(5));

		warrior.receiveDamageFrom(this.magicWarriorWithDamage(5));

		assertFalse(warrior.isAlive());
	}

	// CARD-9
	@Test
	void testGivenWarriorWithoutHealthThatGotSome_whenEquipmentTakesIt_thenWarriorIsDead() {
		Warrior warrior = this.warriorWith(5, 50, 0);
		warrior.equip(this.equipmentWithHealth(5));

		warrior.equip(this.equipmentWithHealth(-5));

		assertFalse(warrior.isAlive());
	}

	// CARD-9, EQUIP-5
	@Test
	void testGivenWarriorWithoutHealth_whenEquipPenaltyThenBonus_thenItStillHasNoHealth() {
		Warrior warrior = this.warriorWith(5, 50, 0);

		warrior.equip(this.equipmentWithHealth(-5));
		warrior.equip(this.equipmentWithHealth(5));

		assertEquals(0, warrior.getHealth().getValue().number());
	}

	// CARD-9, EQUIP-5
	@Test
	void testGivenWarriorWithoutHealth_whenEquipPenaltyThenBonus_thenWarriorIsAlive() {
		Warrior warrior = this.warriorWith(5, 50, 0);

		warrior.equip(this.equipmentWithHealth(-5));
		warrior.equip(this.equipmentWithHealth(5));

		assertTrue(warrior.isAlive());
	}

	@Test
	void testGivenWarriorWithThreeDamage_whenEquipPenaltyThenBonus_thenLimitAppliesToTheTotal() {
		Warrior warrior = this.warriorWith(3, 0, 10);

		warrior.equip(Equipment.builder().withCode(CODE).withDamageDebuff(5).build());
		warrior.equip(this.equipmentWithDamage(4));

		assertEquals(2, warrior.getDamage().getValue().number());
	}

	@Test
	void testGivenWarriorWithoutArmorOfMagicType_whenEquipArmor_thenArmorHasTheMagicType() {
		Armor magicArmorWithoutValue = Armor.newInstance(0, ArmorType.MAGIC);
		Warrior warrior = Warrior.commonWarriorBuilder()
				.withCode(CODE)
				.withPhysicalDamage(5)
				.withArmor(magicArmorWithoutValue)
				.withHealth(10)
				.build();

		warrior.equip(Equipment.builder().withCode(CODE).withArmor(5).build());

		assertEquals(ArmorType.MAGIC, warrior.getArmor().getType());
	}

	@Test
	void testGivenWarriorWithoutArmorOfMagicType_whenEquipArmor_thenArmorHasTheValue() {
		Armor magicArmorWithoutValue = Armor.newInstance(0, ArmorType.MAGIC);
		Warrior warrior = Warrior.commonWarriorBuilder()
				.withCode(CODE)
				.withPhysicalDamage(5)
				.withArmor(magicArmorWithoutValue)
				.withHealth(10)
				.build();

		warrior.equip(Equipment.builder().withCode(CODE).withArmor(5).build());

		assertEquals(5, warrior.getArmor().getValue().number());
	}

	@Test
	void testGivenWarriorWithoutDamageOfMagicType_whenEquipDamage_thenDamageHasTheMagicType() {
		Damage magicDamageWithoutValue = Damage.newInstance(0, DamageType.MAGIC);
		Warrior warrior = Warrior.commonWarriorBuilder()
				.withCode(CODE)
				.withDamage(magicDamageWithoutValue)
				.withNoneArmor()
				.withHealth(10)
				.build();

		warrior.equip(this.equipmentWithDamage(5));

		assertEquals(DamageType.MAGIC, warrior.getDamage().getType());
	}

	// EQUIP-6
	@Test
	void testGivenHealthBonus_whenEquip_thenCurrentAndMaximumHealthRise() {
		Warrior warrior = this.warriorWith(5, 0, 10);

		warrior.equip(Equipment.builder().withCode(CODE).withHealthBuff(5).build());

		assertEquals(15, warrior.getHealth().getValue().number());
		assertEquals(15, warrior.getHealth().getMaxValue().number());
	}

	// EQUIP-6
	@Test
	void testGivenWarriorThatLostHealth_whenEquipHealthBonus_thenTheDamageTakenIsKept() {
		Warrior warrior = this.warriorWith(5, 0, 10);
		warrior.receiveDamageFrom(this.warriorWith(4, 0, 10));

		warrior.equip(Equipment.builder().withCode(CODE).withHealthBuff(5).build());

		assertEquals(11, warrior.getHealth().getValue().number());
		assertEquals(15, warrior.getHealth().getMaxValue().number());
	}

	// EQUIP-6
	@Test
	void testGivenWarriorThatLostArmor_whenEquipArmorBonus_thenTheArmorTakenIsKept() {
		Warrior warrior = this.warriorWith(5, 10, 10);
		warrior.receiveDamageFrom(this.warriorWith(4, 0, 10));

		warrior.equip(Equipment.builder().withCode(CODE).withArmor(5).build());

		assertEquals(11, warrior.getArmor().getValue().number());
	}

	// CARD-8
	@Test
	void testGivenPiecesWithDecimals_whenEquip_thenDamageIsExact() {
		Warrior warrior = this.warriorWith(0.1, 0, 10);

		warrior.equip(this.equipmentWithDamage(0.2));
		warrior.equip(this.equipmentWithDamage(0.4));

		assertEquals(0.7, warrior.getDamage().getValue().number());
	}

	private Equipment equipmentWithDamage(double amount) {
		return Equipment.builder().withCode(CODE).withDamageBuff(amount).build();
	}

	private Equipment equipmentWithArmor(double amount) {
		return Equipment.builder().withCode(CODE).withArmor(amount).build();
	}

	private Equipment equipmentWithHealth(double amount) {
		return Equipment.builder().withCode(CODE).withHealth(amount).build();
	}

	private Equipment equipmentWithAttacks(int amount) {
		return Equipment.builder().withCode(CODE).withExtraAttacksPerTurn(amount).build();
	}

	private void attackWith(Warrior warrior) {
		Warrior target = this.warriorWith(5, 0, 10);
		target.receiveDamageFrom(warrior);
	}

	private Warrior magicWarriorWithDamage(double damage) {
		return Warrior.commonWarriorBuilder()
				.withCode(CODE)
				.withMagicDamage(damage)
				.withNoneArmor()
				.withHealth(10)
				.build();
	}

	private Warrior warriorWith(double damage, double armor, double health) {
		return Warrior.commonWarriorBuilder()
				.withCode(CODE)
				.withPhysicalDamage(damage)
				.withPhysicalArmor(armor)
				.withHealth(health)
				.build();
	}
}
