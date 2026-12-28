package com.dainws.games.crm.domain.core.card;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.builder.CardBuilder;

public class SpellTest extends CardTest {

	@Test
	void testGivenSpell_whenCopy_thenCopyHasTheSameEffect() {
		Spell spell = Spell.newInstance(1L, 2L);

		Spell copy = spell.copy();

		assertEquals(spell.getEffectId(), copy.getEffectId());
	}

	@Override
	Card createCardWithCode(long code) {
		return Spell.newInstance(code, 0l);
	}
	
	@Override
	Card createDifferentCardTypeWithCode(long code) {
		return new CardBuilder().useEquipment()
				.withCode(code)
				.build();
	}
}
