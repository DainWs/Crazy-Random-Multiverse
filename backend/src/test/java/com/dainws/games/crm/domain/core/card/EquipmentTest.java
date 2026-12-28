package com.dainws.games.crm.domain.core.card;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class EquipmentTest extends CardTest {
	@Test
	void testGivenEquipment_whenClone_thenCopyHasTheSameCodeAndValues() {
		Equipment equipment = Equipment.builder() //
				.withCode(1L) //
				.withDamage(0.5) //
				.withArmor(-2) //
				.withHealth(3) //
				.withExtraAttacksPerTurn(1) //
				.build();

		Equipment copy = Equipment.clone(equipment);

		assertEquals(equipment.toString(), copy.toString());
	}

	@Override
	Card createCardWithCode(long code) {
		return Equipment.builder()
				.withCode(code)
				.build();
	}
	
	@Override
	Card createDifferentCardTypeWithCode(long code) {
		return Spell.newInstance(code, 0l);
	}
}
