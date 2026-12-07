package com.dainws.games.crm.usecase.ai.prompt;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public class AttackMenuDto {
	@JsonProperty("attackers")
	private List<String> attackers;

	@JsonProperty("targets")
	private List<String> targets;

	public List<String> getAttackers() {
		return this.attackers;
	}

	public void setAttackers(List<String> attackers) {
		this.attackers = attackers;
	}

	public List<String> getTargets() {
		return this.targets;
	}

	public void setTargets(List<String> targets) {
		this.targets = targets;
	}
}
