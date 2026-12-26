package com.dainws.games.crm.domain.core.card.statistics;

public abstract class Statistic {
	protected StatisticValue value;
	
	protected Statistic(StatisticValue value) {
		this.value = value;
	}
	
	public StatisticValue getValue() {
		return this.value;
	}
}
