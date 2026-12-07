package com.dainws.games.crm.usecase.ai.prompt;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public class PlaceMenuDto {
	@JsonProperty("cards")
	private List<String> cards;

	@JsonProperty("slots")
	private List<String> slots;

	public List<String> getCards() {
		return this.cards;
	}

	public void setCards(List<String> cards) {
		this.cards = cards;
	}

	public List<String> getSlots() {
		return this.slots;
	}

	public void setSlots(List<String> slots) {
		this.slots = slots;
	}
}
