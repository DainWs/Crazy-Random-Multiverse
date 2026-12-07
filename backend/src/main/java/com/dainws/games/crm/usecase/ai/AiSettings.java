package com.dainws.games.crm.usecase.ai;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

/** What the server is configured with to reach the model (AI-6, AI-10, AI-11, AI-15). */
@ConfigurationProperties(prefix = "crm.ai")
public class AiSettings {
	private String instructions; // Not a property, cached value

	private Resource instructionsFile;
	private String url;
	private String model;
	private Duration responseTimeout;
	private String reasoningEffort;
	private double temperature;
	private int maxTokens;
	private Duration actionDelay;

	/** The text is read the first time it is needed, and only once. */
	public synchronized String getInstructions() {
		try {
			if (this.instructions == null) {
				this.instructions = this.instructionsFile
						.getContentAsString(StandardCharsets.UTF_8);
			}
	
			return this.instructions;
		} catch (IOException exception) {
			throw new UncheckedIOException("The instructions of the AI cannot be read from " + this.instructionsFile, exception);
		}
	}

	public void setInstructionsFile(Resource instructionsFile) {
		this.instructionsFile = instructionsFile;
	}

	public String getUrl() {
		return this.url;
	}

	public void setUrl(String url) {
		this.url = url;
	}

	public String getModel() {
		return this.model;
	}

	public void setModel(String model) {
		this.model = model;
	}

	public Duration getResponseTimeout() {
		return this.responseTimeout;
	}

	public void setResponseTimeout(Duration responseTimeout) {
		this.responseTimeout = responseTimeout;
	}

	public String getReasoningEffort() {
		return this.reasoningEffort;
	}

	public void setReasoningEffort(String reasoningEffort) {
		this.reasoningEffort = reasoningEffort;
	}

	public double getTemperature() {
		return this.temperature;
	}

	public void setTemperature(double temperature) {
		this.temperature = temperature;
	}

	public int getMaxTokens() {
		return this.maxTokens;
	}

	public void setMaxTokens(int maxTokens) {
		this.maxTokens = maxTokens;
	}

	public Duration getActionDelay() {
		return this.actionDelay;
	}

	public void setActionDelay(Duration actionDelay) {
		this.actionDelay = actionDelay;
	}
}
