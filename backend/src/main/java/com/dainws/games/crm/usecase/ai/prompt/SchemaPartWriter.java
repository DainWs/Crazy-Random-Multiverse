package com.dainws.games.crm.usecase.ai.prompt;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dainws.games.crm.domain.core.action.ActionType;

/** Writes the pieces that the schema of the answer is made of (AI-10). */
public class SchemaPartWriter {
	public static final String KIND_FIELD = "kind";

	public ObjectSchemaDto writeBranch(ActionType kind, Map<String, FieldSchemaDto> fields) {
		FieldSchemaDto kindField = this.writeConstant(kind.name());

		Map<String, FieldSchemaDto> properties = new LinkedHashMap<>();
		properties.put(KIND_FIELD, kindField);
		properties.putAll(fields);
		return this.writeObject(properties);
	}

	/** Every property is required and no other is admitted, so the service holds the model to the menu (AI-10). */
	public ObjectSchemaDto writeObject(Map<String, FieldSchemaDto> properties) {
		List<String> required = List.copyOf(properties.keySet());

		ObjectSchemaDto object = new ObjectSchemaDto();
		object.setType("object");
		object.setProperties(properties);
		object.setRequired(required);
		object.setAdditionalProperties(false);
		return object;
	}

	public FieldSchemaDto writeConstant(String value) {
		FieldSchemaDto field = new FieldSchemaDto();
		field.setConstant(value);
		return field;
	}

	public FieldSchemaDto writeValues(List<String> values) {
		FieldSchemaDto field = new FieldSchemaDto();
		field.setValues(values);
		return field;
	}
}
