package com.dainws.games.crm.usecase.dto.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/** The rejection of a deck, with what is wrong in it (CON-40). */
public class InvalidDeckDto {
	@JsonProperty("key")
	private String key;

	@JsonProperty("problems")
	private List<DeckProblemDto> problems;

	@JsonProperty("problemCount")
	private int problemCount;

	public void setKey(String key) {
		this.key = key;
	}

	public void setProblems(List<DeckProblemDto> problems) {
		this.problems = problems;
	}

	public void setProblemCount(int problemCount) {
		this.problemCount = problemCount;
	}
}
