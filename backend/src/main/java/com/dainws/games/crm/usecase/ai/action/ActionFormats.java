package com.dainws.games.crm.usecase.ai.action;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
		formats.forEach(format -> this.formatsByType.put(format.getType(), format));
	}

	public Optional<ActionFormat> find(ActionType type) {
		return Optional.ofNullable(this.formatsByType.get(type));
	}

	public Collection<ActionFormat> getAll() {
		return List.copyOf(this.formatsByType.values());
	}
}
