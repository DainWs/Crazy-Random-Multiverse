package com.dainws.games.crm.domain.core.card;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.builder.CardBuilder;
import com.dainws.games.crm.domain.core.card.statistics.Armor;
import com.dainws.games.crm.domain.core.card.statistics.Damage;
import com.dainws.games.crm.domain.core.card.statistics.Health;

class WarriorTest extends CombatantCardTest {

	@Test
	void testGivenCommonWarrior_whenIsRarityUncommon_thenReturnFalse() {
		Warrior warrior = Warrior.commonWarriorBuilder()
				.withCode(0L)
				.withNoneDamage()
				.withNoneArmor()
				.withHealth(1)
				.build();

		boolean result = warrior.isRarity(WarriorRarity.UNCOMMON);

		assertFalse(result);
	}

	@Test
	void testGivenCommonWarrior_whenIsRarityCommon_thenReturnTrue() {
		Warrior warrior = Warrior.commonWarriorBuilder()
				.withCode(0L)
				.withNoneDamage()
				.withNoneArmor()
				.withHealth(1)
				.build();

		boolean result = warrior.isRarity(WarriorRarity.COMMON);

		assertTrue(result);
	}

	// CARD-6
	@Test
	void testGivenWarriorWithEquipment_whenCopy_thenCopyHasItsStatisticsAndItsEquipment() {
		Warrior warrior = this.warriorWithAttacks(3);
		warrior.equip(CardBuilder.buildEquipment());

		Warrior copy = warrior.copy();

		assertEquals(warrior.toString(), copy.toString());
	}

	// CARD-6
	@Test
	void testGivenWarriorWithEquipment_whenItsCopyIsEquipped_thenTheWarriorDoesNotChange() {
		Warrior warrior = this.warriorWith(5, 10);
		warrior.equip(Equipment.builder().withCode(1).withDamageBuff(15).build());

		warrior.copy().equip(Equipment.builder().withCode(2).withDamageBuff(15).build());

		assertEquals(20, warrior.getDamage().getValue().number());
	}

	// EQUIP-9
	@Test
	void testGivenWarriorWithEquipmentOfOneAttack_whenCopy_thenCopyAddsItOnce() {
		Warrior warrior = this.warriorWithAttacks(1);
		warrior.equip(Equipment.builder().withCode(1).withExtraAttacksPerTurn(1).build());

		assertEquals(2, warrior.copy().getAttacksPerTurn());
	}

	@Test
	void testGivenPlacedWarrior_whenCanAttack_thenReturnFalse() {
		Warrior warrior = new CardBuilder().buildFullValidWarrior();

		warrior.startPlacementCooldown();

		assertFalse(warrior.canAttack());
	}

	@Test
	void testGivenPlacedWarrior_whenRestoreAttacks_thenItCanAttack() {
		Warrior warrior = new CardBuilder().buildFullValidWarrior();
		warrior.startPlacementCooldown();

		warrior.restoreAttacks();

		assertTrue(warrior.canAttack());
	}

	// BOARD-9
	@Test
	void testGivenWarriorWithOneAttack_whenItAttacks_thenItCannotAttackAgain() {
		Warrior attacker = this.warriorWith(1, 10);

		this.warriorWith(1, 10).receiveDamageFrom(attacker);

		assertFalse(attacker.canAttack());
	}

	// BOARD-9
	@Test
	void testGivenWarriorWithThreeAttacks_whenItAttacksOnce_thenItHasTwoLeft() {
		Warrior attacker = this.warriorWithAttacks(3);

		this.warriorWith(1, 10).receiveDamageFrom(attacker);

		assertEquals(2, attacker.getAttacksLeft());
	}

	// BOARD-9
	@Test
	void testGivenWarriorWithTwoAttacks_whenItAttacksTwice_thenItCannotAttackAgain() {
		Warrior attacker = this.warriorWithAttacks(2);
		Warrior target = this.warriorWith(1, 10);

		target.receiveDamageFrom(attacker);
		target.receiveDamageFrom(attacker);

		assertFalse(attacker.canAttack());
	}

	// BOARD-9
	@Test
	void testGivenWarriorWithoutAttacksLeft_whenItAttacks_thenThrowIllegalStateException() {
		Warrior warrior = new CardBuilder().buildFullValidWarrior();
		warrior.startPlacementCooldown();
		Warrior target = new CardBuilder().buildFullValidWarrior();

		assertThrows(IllegalStateException.class, () -> target.receiveDamageFrom(warrior));
	}

	// BOARD-9
	@Test
	void testGivenWarriorThatUsedOneOfThreeAttacks_whenRestoreAttacks_thenItHasThreeAgain() {
		Warrior attacker = this.warriorWithAttacks(3);
		this.warriorWith(1, 10).receiveDamageFrom(attacker);

		attacker.restoreAttacks();

		assertEquals(3, attacker.getAttacksLeft());
	}

	// BOARD-8
	@Test
	void testGivenWarriorWithThreeAttacks_whenIsPlaced_thenItHasNoneLeft() {
		Warrior warrior = this.warriorWithAttacks(3);

		warrior.startPlacementCooldown();

		assertEquals(0, warrior.getAttacksLeft());
	}

	// BOARD-9
	@Test
	void testGivenZeroAttacks_whenBuild_thenThrowIllegalArgumentException() {
		assertThrows(IllegalArgumentException.class, () -> this.warriorWithAttacks(0));
	}

	// CARD-8
	@Test
	void testGivenDecimals_whenReceiveDamage_thenTheHealthLeftIsExact() {
		Warrior attacker = this.warriorWith(0.7, 10);
		Warrior target = this.warriorWith(1, 0.8);

		target.receiveDamageFrom(attacker);

		assertEquals(0.1, target.getHealth().getValue().number());
	}

	// CARD-8, CON-21
	@Test
	void testGivenDecimals_whenReceiveDamage_thenTheDamageOfTheResultIsExact() {
		Warrior attacker = this.warriorWith(0.1, 10);
		Warrior target = this.warriorWith(1, 0.8);

		CombatResult outcome = target.receiveDamageFrom(attacker);

		assertEquals(0.1, outcome.getTargetHealthDamage().number());
	}

	@Override
	Combatant createCombatantCard() {
		return new CardBuilder().useWarrior()
				.useRandomRarityWarrior()
				.withPhysicalDamage(50)
				.withNoneArmor()
				.withHealth(100)
				.build();
	}

	@Override
	Combatant createCombatantWithDamage(Damage damage) {
		return new CardBuilder().useWarrior()
				.useRandomRarityWarrior()
				.withDamage(damage)
				.withNoneArmor()
				.withHealth(100)
				.build();
	}

	@Override
	Combatant createCombatantWithArmor(Armor armor) {
		return new CardBuilder().useWarrior()
				.useRandomRarityWarrior()
				.withPhysicalDamage(50)
				.withArmor(armor)
				.withHealth(100)
				.build();
	}

	@Override
	Combatant createCombatantWithHealth(Health health) {
		return new CardBuilder().useWarrior()
				.useRandomRarityWarrior()
				.withPhysicalDamage(50)
				.withNoneArmor()
				.withHealth(health)
				.build();
	}

	@Override
	Card createCardWithCode(long code) {
		return new CardBuilder().useWarrior()
				.useRandomRarityWarrior()
				.withCode(code)
				.build();
	}
	
	@Override
	Card createDifferentCardTypeWithCode(long code) {
		return new CardBuilder().useEquipment()
				.withCode(code)
				.build();
	}

	private Warrior warriorWithAttacks(int attacksPerTurn) {
		return Warrior.commonWarriorBuilder()
				.withCode(0L)
				.withPhysicalDamage(1)
				.withNoneArmor()
				.withHealth(10)
				.withAttacksPerTurn(attacksPerTurn)
				.build();
	}

	private Warrior warriorWith(double damage, double health) {
		return Warrior.commonWarriorBuilder()
				.withCode(0L)
				.withPhysicalDamage(damage)
				.withNoneArmor()
				.withHealth(health)
				.build();
	}
}
