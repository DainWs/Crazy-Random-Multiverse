package com.dainws.games.crm.domain.core.action;

import com.dainws.games.crm.domain.core.card.CombatResult;
import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;

/** What an action did to its target card: the armor and the health it took, and whether the card died (CON-21). */
public class ActionOutcome {
	// TODO cambiar a targetArmorDamage
	private StatisticValue armorDamage;
	// TODO cambiar a targetHealthDamage
	private StatisticValue healthDamage;
	private boolean targetDead;

	private ActionOutcome() {}

	public StatisticValue getArmorDamage() {
		return this.armorDamage;
	}

	public StatisticValue getHealthDamage() {
		return this.healthDamage;
	}

	public boolean isTargetDead() {
		return this.targetDead;
	}

	public static ActionOutcome from(CombatResult result) {
		ActionOutcome outcome = new ActionOutcome();
		outcome.armorDamage = result.getTargetArmorDamage();
		outcome.healthDamage = result.getTargetHealthDamage();
		outcome.targetDead = result.isTargetDead();
		return outcome; 
	}
}
