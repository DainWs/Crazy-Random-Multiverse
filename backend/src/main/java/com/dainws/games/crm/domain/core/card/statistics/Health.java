package com.dainws.games.crm.domain.core.card.statistics;

public class Health implements Statistic {

	public static final Health INFINITE = new Health(StatisticValue.INFINITE);
	public static final Health NONE = new Health(StatisticValue.ZERO);

	private StatisticValue value;
	private StatisticValue maxValue;
	/** Equipment can take the whole maximum, which does not make it a health that never was (CARD-9, EQUIP-5). */
	private boolean everPositive;

	private Health(StatisticValue baseValue) {
		this(baseValue, baseValue);
	}

	private Health(StatisticValue baseValue, StatisticValue maxValue) {
		this(baseValue, maxValue, maxValue.isPositive());
	}

	private Health(StatisticValue baseValue, StatisticValue maxValue, boolean everPositive) {
		this.value = baseValue;
		this.maxValue = maxValue;
		this.everPositive = everPositive;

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

	/** Whether the card has, or had before its equipment, any health (CARD-9). */
	public boolean hasEverBeenPositive() {
		return this.everPositive;
	}

	public Health getRemainingHealthAgainst(Damage damage) {
		if (damage.isInfinite()) {
			return new Health(StatisticValue.ZERO, this.maxValue, this.everPositive);
		}

		if (this.isInfinite()) {
			return this;
		}

		StatisticValue remainingHealth = this.value.minus(damage.getValue()).atLeastZero();
		return new Health(remainingHealth, this.maxValue, this.everPositive);
	}

	/** The same health with another maximum, which keeps what was already lost (EQUIP-6). */
	public Health withMaxValue(StatisticValue unlimitedMaxValue) {
		if (this.isInfinite()) {
			return this;
		}

		StatisticValue lost = this.maxValue.minus(this.value);
		StatisticValue newMaxValue = unlimitedMaxValue.atLeastZero();
		StatisticValue newValue = newMaxValue.minus(lost).atLeastZero();
		boolean isEverPositive = this.everPositive || newMaxValue.isPositive();
		return new Health(newValue, newMaxValue, isEverPositive);
	}

	@Override
	public StatisticValue getValue() {
		return this.value;
	}

	public StatisticValue getMaxValue() {
		return maxValue;
	}

	public Health copy() {
		StatisticValue clonedValue = StatisticValue.from(this.value.number());
		StatisticValue clonedMaxValue = StatisticValue.from(this.maxValue.number());
		return new Health(clonedValue, clonedMaxValue, this.everPositive);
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
