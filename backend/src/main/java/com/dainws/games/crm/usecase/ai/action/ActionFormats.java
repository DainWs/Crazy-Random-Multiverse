package com.dainws.games.crm.usecase.ai.action;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.dainws.games.crm.usecase.ai.prompt.SchemaPartWriter;

/** The kinds of action the model can answer, in the order of ActionType; surrendering is not one of them (AI-9). */
public class ActionFormats {
	private final Map<ActionType, ActionFormat> formatsByType;

	public ActionFormats(AiNotation notation, SchemaPartWriter partWriter) {
		List<ActionFormat> formats = new ArrayList<>();
		formats.add(new PutActionFormat(notation, partWriter));
		formats.add(new MoveActionFormat(notation, partWriter));
		formats.add(new AttackActionFormat(notation, partWriter));
		formats.add(new EquipActionFormat(notation, partWriter));
		formats.add(new PassTurnFormat(partWriter));

		this.formatsByType = new EnumMap<>(ActionType.class);
		for (ActionFormat format : formats) {
			this.formatsByType.put(format.getType(), format);
		}
	}

	public ActionFormat get(ActionType type) {
		ActionFormat format = this.formatsByType.get(type);
		if (format == null) {
			throw new IllegalArgumentException("The model cannot answer %s".formatted(type));
		}

		return format;
	}

	public List<ActionFormat> getAll() {
		return List.copyOf(this.formatsByType.values());
	}
}
