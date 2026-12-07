package com.dainws.games.crm.usecase.ai;

/** What is sent to the model for one action (AI-7): the user message and the schema of the answer, as text. */
public class AiPrompt {
	private final String userMessage;
	private final String schema;

	public AiPrompt(String userMessage, String schema) {
		this.userMessage = userMessage;
		this.schema = schema;
	}

	public String getUserMessage() {
		return this.userMessage;
	}

	public String getSchema() {
		return this.schema;
	}
}
