package com.dainws.games.crm.usecase.ai.answer;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ChatResponseDto {
	@JsonProperty("choices")
	private List<ChoiceDto> choices;

	public List<ChoiceDto> getChoices() {
		return this.choices;
	}

	public void setChoices(List<ChoiceDto> choices) {
		this.choices = choices;
	}
}
