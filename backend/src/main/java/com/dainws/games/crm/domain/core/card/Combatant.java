package com.dainws.games.crm.domain.core.card;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.dainws.games.crm.domain.core.card.statistics.Armor;
import com.dainws.games.crm.domain.core.card.statistics.ArmorType;
import com.dainws.games.crm.domain.core.card.statistics.Damage;
import com.dainws.games.crm.domain.core.card.statistics.DamageType;
import com.dainws.games.crm.domain.core.card.statistics.Health;
import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;

public abstract class Combatant extends Card {
	protected static final int DEFAULT_ATTACKS_PER_TURN = 1;

	protected Damage damage;
	protected Armor armor;
	protected Health health;
	protected List<Equipment> equipment;
	private Damage baseDamage;
	private Armor baseArmor;
	private Health baseHealth;
	private boolean hadHealthBeforeEquipping;
	protected Skill skill;
	
	private int attacksPerTurn;
	private int attacksLeft;

	protected Combatant(long code) {
		super(code);
		this.damage = Damage.NONE;
		this.armor = Armor.NONE;
		this.health = Health.NONE;
		this.skill = Skill.NONE;
		this.equipment = new ArrayList<>();
		this.setAttacksPerTurn(DEFAULT_ATTACKS_PER_TURN);
	}
	
	/** The turn of the player of its zone ends: the card has all its attacks again (BOARD-8, BOARD-9). */
	public void restoreAttacks() {
		this.attacksLeft = this.attacksPerTurn;
	}

	public void update() {
		for (Equipment piece : this.equipment) {
			piece.update();
		}
		
		if (this.hasSkill()) {
			this.skill.update();
		}
	}
	
	public boolean canAttack() {
		return this.attacksLeft > 0;
	}
	
	public AttackResult receiveDamageFrom(Combatant combatant) {
		combatant.spendAttack();

		StatisticValue armorBefore = this.armor.getValue();
		StatisticValue healthBefore = this.health.getValue();

		Damage damage = combatant.getDamage();
		if (this.armor.canProtectAgainst(damage)) {
			this.armor = this.armor.getRemainingArmorAgainst(damage);
		} else {
			this.health = this.health.getRemainingHealthAgainst(damage);
		}
		
		StatisticValue armorDamage = armorBefore.minus(this.armor.getValue());
		StatisticValue healthDamage = healthBefore.minus(this.health.getValue());
		return new AttackResult(armorDamage, healthDamage, !this.isAlive());
	}
	
	private void spendAttack() {
		if (!this.canAttack()) {
			throw new IllegalStateException("The combatant has no attacks left");
		}

		this.attacksLeft--;
	}

	public void startPlacementCooldown() {
		this.attacksLeft = 0;
	}

	protected final void setAttacksPerTurn(int attacksPerTurn) {
		if (attacksPerTurn < 1) {
			throw new IllegalArgumentException("A combatant has at least one attack per turn");
		}

		this.attacksPerTurn = attacksPerTurn;
		this.attacksLeft = attacksPerTurn;
	}

	public int getAttacksPerTurn() {
		return this.attacksPerTurn;
	}

	public int getAttacksLeft() {
		return this.attacksLeft;
	}

	/** The effects of all the pieces add up and the limits apply to the total (EQUIP-4, EQUIP-5). */
	public void equip(Equipment piece) {
		if (this.equipment.isEmpty()) {
			this.baseDamage = this.damage;
			this.baseArmor = this.armor;
			this.baseHealth = this.health;
		}

		this.hadHealthBeforeEquipping = this.hasEverHadHealth();
		StatisticValue maxArmorValue = this.getMaxArmorValue();
		StatisticValue armorLost = maxArmorValue.minus(this.armor.getValue());
		StatisticValue maxHealthValue = this.health.getMaxValue();
		StatisticValue healthLost = maxHealthValue.minus(this.health.getValue());

		this.equipment.add(piece);
		this.updateDamage();
		this.updateArmor(armorLost);
		this.updateHealth(healthLost);
	}

	private void updateDamage() {
		if (!this.damage.isInfinite()) {
			StatisticValue equipmentDamage = this.sumOfPieces(Equipment::getDamageValue);
			StatisticValue damageValue = this.baseDamage.getValue().plus(equipmentDamage);
			DamageType damageType = this.baseDamage.getType();
			this.damage = Damage.newInstance(damageValue, damageType);
		}
	}

	private void updateArmor(StatisticValue armorLost) {
		StatisticValue maxArmorValue = this.getMaxArmorValue();
		StatisticValue armorValue = maxArmorValue.minus(armorLost);
		ArmorType armorType = this.baseArmor.getType();
		this.armor = Armor.newInstance(armorValue, armorType);
	}

	private void updateHealth(StatisticValue healthLost) {
		if (!this.health.isInfinite()) {
			StatisticValue equipmentHealth = this.sumOfPieces(Equipment::getHealthValue);
			StatisticValue unlimitedMaxValue = this.baseHealth.getMaxValue().plus(equipmentHealth);
			StatisticValue maxValue = unlimitedMaxValue.atLeastZero();
			StatisticValue value = maxValue.minus(healthLost);
			this.health = Health.newInstance(value, maxValue);
		}
	}

	private StatisticValue getMaxArmorValue() {
		if (this.equipment.isEmpty()) {
			return this.armor.getValue();
		}

		StatisticValue equipmentArmor = this.sumOfPieces(Equipment::getArmorValue);
		StatisticValue unlimitedArmor = this.baseArmor.getValue().plus(equipmentArmor);
		return unlimitedArmor.atLeastZero();
	}

	private StatisticValue sumOfPieces(Function<Equipment, StatisticValue> effect) {
		return this.equipment.stream() //
				.map(effect) //
				.reduce(StatisticValue.ZERO, StatisticValue::plus);
	}

	/** A card that has never had health is kept alive by its armor (CARD-9, COMBAT-7). */
	public boolean isAlive() {
		if (this.hasEverHadHealth()) {
			return !this.health.isZero();
		}

		return this.armor.getValue().isPositive();
	}

	private boolean hasEverHadHealth() {
		return this.hadHealthBeforeEquipping || this.health.getMaxValue().isPositive();
	}

	public boolean hasSkill() {
		return this.skill.isPresent();
	}
	
	public List<Equipment> getEquipment() {
		return List.copyOf(this.equipment);
	}

	/** The damage without the equipment. */
	public Damage getBaseDamage() {
		if (this.equipment.isEmpty()) {
			return this.damage;
		}

		return this.baseDamage;
	}

	/** The armor without the equipment. */
	public Armor getBaseArmor() {
		if (this.equipment.isEmpty()) {
			return this.armor;
		}

		return this.baseArmor;
	}

	/** The health without the equipment. */
	public Health getBaseHealth() {
		if (this.equipment.isEmpty()) {
			return this.health;
		}

		return this.baseHealth;
	}

	public Damage getDamage() {
		return this.damage;
	}

	public Health getHealth() {
		return this.health;
	}

	public Armor getArmor() {
		return this.armor;
	}
	
	public Skill getSkill() {
		return skill;
	}

	@Override
	public String toString() {
		String cardAsString = super.toString();
		List<String> pieceCodes = this.equipment.stream()
				.map(piece -> piece.getCode().toString())
				.toList();
		String equipmentName = String.join(",", pieceCodes);
		return "%s[DMG=%s,ARM=%s,HP=%s,EQUIPMENT=%s]"
				.formatted(cardAsString, this.damage, this.armor, this.health, equipmentName);
	}
}
