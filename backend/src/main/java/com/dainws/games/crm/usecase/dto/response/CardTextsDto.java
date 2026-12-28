package com.dainws.games.crm.usecase.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/** CON-41 */
public class CardTextsDto {
	@JsonProperty("name")
	private String name;

	@JsonProperty("description")
	private String description;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}
}
