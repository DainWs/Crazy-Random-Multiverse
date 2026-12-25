package com.dainws.games.crm.usecase.ai.action;

import java.util.List;
import java.util.Set;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.usecase.ai.AiMenu;
import com.dainws.games.crm.usecase.ai.answer.AnswerActionDto;
import com.dainws.games.crm.usecase.ai.prompt.MenuDto;
import com.dainws.games.crm.usecase.ai.prompt.ObjectSchemaDto;

/** How one kind of action is offered to the model in the schema of its answer, and read back from it (AI-10). */
public interface ActionFormat {
	ActionType getType();

	/** The names of its fields, besides the kind. */
	Set<String> getFields();

	/** Its branches of the schema, with the values of the menu; none when the menu does not offer it. */
	List<ObjectSchemaDto> writeBranches(AiMenu menu);

	/** It is called with an action that has exactly the fields of the kind. */
	void read(AnswerActionDto action, ActionContextTemplate template);

	boolean isInMenu(AnswerActionDto action, MenuDto menu);
}
