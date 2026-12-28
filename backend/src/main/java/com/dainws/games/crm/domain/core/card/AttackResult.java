package com.dainws.games.crm.domain.core.card;

import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;

/** The armor and the health that an attack took from its target (CON-21). */
public class AttackResult {
	private final StatisticValue armorDamage;
	private final StatisticValue healthDamage;

	public AttackResult(StatisticValue armorDamage, StatisticValue healthDamage) {
		this.armorDamage = armorDamage;
		this.healthDamage = healthDamage;
	}

	public StatisticValue getArmorDamage() {
		return this.armorDamage;
	}

	public StatisticValue getHealthDamage() {
		return this.healthDamage;
	}
}
