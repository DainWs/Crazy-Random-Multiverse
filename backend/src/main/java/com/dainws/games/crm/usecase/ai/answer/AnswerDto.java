package com.dainws.games.crm.usecase.ai.answer;

import com.fasterxml.jackson.annotation.JsonProperty;

public class AnswerDto {
	@JsonProperty("reasoning")
	private String reasoning;

	@JsonProperty("action")
	private AnswerActionDto action;

	public String getReasoning() {
		return this.reasoning;
	}

	public void setReasoning(String reasoning) {
		this.reasoning = reasoning;
	}

	public AnswerActionDto getAction() {
		return this.action;
	}

	public void setAction(AnswerActionDto action) {
		this.action = action;
	}
}
