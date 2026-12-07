package com.dainws.games.crm.usecase.ai;

/** What is sent to the model for one action (AI-7): the user message and the schema of the answer, as text. */
public record AiPrompt(String userMessage, String schema) {
}
