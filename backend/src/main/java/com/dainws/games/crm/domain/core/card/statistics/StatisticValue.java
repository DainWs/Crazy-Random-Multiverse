package com.dainws.games.crm.domain.core.card.statistics;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** An amount of damage, armor or health, with at most two decimals and without errors of a binary fraction (CARD-8). */
public class StatisticValue {
	public static final StatisticValue ZERO = new StatisticValue(0);
	public static final StatisticValue INFINITE = new StatisticValue(Double.POSITIVE_INFINITY);

	private final double number;

	private StatisticValue(double number) {
		this.number = number;
	}

	public StatisticValue plus(StatisticValue other) {
		return from(this.number + other.number);
	}

	public StatisticValue minus(StatisticValue other) {
		return from(this.number - other.number);
	}

	/** The same value, or zero when it is negative. */
	public StatisticValue atLeastZero() {
		if (this.isPositive()) {
			return this;
		}

		return ZERO;
	}

	public boolean isPositive() {
		return this.number > 0;
	}

	public boolean isGreaterThan(StatisticValue other) {
		return this.number > other.number;
	}

	public boolean isInfinite() {
		return this.equals(INFINITE);
	}

	public double number() {
		return this.number;
	}

	@Override
	public boolean equals(Object object) {
		if (object instanceof StatisticValue other) {
			return Double.compare(this.number, other.number) == 0;
		}

		return false;
	}

	@Override
	public int hashCode() {
		return Double.hashCode(this.number);
	}

	@Override
	public String toString() {
		return String.valueOf(this.number);
	}

	public static StatisticValue from(double number) {
		if (!Double.isFinite(number)) {
			return new StatisticValue(number);
		}

		int maxDecimals = 2;
		BigDecimal rounded = BigDecimal.valueOf(number) //
				.setScale(maxDecimals, RoundingMode.HALF_UP);

		if (rounded.doubleValue() == 0) {
			return ZERO;
		}

		return new StatisticValue(rounded.doubleValue());
	}
}
