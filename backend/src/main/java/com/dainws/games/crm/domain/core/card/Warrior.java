package com.dainws.games.crm.domain.core.card;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.dainws.games.crm.domain.core.card.statistics.Armor;
import com.dainws.games.crm.domain.core.card.statistics.ArmorType;
import com.dainws.games.crm.domain.core.card.statistics.Damage;
import com.dainws.games.crm.domain.core.card.statistics.DamageType;
import com.dainws.games.crm.domain.core.card.statistics.Health;
import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;

public class Warrior extends Combatant {

	private WarriorRarity rarity;

	/* Use only to copy Warrior cards */
	private Warrior(long code) {
		super(code);
	}

	protected Warrior(Builder builder) {
		super(builder.id);
		this.rarity = builder.rarity;
		this.damage = builder.damage;
		this.armor = builder.armor;
		this.health = builder.health;
		this.skill = builder.skill;
		this.setBaseAttacksPerTurn(builder.attacksPerTurn);
	}

	public boolean isRarity(WarriorRarity rarity) {
		return this.rarity.equals(rarity);
	}

	@Override
	public CardType getType() {
		return CardType.WARRIOR;
	}

	public WarriorRarity getRarity() {
		return rarity;
	}

	@Override
	public Warrior copy() {
		CardCode cardCode = this.getCode();
		Warrior warrior = new Warrior(cardCode.code());
		warrior.setTexts(this.getTexts());

		warrior.rarity = this.rarity;
		warrior.damage = this.damage.copy();
		warrior.armor = this.armor.copy();
		warrior.health = this.health.copy();
		warrior.skill = this.skill.copy();
		warrior.setBaseAttacksPerTurn(this.getBaseAttacksPerTurn());;

		for (Equipment piece : this.getEquipment()) {
			warrior.equip(piece.copy());
		}

		return warrior;
	}

	public static Builder warriorBuilder(WarriorRarity rarity) {
		Objects.requireNonNull(rarity);
		return new Builder(rarity);
	}

	public static Builder commonWarriorBuilder() {
		return new Builder(WarriorRarity.COMMON);
	}

	public static Builder uncommonWarriorBuilder() {
		return new Builder(WarriorRarity.UNCOMMON);
	}

	public static Builder rareWarriorBuilder() {
		return new Builder(WarriorRarity.RARE);
	}

	public static Builder epicWarriorBuilder() {
		return new Builder(WarriorRarity.EPIC);
	}

	public static Builder legendaryWarriorBuilder() {
		return new Builder(WarriorRarity.LEGENDARY);
	}

	public static Builder mythicWarriorBuilder() {
		return new Builder(WarriorRarity.MYTHIC);
	}

	public static class Builder {
		private Long id;
		private WarriorRarity rarity;
		private Damage damage;
		private Armor armor;
		private Health health;
		private Skill skill;
		private int attacksPerTurn;
		private List<Equipment> equipment = new ArrayList<>();

		private Builder(WarriorRarity rarity) {
			this.rarity = rarity;
			this.skill = Skill.NONE;
			this.attacksPerTurn = DEFAULT_ATTACKS_PER_TURN;
		}

		public Builder withCode(long id) {
			this.id = id;
			return this;
		}
		
		public Builder withSkill(Skill skill) {
			if (skill != null) {
				this.skill = skill;
			}
			return this;
		}

		public Builder withDamage(Damage damage) {
			this.damage = damage;
			return this;
		}

		public Builder withNoneDamage() {
			this.damage = Damage.NONE;
			return this;
		}

		public Builder withInfiniteDamage() {
			this.damage = Damage.INFINITE;
			return this;
		}

		public Builder withPhysicalDamage(double baseDamage) {
			this.damage = Damage.newInstance(baseDamage, DamageType.PHYSICAL);
			return this;
		}

		public Builder withMagicDamage(double baseDamage) {
			this.damage = Damage.newInstance(baseDamage, DamageType.MAGIC);
			return this;
		}

		public Builder withTrueDamage(double baseDamage) {
			this.damage = Damage.newInstance(baseDamage, DamageType.TRUE);
			return this;
		}

		public Builder withArmor(Armor armor) {
			this.armor = armor;
			return this;
		}

		public Builder withNoneArmor() {
			this.armor = Armor.NONE;
			return this;
		}

		public Builder withPhysicalArmor(double baseArmor) {
			this.armor = Armor.newInstance(baseArmor, ArmorType.PHYSICAL);
			return this;
		}

		public Builder withMagicArmor(double baseArmor) {
			this.armor = Armor.newInstance(baseArmor, ArmorType.MAGIC);
			return this;
		}

		public Builder withHealth(Health health) {
			this.health = health;
			return this;
		}

		public Builder withInfiniteHealth() {
			this.health = Health.INFINITE;
			return this;
		}

		public Builder withHealth(double value) {
			this.health = Health.newInstance(value);
			return this;
		}

		public Builder withHealth(double value, double maxValue) {
			this.health = Health.newInstance(value, maxValue);
			return this;
		}

		public Builder withAttacksPerTurn(int attacksPerTurn) {
			this.attacksPerTurn = attacksPerTurn;
			return this;
		}

		public Builder withEquipment(Equipment equipment) {
			this.equipment.add(equipment);
			return this;
		}

		public Warrior build() {
			Objects.requireNonNull(this.id);
			Objects.requireNonNull(this.damage);
			Objects.requireNonNull(this.armor);
			Objects.requireNonNull(this.health);

			Warrior warrior = new Warrior(this);
			for (Equipment piece : this.equipment) {
				warrior.equip(piece);
			}

			return warrior;
		}
	}
}
