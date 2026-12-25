package com.dainws.games.crm.usecase.ai.action;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.usecase.ai.AiMenu;
import com.dainws.games.crm.usecase.ai.answer.AnswerActionDto;
import com.dainws.games.crm.usecase.ai.prompt.MenuDto;
import com.dainws.games.crm.usecase.ai.prompt.ObjectSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.SchemaPartWriter;

public class PassTurnFormat implements ActionFormat {
	private final SchemaPartWriter partWriter;

	public PassTurnFormat(SchemaPartWriter partWriter) {
		this.partWriter = partWriter;
	}

	@Override
	public ActionType getType() {
		return ActionType.PASS_TURN;
	}

	@Override
	public Set<String> getFields() {
		return Set.of();
	}

	/** Passing the turn is always offered (AI-9). */
	@Override
	public List<ObjectSchemaDto> writeBranches(AiMenu menu) {
		ObjectSchemaDto branch = this.partWriter.writeBranch(this.getType(), Map.of());
		return List.of(branch);
	}

	/** Passing the turn has no field besides its kind (AI-10). */
	@Override
	public void read(AnswerActionDto action, ActionContextTemplate template) {
	}

	@Override
	public boolean isInMenu(AnswerActionDto action, MenuDto menu) {
		return Boolean.TRUE.equals(menu.getPass());
	}
}
