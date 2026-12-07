package com.dainws.games.crm.usecase.ai.prompt;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public class EquipMenuDto {
	@JsonProperty("equipment")
	private List<String> equipment;

	@JsonProperty("cards")
	private List<String> cards;

	public List<String> getEquipment() {
		return this.equipment;
	}

	public void setEquipment(List<String> equipment) {
		this.equipment = equipment;
	}

	public List<String> getCards() {
		return this.cards;
	}

	public void setCards(List<String> cards) {
		this.cards = cards;
	}
}
