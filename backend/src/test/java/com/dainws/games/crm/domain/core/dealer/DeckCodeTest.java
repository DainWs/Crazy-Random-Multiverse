package com.dainws.games.crm.domain.core.dealer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

// UPLOAD-5
class DeckCodeTest {

	@Test
	void testGivenTwoDecks_whenRandom_thenTheirCodesAreDifferent() {
		assertNotEquals(DeckCode.random(), DeckCode.random());
	}

	@Test
	void testGivenTextOfACode_whenFrom_thenItIsTheSameCode() {
		DeckCode code = DeckCode.random();

		assertEquals(code, DeckCode.from(code.text()));
	}

	@Test
	void testGivenCode_whenToString_thenTheSecretIsNotInIt() {
		DeckCode code = DeckCode.random();

		assertFalse(code.toString().contains(code.text()));
	}
}
