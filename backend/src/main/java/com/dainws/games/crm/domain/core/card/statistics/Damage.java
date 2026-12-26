package com.dainws.games.crm.domain.core.card.statistics;

public class Damage extends Statistic {
	public static final Damage NONE = new Damage(StatisticValue.ZERO, DamageType.PHYSICAL);
	public static final Damage INFINITE = new Damage(StatisticValue.INFINITE, DamageType.TRUE);

	private DamageType type;
	
	private Damage(StatisticValue baseValue, DamageType type) {
		super(baseValue);
		this.type = type;
	}

	public boolean isType(DamageType type) {
		return this.type.equals(type);
	}
	
	public boolean isInfinite() {
		return this.value.isInfinite();
	}

	public DamageType getType() {
		return type;
	}
	
	@Override
	public String toString() {
		if (this.equals(INFINITE)) {
			return "INFINITE";
		}

		return "%s %s".formatted(this.type, this.value);
	}
	
	/** A zero keeps its type, because equipment takes the type of the card (EQUIP-1). */
	private static Damage zero(DamageType type) {
		if (type == NONE.type) {
			return NONE;
		}

		return new Damage(StatisticValue.ZERO, type);
	}

	public static Damage newInstance(double baseValue, DamageType type) {
		return newInstance(StatisticValue.from(baseValue), type);
	}

	public static Damage newInstance(StatisticValue baseValue, DamageType type) {
		if (!baseValue.isPositive()) {
			return zero(type);
		}
		
		return new Damage(baseValue, type);
	}
}
