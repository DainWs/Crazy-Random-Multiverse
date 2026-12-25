package com.dainws.games.crm.usecase.ai.prompt;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dainws.games.crm.usecase.ai.AiMenu;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.dainws.games.crm.usecase.ai.action.ActionFormat;
import com.dainws.games.crm.usecase.ai.action.ActionFormats;

/** Writes the schema of the answer of AI-10: one branch for each kind the menu offers, with the values of its lists. */
public class AiSchemaWriter {
	private final SchemaPartWriter partWriter;
	private final ActionFormats actionFormats;

	public AiSchemaWriter(AiNotation notation) {
		this.partWriter = new SchemaPartWriter();
		this.actionFormats = new ActionFormats(notation, this.partWriter);
	}

	public ObjectSchemaDto write(AiMenu menu) {
		List<ObjectSchemaDto> branches = new ArrayList<>();
		for (ActionFormat format : this.actionFormats.getAll()) {
			branches.addAll(format.writeBranches(menu));
		}

		FieldSchemaDto reasoning = new FieldSchemaDto();
		reasoning.setType("string");

		FieldSchemaDto action = new FieldSchemaDto();
		action.setAnyOf(branches);

		Map<String, FieldSchemaDto> properties = new LinkedHashMap<>();
		properties.put("reasoning", reasoning);
		properties.put("action", action);
		return this.partWriter.writeObject(properties);
	}
}
