package com.dainws.games.crm.usecase.ai.prompt;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ChatRequestDto {
	@JsonProperty("model")
	private String model;

	@JsonProperty("messages")
	private List<ChatMessageDto> messages;

	@JsonProperty("response_format")
	private ResponseFormatDto responseFormat;

	@JsonProperty("temperature")
	private double temperature;

	@JsonProperty("max_tokens")
	private int maxTokens;

	@JsonProperty("reasoning_effort")
	private String reasoningEffort;

	public String getModel() {
		return this.model;
	}

	public void setModel(String model) {
		this.model = model;
	}

	public List<ChatMessageDto> getMessages() {
		return this.messages;
	}

	public void setMessages(List<ChatMessageDto> messages) {
		this.messages = messages;
	}

	public ResponseFormatDto getResponseFormat() {
		return this.responseFormat;
	}

	public void setResponseFormat(ResponseFormatDto responseFormat) {
		this.responseFormat = responseFormat;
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

	public String getReasoningEffort() {
		return this.reasoningEffort;
	}

	public void setReasoningEffort(String reasoningEffort) {
		this.reasoningEffort = reasoningEffort;
	}
}
