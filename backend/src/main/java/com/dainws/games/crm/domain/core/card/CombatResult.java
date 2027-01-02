package com.dainws.games.crm.domain.core.card;

import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;

public class CombatResult {
	private final StatisticValue targetArmorDamage;
	private final StatisticValue targetHealthDamage;
	private final boolean targetDead;

	public CombatResult(StatisticValue targetArmorDamage, StatisticValue targetHealthDamage, boolean targetDead) {
		this.targetArmorDamage = targetArmorDamage;
		this.targetHealthDamage = targetHealthDamage;
		this.targetDead = targetDead;
	}

	public StatisticValue getTargetArmorDamage() {
		return this.targetArmorDamage;
	}

	public StatisticValue getTargetHealthDamage() {
		return this.targetHealthDamage;
	}

	public boolean isTargetDead() {
		return this.targetDead;
	}
}
