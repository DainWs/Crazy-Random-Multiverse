package com.dainws.games.crm.domain.core.card.statistics;

public class Health implements Statistic {

	public static final Health INFINITE = new Health(StatisticValue.INFINITE);
	public static final Health NONE = new Health(StatisticValue.ZERO);

	private StatisticValue value;
	private StatisticValue maxValue;

	private Health(StatisticValue baseValue) {
		this.value = baseValue;
		this.maxValue = baseValue;
	}

	private Health(StatisticValue baseValue, StatisticValue maxValue) {
		this.value = baseValue;
		this.maxValue = maxValue;

		if (this.value.isGreaterThan(this.maxValue)) {
			this.value = this.maxValue;
		}
	}

	public boolean isInfinite() {
		return this.value.isInfinite();
	}

	public boolean isZero() {
		return !this.value.isPositive();
	}

	public Health getRemainingHealthAgainst(Damage damage) {
		if (damage.isInfinite()) {
			return new Health(StatisticValue.ZERO, this.maxValue);
		}

		if (this.isInfinite()) {
			return this;
		}

		StatisticValue remainingHealth = this.value.minus(damage.getValue()).atLeastZero();
		return new Health(remainingHealth, this.maxValue);
	}

	@Override
	public StatisticValue getValue() {
		return this.value;
	}

	public StatisticValue getMaxValue() {
		return maxValue;
	}

	@Override
	public String toString() {
		if (this.equals(INFINITE)) {
			return "INFINITE";
		}

		return "%s/%s".formatted(this.value, this.maxValue);
	}

	public static Health newInstance(double baseValue) {
		return newInstance(baseValue, baseValue);
	}

	public static Health newInstance(double baseValue, double maxValue) {
		return newInstance(StatisticValue.from(baseValue), StatisticValue.from(maxValue));
	}

	public static Health newInstance(StatisticValue baseValue, StatisticValue maxValue) {
		StatisticValue validBaseValue = baseValue.atLeastZero();
		if (validBaseValue.isGreaterThan(maxValue)) {
			return new Health(validBaseValue);
		}

		return new Health(validBaseValue, maxValue);
	}
}
