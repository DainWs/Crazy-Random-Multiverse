package com.dainws.games.crm.usecase.ai.prompt;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ResponseFormatDto {
	@JsonProperty("type")
	private String type;

	@JsonProperty("json_schema")
	private JsonSchemaDto jsonSchema;

	public String getType() {
		return this.type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public JsonSchemaDto getJsonSchema() {
		return this.jsonSchema;
	}

	public void setJsonSchema(JsonSchemaDto jsonSchema) {
		this.jsonSchema = jsonSchema;
	}
}
