package com.dainws.games.crm.domain.core.card.statistics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StatisticValueTest {

	// CARD-8
	@ParameterizedTest(name = "{0} is {1}")
	@CsvSource({ "0.8, 0.8", "1.004, 1", "1.005, 1.01", "2.675, 2.68", "-1.005, -1.01", "-1.004, -1", "1000000, 1000000" })
	void testGivenNumber_whenFrom_thenItIsRoundedToTwoDecimalsWithAHalfAwayFromZero(double number, double expected) {
		StatisticValue value = StatisticValue.from(number);

		assertEquals(expected, value.number());
	}

	// CARD-8
	@Test
	void testGivenDecimals_whenPlus_thenTheSumIsExact() {
		StatisticValue sum = StatisticValue.from(0.1).plus(StatisticValue.from(0.2));

		assertEquals(0.3, sum.number());
	}

	// CARD-8
	@Test
	void testGivenDecimals_whenMinus_thenTheDifferenceIsExact() {
		StatisticValue difference = StatisticValue.from(0.8).minus(StatisticValue.from(0.7));

		assertEquals(0.1, difference.number());
	}

	@Test
	void testGivenNegativeValue_whenAtLeastZero_thenIsZero() {
		StatisticValue value = StatisticValue.from(-0.5).atLeastZero();

		assertEquals(StatisticValue.ZERO, value);
	}

	@Test
	void testGivenPositiveValue_whenAtLeastZero_thenItDoesNotChange() {
		StatisticValue value = StatisticValue.from(0.5).atLeastZero();

		assertEquals(StatisticValue.from(0.5), value);
	}

	@Test
	void testGivenLessThanOne_whenIsPositive_thenReturnTrue() {
		StatisticValue value = StatisticValue.from(0.01);

		assertTrue(value.isPositive());
	}

	@Test
	void testGivenZero_whenIsPositive_thenReturnFalse() {
		assertFalse(StatisticValue.ZERO.isPositive());
	}

	@Test
	void testGivenInfiniteValue_whenMinusFiniteValue_thenItIsStillInfinite() {
		StatisticValue value = StatisticValue.INFINITE.minus(StatisticValue.from(10));

		assertTrue(value.isInfinite());
	}
}
