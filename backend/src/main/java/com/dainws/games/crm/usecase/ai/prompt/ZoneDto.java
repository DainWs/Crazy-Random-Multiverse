package com.dainws.games.crm.usecase.ai.prompt;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ZoneDto {
	@JsonProperty("owner")
	private OwnerDto owner;

	@JsonProperty("combatants")
	private List<CardDto> combatants;

	public OwnerDto getOwner() {
		return this.owner;
	}

	public void setOwner(OwnerDto owner) {
		this.owner = owner;
	}

	public List<CardDto> getCombatants() {
		return this.combatants;
	}

	public void setCombatants(List<CardDto> combatants) {
		this.combatants = combatants;
	}
}
