package com.dainws.games.crm.usecase.ai.action;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.usecase.ai.AiMenu;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.dainws.games.crm.usecase.ai.answer.AnswerActionDto;
import com.dainws.games.crm.usecase.ai.prompt.FieldSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.MenuDto;
import com.dainws.games.crm.usecase.ai.prompt.ObjectSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.PlaceMenuDto;
import com.dainws.games.crm.usecase.ai.prompt.SchemaPartWriter;

public class PutActionFormat implements ActionFormat {
	private static final String CARD_FIELD = "card";
	private static final String SLOT_FIELD = "slot";

	private final AiNotation notation;
	private final SchemaPartWriter partWriter;

	public PutActionFormat(AiNotation notation, SchemaPartWriter partWriter) {
		this.notation = notation;
		this.partWriter = partWriter;
	}

	@Override
	public ActionType getType() {
		return ActionType.PUT_ACTION;
	}

	@Override
	public Set<String> getFields() {
		return Set.of(CARD_FIELD, SLOT_FIELD);
	}

	@Override
	public List<ObjectSchemaDto> writeBranches(AiMenu menu) {
		if (!menu.hasPlace()) {
			return List.of();
		}

		Map<String, FieldSchemaDto> fields = new LinkedHashMap<>();
		fields.put(CARD_FIELD, this.partWriter.writeValues(this.notation.encodeCards(menu.getPlaceCards())));
		fields.put(SLOT_FIELD, this.partWriter.writeValues(this.notation.encodeSlots(menu.getPlaceSlots())));
		return List.of(this.partWriter.writeBranch(this.getType(), fields));
	}

	@Override
	public void read(AnswerActionDto action, ActionContextTemplate template) {
		template.setSourceCardCode(this.notation.decodeCard(action.getCard()));
		template.setTargetPlayerCode(template.getSourcePlayerCode());
		template.setTargetCoordinate(this.notation.decodeSlot(action.getSlot()));
	}

	@Override
	public boolean isInMenu(AnswerActionDto action, MenuDto menu) {
		PlaceMenuDto place = menu.getPlace();
		return place != null && place.getCards().contains(action.getCard()) && place.getSlots().contains(action.getSlot());
	}
}
