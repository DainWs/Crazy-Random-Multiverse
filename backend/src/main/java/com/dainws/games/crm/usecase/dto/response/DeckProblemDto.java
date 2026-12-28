package com.dainws.games.crm.usecase.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public class DeckProblemDto {
	@JsonProperty("cardCode")
	private String cardCode;

	@JsonProperty("cardName")
	private String cardName;

	@JsonProperty("reason")
	private String reason;

	public void setCardCode(String cardCode) {
		this.cardCode = cardCode;
	}

	public void setCardName(String cardName) {
		this.cardName = cardName;
	}

	public void setReason(String reason) {
		this.reason = reason;
	}
}
