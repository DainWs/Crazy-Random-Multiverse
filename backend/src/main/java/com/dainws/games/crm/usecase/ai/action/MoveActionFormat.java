package com.dainws.games.crm.usecase.ai.action;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.usecase.ai.AiMenu;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.dainws.games.crm.usecase.ai.answer.AnswerActionDto;
import com.dainws.games.crm.usecase.ai.prompt.FieldSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.MenuDto;
import com.dainws.games.crm.usecase.ai.prompt.ObjectSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.SchemaPartWriter;

public class MoveActionFormat implements ActionFormat {
	private static final String CARD_FIELD = "card";
	private static final String SLOT_FIELD = "slot";

	private final AiNotation notation;
	private final SchemaPartWriter partWriter;

	public MoveActionFormat(AiNotation notation, SchemaPartWriter partWriter) {
		this.notation = notation;
		this.partWriter = partWriter;
	}

	@Override
	public ActionType getType() {
		return ActionType.MOVE_ACTION;
	}

	@Override
	public Set<String> getFields() {
		return Set.of(CARD_FIELD, SLOT_FIELD);
	}

	@Override
	public List<ObjectSchemaDto> writeBranches(AiMenu menu) {
		List<ObjectSchemaDto> branches = new ArrayList<>();
		for (Map.Entry<Coordinate, List<Coordinate>> move : menu.getMoves().entrySet()) {
			String warriorSlot = this.notation.encodeSlot(move.getKey());
			List<String> destinations = this.notation.encodeSlots(move.getValue());

			Map<String, FieldSchemaDto> fields = new LinkedHashMap<>();
			fields.put(CARD_FIELD, this.partWriter.writeConstant(warriorSlot));
			fields.put(SLOT_FIELD, this.partWriter.writeValues(destinations));

			ObjectSchemaDto branch = this.partWriter.writeBranch(this.getType(), fields);
			branches.add(branch);
		}

		return branches;
	}

	@Override
	public void read(AnswerActionDto action, ActionContextTemplate template) {
		Coordinate warriorSlot = this.notation.decodeSlot(action.getCard());
		Coordinate destination = this.notation.decodeSlot(action.getSlot());

		template.setSourceCoordinate(warriorSlot);
		template.setTargetPlayerCode(template.getSourcePlayerCode());
		template.setTargetCoordinate(destination);
	}

	@Override
	public boolean isInMenu(AnswerActionDto action, MenuDto menu) {
		Map<String, List<String>> moves = menu.getMove();
		return moves != null && moves.containsKey(action.getCard()) && moves.get(action.getCard()).contains(action.getSlot());
	}
}
