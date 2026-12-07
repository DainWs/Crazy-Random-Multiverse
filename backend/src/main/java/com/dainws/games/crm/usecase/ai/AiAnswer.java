package com.dainws.games.crm.usecase.ai;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;

/** The action the model chose with its reasoning, or why there is none (AI-15). */
public record AiAnswer(String reasoning, ActionContextTemplate template, AiFailure failure) {

	public boolean isReadable() {
		return this.failure == null;
	}

	public static AiAnswer of(String reasoning, ActionContextTemplate template) {
		return new AiAnswer(reasoning, template, null);
	}

	public static AiAnswer failed(AiFailure failure) {
		return new AiAnswer(null, null, failure);
	}
}
