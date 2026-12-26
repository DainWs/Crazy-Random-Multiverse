package com.dainws.games.crm.domain.core.card;

import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;

public record AttackResult(StatisticValue armorDamage, StatisticValue healthDamage, boolean targetDead) {
}
