package com.dainws.games.crm.domain.core.card;

import java.util.Objects;

import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;

public class Equipment extends Card {
	private StatisticValue damage;
	private StatisticValue armor;
	private StatisticValue health;
	private int extraAttacksPerTurn;
	private Skill skill;

	private Equipment(Builder builder) {
		super(builder.code);
		this.damage = StatisticValue.from(builder.damage);
		this.armor = StatisticValue.from(builder.armor);
		this.health = StatisticValue.from(builder.health);
		this.extraAttacksPerTurn = builder.extraAttacksPerTurn;
		this.skill = builder.skill;
	}
	
	public void update() {		
		if (this.hasSkill()) {
			this.skill.update();
		}
	}

	@Override
	public CardType getType() {
		return CardType.EQUIPMENT;
	}

	public StatisticValue getDamageValue() {
		return damage;
	}

	public StatisticValue getArmorValue() {
		return armor;
	}

	public StatisticValue getHealthValue() {
		return health;
	}

	/** What it adds to the attacks per turn of its card (EQUIP-9). */
	public int getExtraAttacksPerTurn() {
		return extraAttacksPerTurn;
	}
	
	public boolean hasSkill() {
		return this.skill.isPresent();
	}
	
	public Skill getSkill() {
		return skill;
	}

	@Override
	public String toString() {
		String cardAsString = super.toString();
		return "%s[DMG=%s,ARM=%s,HP=%s,ATTACKS=%s]" //
				.formatted(cardAsString, this.damage, this.armor, this.health, this.extraAttacksPerTurn);
	}

	public static Equipment clone(Equipment prototype) {
		CardCode cardCode = prototype.getCode();
		return Equipment.builder() //
				.withCode(cardCode.code()) //
				.withDamage(prototype.getDamageValue().number()) //
				.withArmor(prototype.getArmorValue().number()) //
				.withHealth(prototype.getHealthValue().number()) //
				.withExtraAttacksPerTurn(prototype.getExtraAttacksPerTurn()) //
				.build();
	}

	public static Builder builder() {
		return new Builder();
	}

	public static class Builder {
		private Long code;
		private double damage;
		private double armor;
		private double health;
		private int extraAttacksPerTurn;
		private Skill skill;

		private Builder() {
			this.skill = Skill.NONE;
		}

		public Builder withCode(long code) {
			this.code = code;
			return this;
		}
		
		public Builder withSkill(Skill skill) {
			if (skill != null) {
				this.skill = skill;
			}
			return this;
		}

		public Builder withDamage(double damage) {
			this.damage = damage;
			return this;
		}

		public Builder withDamageBuff(double amount) {
			this.checkStatAmount(amount);

			this.damage = amount;
			return this;
		}

		public Builder withDamageDebuff(double amount) {
			this.checkStatAmount(amount);

			this.damage = -amount;
			return this;
		}

		public Builder withArmor(double armor) {
			this.armor = armor;
			return this;
		}

		public Builder withArmorBuff(double amount) {
			this.checkStatAmount(amount);

			this.armor = amount;
			return this;
		}

		public Builder withArmorDebuff(double amount) {
			this.checkStatAmount(amount);

			this.armor = -amount;
			return this;
		}

		public Builder withHealth(double health) {
			this.health = health;
			return this;
		}

		public Builder withHealthBuff(double amount) {
			this.checkStatAmount(amount);

			this.health = amount;
			return this;
		}

		public Builder withHealthDebuff(double amount) {
			this.checkStatAmount(amount);

			this.health = -amount;
			return this;
		}

		public Builder withExtraAttacksPerTurn(int extraAttacksPerTurn) {
			this.extraAttacksPerTurn = extraAttacksPerTurn;
			return this;
		}

		private void checkStatAmount(double amount) {
			if (amount < 0) {
				throw new IllegalArgumentException("Amount cant be less than 0");
			}
		}

		public Equipment build() {
			Objects.requireNonNull(this.code);
			return new Equipment(this);
		}
	}
}
