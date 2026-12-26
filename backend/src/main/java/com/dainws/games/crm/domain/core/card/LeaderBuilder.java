package com.dainws.games.crm.domain.core.card;

import java.util.Objects;

import com.dainws.games.crm.domain.core.card.statistics.Armor;
import com.dainws.games.crm.domain.core.card.statistics.Damage;
import com.dainws.games.crm.domain.core.card.statistics.Health;

/** Builds a leader with values and attacks of its own, as those of an uploaded deck (BOARD-9). */
public class LeaderBuilder {
	final long code;
	Damage damage;
	Armor armor;
	Health health;
	int attacksPerTurn;

	LeaderBuilder(long code) {
		this.code = code;
		this.attacksPerTurn = Combatant.DEFAULT_ATTACKS_PER_TURN;
	}

	public LeaderBuilder withDamage(Damage damage) {
		this.damage = damage;
		return this;
	}

	public LeaderBuilder withArmor(Armor armor) {
		this.armor = armor;
		return this;
	}

	public LeaderBuilder withHealth(Health health) {
		this.health = health;
		return this;
	}

	public LeaderBuilder withAttacksPerTurn(int attacksPerTurn) {
		this.attacksPerTurn = attacksPerTurn;
		return this;
	}

	public Leader build() {
		Objects.requireNonNull(this.damage);
		Objects.requireNonNull(this.armor);
		Objects.requireNonNull(this.health);
		return new Leader(this);
	}
}
