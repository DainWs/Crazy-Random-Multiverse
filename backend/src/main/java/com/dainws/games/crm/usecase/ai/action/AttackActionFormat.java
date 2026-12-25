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
import com.dainws.games.crm.usecase.ai.prompt.AttackMenuDto;
import com.dainws.games.crm.usecase.ai.prompt.FieldSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.MenuDto;
import com.dainws.games.crm.usecase.ai.prompt.ObjectSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.SchemaPartWriter;

public class AttackActionFormat implements ActionFormat {
	private static final String ATTACKER_FIELD = "attacker";
	private static final String TARGET_FIELD = "target";

	private final AiNotation notation;
	private final SchemaPartWriter partWriter;

	public AttackActionFormat(AiNotation notation, SchemaPartWriter partWriter) {
		this.notation = notation;
		this.partWriter = partWriter;
	}

	@Override
	public ActionType getType() {
		return ActionType.ATTACK_ACTION;
	}

	@Override
	public Set<String> getFields() {
		return Set.of(ATTACKER_FIELD, TARGET_FIELD);
	}

	@Override
	public List<ObjectSchemaDto> writeBranches(AiMenu menu) {
		if (!menu.hasAttack()) {
			return List.of();
		}

		Map<String, FieldSchemaDto> fields = new LinkedHashMap<>();
		fields.put(ATTACKER_FIELD, this.partWriter.writeValues(this.notation.encodeSlots(menu.getAttackers())));
		fields.put(TARGET_FIELD, this.partWriter.writeValues(this.notation.encodeTargets(menu.getTargets())));
		return List.of(this.partWriter.writeBranch(this.getType(), fields));
	}

	@Override
	public void read(AnswerActionDto action, ActionContextTemplate template) {
		template.setSourceCoordinate(this.notation.decodeSlot(action.getAttacker()));
		template.setTargetPlayerCode(this.notation.decodeTargetPlayer(action.getTarget()));
		template.setTargetCoordinate(this.notation.decodeTargetSlot(action.getTarget()));
	}

	@Override
	public boolean isInMenu(AnswerActionDto action, MenuDto menu) {
		AttackMenuDto attack = menu.getAttack();
		return attack != null && attack.getAttackers().contains(action.getAttacker())
				&& attack.getTargets().contains(action.getTarget());
	}
}
