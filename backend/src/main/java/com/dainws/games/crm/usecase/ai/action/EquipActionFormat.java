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
import com.dainws.games.crm.usecase.ai.prompt.EquipMenuDto;
import com.dainws.games.crm.usecase.ai.prompt.FieldSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.MenuDto;
import com.dainws.games.crm.usecase.ai.prompt.ObjectSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.SchemaPartWriter;

public class EquipActionFormat implements ActionFormat {
	private static final String EQUIPMENT_FIELD = "equipment";
	private static final String CARD_FIELD = "card";

	private final AiNotation notation;
	private final SchemaPartWriter partWriter;

	public EquipActionFormat(AiNotation notation, SchemaPartWriter partWriter) {
		this.notation = notation;
		this.partWriter = partWriter;
	}

	@Override
	public ActionType getType() {
		return ActionType.EQUIP_ACTION;
	}

	@Override
	public Set<String> getFields() {
		return Set.of(EQUIPMENT_FIELD, CARD_FIELD);
	}

	@Override
	public List<ObjectSchemaDto> writeBranches(AiMenu menu) {
		if (!menu.hasEquip()) {
			return List.of();
		}

		Map<String, FieldSchemaDto> fields = new LinkedHashMap<>();
		fields.put(EQUIPMENT_FIELD, this.partWriter.writeValues(this.notation.encodeCards(menu.getEquipment())));
		fields.put(CARD_FIELD, this.partWriter.writeValues(this.notation.encodeSlots(menu.getEquipSlots())));
		return List.of(this.partWriter.writeBranch(this.getType(), fields));
	}

	@Override
	public void read(AnswerActionDto action, ActionContextTemplate template) {
		template.setSourceCardCode(this.notation.decodeCard(action.getEquipment()));
		template.setTargetPlayerCode(template.getSourcePlayerCode());
		template.setTargetCoordinate(this.notation.decodeSlot(action.getCard()));
	}

	@Override
	public boolean isInMenu(AnswerActionDto action, MenuDto menu) {
		EquipMenuDto equip = menu.getEquip();
		return equip != null && equip.getEquipment().contains(action.getEquipment()) && equip.getCards().contains(action.getCard());
	}
}
