package com.dainws.games.crm.domain.core.card;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.dainws.games.crm.domain.builder.CardBuilder;

class CardTextsTest {

	// CON-41
	@ParameterizedTest
	@MethodSource("cardsOfEveryType")
	void testGivenCardWithTexts_whenCopy_thenCopyHasThem(Card card) {
		CardTexts texts = new CardTexts("Name", "Description");
		card.setTexts(texts);

		assertSame(texts, card.copy().getTexts().orElseThrow());
	}

	// CARD-7
	@ParameterizedTest
	@MethodSource("cardsOfEveryType")
	void testGivenCardOfTheServer_whenGetTexts_thenThereAreNone(Card card) {
		assertTrue(card.getTexts().isEmpty());
	}

	// CON-41
	@Test
	void testGivenTextsWithoutDescription_whenGetDescription_thenThereIsNone() {
		assertTrue(new CardTexts("Name", null).getDescription().isEmpty());
	}

	static Stream<Card> cardsOfEveryType() {
		return Stream.of( //
				CardBuilder.buildLeader(), //
				new CardBuilder().buildFullValidWarrior(), //
				CardBuilder.buildEquipment(), //
				Spell.newInstance(1L, 1L));
	}
}
