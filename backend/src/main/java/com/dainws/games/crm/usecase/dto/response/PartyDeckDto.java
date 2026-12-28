package com.dainws.games.crm.usecase.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/** What every member of a party sees of its uploaded deck (UPLOAD-4). */
public class PartyDeckDto {
	@JsonProperty("name")
	private String name;

	@JsonProperty("cardCount")
	private int cardCount;

	public void setName(String name) {
		this.name = name;
	}

	public void setCardCount(int cardCount) {
		this.cardCount = cardCount;
	}
}
