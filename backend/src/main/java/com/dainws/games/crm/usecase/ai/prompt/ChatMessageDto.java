package com.dainws.games.crm.usecase.ai.prompt;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ChatMessageDto {
	@JsonProperty("role")
	private String role;

	@JsonProperty("content")
	private String content;

	public String getRole() {
		return this.role;
	}

	public void setRole(String role) {
		this.role = role;
	}

	public String getContent() {
		return this.content;
	}

	public void setContent(String content) {
		this.content = content;
	}
}
