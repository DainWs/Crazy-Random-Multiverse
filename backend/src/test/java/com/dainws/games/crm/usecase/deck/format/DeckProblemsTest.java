package com.dainws.games.crm.usecase.deck.format;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// CON-40
class DeckProblemsTest {

	private static final int AMOUNT = 25;

	DeckProblems problems;

	@BeforeEach
	void beforeEach() {
		this.problems = new DeckProblems();

		for (int i = 0; i < AMOUNT; i++) {
			this.problems.addOfCard(new DeckProblem(DeckProblemReason.WRONG_VALUE));
		}
	}

	@Test
	void testGivenMoreProblemsThanTheOnesListed_whenGetFirst_thenReturnTwenty() {
		assertEquals(20, this.problems.getFirst().size());
	}

	@Test
	void testGivenMoreProblemsThanTheOnesListed_whenGetCount_thenReturnAllOfThem() {
		assertEquals(AMOUNT, this.problems.getCount());
	}

	@Test
	void testGivenProblemOfTheFileAfterTheOnesOfTheCards_whenGetFirst_thenItIsTheFirstOne() {
		this.problems.addOfFile(DeckProblemReason.UNEXPECTED_FILE);

		assertEquals(DeckProblemReason.UNEXPECTED_FILE, this.problems.getFirst().get(0).getReason());
	}
}
