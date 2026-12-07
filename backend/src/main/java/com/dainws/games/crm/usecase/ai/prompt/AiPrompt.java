package com.dainws.games.crm.usecase.ai.prompt;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;

/**
 * What is sent to the model for one action (AI-7): the user message and the schema of the answer, and a template with the game
 * and the player the answer is for, to read it. It holds no reference to the game, so it is read without its lock.
 */
public class AiPrompt {
	private final UserMessageDto userMessage;
	private final ObjectSchemaDto schema;
	private final ActionContextTemplate playerTemplate;

	public AiPrompt(UserMessageDto userMessage, ObjectSchemaDto schema, ActionContextTemplate playerTemplate) {
		this.userMessage = userMessage;
		this.schema = schema;
		this.playerTemplate = playerTemplate;
	}

	public UserMessageDto getUserMessage() {
		return this.userMessage;
	}

	public ObjectSchemaDto getSchema() {
		return this.schema;
	}

	public ActionContextTemplate getPlayerTemplate() {
		return this.playerTemplate;
	}
}
