package com.dainws.games.crm.usecase.ai.prompt;

import com.fasterxml.jackson.annotation.JsonProperty;

public class JsonSchemaDto {
	@JsonProperty("name")
	private String name;

	@JsonProperty("strict")
	private boolean strict;

	@JsonProperty("schema")
	private ObjectSchemaDto schema;

	public String getName() {
		return this.name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public boolean isStrict() {
		return this.strict;
	}

	public void setStrict(boolean strict) {
		this.strict = strict;
	}

	public ObjectSchemaDto getSchema() {
		return this.schema;
	}

	public void setSchema(ObjectSchemaDto schema) {
		this.schema = schema;
	}
}
