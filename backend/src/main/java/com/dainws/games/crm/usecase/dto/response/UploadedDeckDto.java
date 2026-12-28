package com.dainws.games.crm.usecase.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Only for the user who uploads the deck, because its code is a secret (UPLOAD-5). */
public class UploadedDeckDto {
	@JsonProperty("code")
	private String code;

	@JsonProperty("name")
	private String name;

	@JsonProperty("cardCount")
	private int cardCount;

	public void setCode(String code) {
		this.code = code;
	}

	public void setName(String name) {
		this.name = name;
	}

	public void setCardCount(int cardCount) {
		this.cardCount = cardCount;
	}
}
