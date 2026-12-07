package com.dainws.games.crm.usecase.ai.answer;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;

/** The action the model chose with its reasoning, or why there is none (AI-15). */
public class AiAnswer {
	private final String reasoning;
	private final ActionContextTemplate template;
	private final AiFailure failure;

	private AiAnswer(String reasoning, ActionContextTemplate template, AiFailure failure) {
		this.reasoning = reasoning;
		this.template = template;
		this.failure = failure;
	}

	public boolean isReadable() {
		return this.failure == null;
	}

	public String getReasoning() {
		return this.reasoning;
	}

	public ActionContextTemplate getTemplate() {
		return this.template;
	}

	public AiFailure getFailure() {
		return this.failure;
	}

	public static AiAnswer of(String reasoning, ActionContextTemplate template) {
		return new AiAnswer(reasoning, template, null);
	}

	public static AiAnswer failed(AiFailure failure) {
		return new AiAnswer(null, null, failure);
	}
}
