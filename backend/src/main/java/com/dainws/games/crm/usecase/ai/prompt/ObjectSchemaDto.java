package com.dainws.games.crm.usecase.ai.prompt;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

/** An object of the schema of the answer (AI-10): the answer itself or one branch of its action. */
public class ObjectSchemaDto {
	@JsonProperty("type")
	private String type;

	@JsonProperty("properties")
	private Map<String, FieldSchemaDto> properties;

	@JsonProperty("required")
	private List<String> required;

	@JsonProperty("additionalProperties")
	private boolean additionalProperties;

	public String getType() {
		return this.type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public Map<String, FieldSchemaDto> getProperties() {
		return this.properties;
	}

	public void setProperties(Map<String, FieldSchemaDto> properties) {
		this.properties = properties;
	}

	public List<String> getRequired() {
		return this.required;
	}

	public void setRequired(List<String> required) {
		this.required = required;
	}

	public boolean isAdditionalProperties() {
		return this.additionalProperties;
	}

	public void setAdditionalProperties(boolean additionalProperties) {
		this.additionalProperties = additionalProperties;
	}
}
