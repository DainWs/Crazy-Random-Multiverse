package com.dainws.games.crm.domain.core.card;

import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;

/** What an action did to its target card: the armor and the health it took, and whether the card died (CON-21). */
public class ActionOutcome {
	private final StatisticValue armorDamage;
	private final StatisticValue healthDamage;
	private final boolean targetDead;

	public ActionOutcome(StatisticValue armorDamage, StatisticValue healthDamage, boolean targetDead) {
		this.armorDamage = armorDamage;
		this.healthDamage = healthDamage;
		this.targetDead = targetDead;
	}

	public StatisticValue getArmorDamage() {
		return this.armorDamage;
	}

	public StatisticValue getHealthDamage() {
		return this.healthDamage;
	}

	public boolean isTargetDead() {
		return this.targetDead;
	}
}
