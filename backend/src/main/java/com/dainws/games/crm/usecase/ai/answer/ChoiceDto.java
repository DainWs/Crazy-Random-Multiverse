package com.dainws.games.crm.usecase.ai.answer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ChoiceDto {
	@JsonProperty("finish_reason")
	private String finishReason;

	@JsonProperty("message")
	private ChoiceMessageDto message;

	public String getFinishReason() {
		return this.finishReason;
	}

	public void setFinishReason(String finishReason) {
		this.finishReason = finishReason;
	}

	public ChoiceMessageDto getMessage() {
		return this.message;
	}

	public void setMessage(ChoiceMessageDto message) {
		this.message = message;
	}
}
