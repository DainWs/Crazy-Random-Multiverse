package com.dainws.games.crm.usecase.ai.prompt;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/** A property of an object of the schema: its type, its only value, its list of values or its branches. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FieldSchemaDto {
	@JsonProperty("type")
	private String type;

	@JsonProperty("const")
	private String constant;

	@JsonProperty("enum")
	private List<String> values;

	@JsonProperty("anyOf")
	private List<ObjectSchemaDto> anyOf;

	public String getType() {
		return this.type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getConstant() {
		return this.constant;
	}

	public void setConstant(String constant) {
		this.constant = constant;
	}

	public List<String> getValues() {
		return this.values;
	}

	public void setValues(List<String> values) {
		this.values = values;
	}

	public List<ObjectSchemaDto> getAnyOf() {
		return this.anyOf;
	}

	public void setAnyOf(List<ObjectSchemaDto> anyOf) {
		this.anyOf = anyOf;
	}
}
