package com.dainws.games.crm.usecase.ai.answer;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;

/** The action the model chose with its reasoning, or why there is none (AI-15). */
public class AiAnswer {
	private final String reasoning;
	private final String action;
	private final ActionContextTemplate template;
	private final AiFailure failure;

	private AiAnswer(String reasoning, String action, ActionContextTemplate template) {
		this.reasoning = reasoning;
		this.action = action;
		this.template = template;
		this.failure = null;
	}

	private AiAnswer(AiFailure failure) {
		this.reasoning = null;
		this.action = null;
		this.template = null;
		this.failure = failure;
	}

	public boolean isReadable() {
		return this.failure == null;
	}

	public String getReasoning() {
		return this.reasoning;
	}

	/** The action as the model wrote it, for the log (AI-12). */
	public String getAction() {
		return this.action;
	}

	public ActionContextTemplate getTemplate() {
		return this.template;
	}

	public AiFailure getFailure() {
		return this.failure;
	}

	public static AiAnswer of(String reasoning, String action, ActionContextTemplate template) {
		return new AiAnswer(reasoning, action, template);
	}

	public static AiAnswer failed(AiFailure failure) {
		return new AiAnswer(failure);
	}
}
