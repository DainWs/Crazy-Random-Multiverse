package com.dainws.games.crm.controller.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotNull;

public class UserDto {
	
	@JsonProperty(value = "id", required = false)
	private String id;

	@NotNull
	@JsonProperty(value = "username", required = true)
	private String username;

	@JsonProperty("ai")
	private boolean ai;

	public void setId(String uid) {
		this.id = uid;
	}

	public String getId() {
		return id;
	}
	
	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public void setAi(boolean ai) {
		this.ai = ai;
	}

	public boolean isAi() {
		return ai;
	}

}
