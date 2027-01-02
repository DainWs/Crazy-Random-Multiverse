package com.dainws.games.crm.domain.core.card.statistics;

public class Armor implements Statistic {
	public static final Armor NONE = new Armor(StatisticValue.ZERO, ArmorType.PHYSICAL);
	
	private StatisticValue value;
	private ArmorType type;

	private Armor(StatisticValue baseValue, ArmorType type) {
		this.value = baseValue;
		this.type = type;
	}

	@Override
	public StatisticValue getValue() {
		return this.value;
	}

	public ArmorType getType() {
		return type;
	}

	public Damage getRemainingDamageAgainst(Damage damage) {
		if (!this.type.canProtectAgainst(damage.getType())) {
			return damage;
		}

		StatisticValue remainingDamage = damage.getValue().minus(this.value);
		return Damage.newInstance(remainingDamage, damage.getType());
	}

	public Armor getRemainingArmorAgainst(Damage damage) {
		if (!this.type.canProtectAgainst(damage.getType())) {
			return this;
		}

		StatisticValue remainingArmor = this.value.minus(damage.getValue());
		return newInstance(remainingArmor, this.type);
	}
	
	public boolean canProtectAgainst(Damage damage) {
		if (damage.isInfinite()) {
			return false;
		}
		
		if (!this.value.isPositive()) {
			return false;
		}

		return this.type.canProtectAgainst(damage.getType());
	}

	public Armor copy() {
		return newInstance(this.value.number(), type);
	}

	@Override
	public String toString() {
		return "%s %s".formatted(this.type, this.value);
	}
	
	/** A zero keeps its type, because equipment takes the type of the card (EQUIP-1). */
	private static Armor zero(ArmorType type) {
		if (type == NONE.type) {
			return NONE;
		}

		return new Armor(StatisticValue.ZERO, type);
	}

	public static Armor newInstance(double baseValue, ArmorType type) {
		return newInstance(StatisticValue.from(baseValue), type);
	}

	public static Armor newInstance(StatisticValue baseValue, ArmorType type) {
		if (!baseValue.isPositive()) {
			return zero(type);
		}
		
		return new Armor(baseValue, type);
	}
}
