package com.dainws.games.crm.usecase.ai.prompt;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.usecase.ai.AiMenu;
import com.dainws.games.crm.usecase.ai.AiNotation;

/** Writes the schema of the answer of AI-10: one branch for each kind the menu offers, with the values of its lists. */
public class AiSchemaWriter {
	private final AiNotation notation;

	public AiSchemaWriter(AiNotation notation) {
		this.notation = notation;
	}

	public ObjectSchemaDto write(AiMenu menu) {
		List<ObjectSchemaDto> branches = new ArrayList<>();
		if (menu.hasPlace()) {
			branches.add(this.toPlaceBranch(menu));
		}

		if (menu.hasMove()) {
			branches.addAll(this.toMoveBranches(menu));
		}

		if (menu.hasAttack()) {
			branches.add(this.toAttackBranch(menu));
		}

		if (menu.hasEquip()) {
			branches.add(this.toEquipBranch(menu));
		}

		branches.add(this.toPassBranch());
		return this.toAnswerSchema(branches);
	}

	private ObjectSchemaDto toAnswerSchema(List<ObjectSchemaDto> branches) {
		FieldSchemaDto reasoning = new FieldSchemaDto();
		reasoning.setType("string");

		FieldSchemaDto action = new FieldSchemaDto();
		action.setAnyOf(branches);

		Map<String, FieldSchemaDto> properties = new LinkedHashMap<>();
		properties.put("reasoning", reasoning);
		properties.put("action", action);
		return this.toObject(properties);
	}

	private ObjectSchemaDto toPlaceBranch(AiMenu menu) {
		Map<String, FieldSchemaDto> properties = this.createProperties(ActionType.PUT_ACTION);
		properties.put("card", this.toEnum(this.notation.encodeCards(menu.getPlaceCards())));
		properties.put("slot", this.toEnum(this.notation.encodeSlots(menu.getPlaceSlots())));
		return this.toObject(properties);
	}

	private List<ObjectSchemaDto> toMoveBranches(AiMenu menu) {
		List<ObjectSchemaDto> branches = new ArrayList<>();
		for (Map.Entry<Coordinate, List<Coordinate>> move : menu.getMoves().entrySet()) {
			Map<String, FieldSchemaDto> properties = this.createProperties(ActionType.MOVE_ACTION);
			properties.put("card", this.toConst(this.notation.encodeSlot(move.getKey())));
			properties.put("slot", this.toEnum(this.notation.encodeSlots(move.getValue())));
			branches.add(this.toObject(properties));
		}

		return branches;
	}

	private ObjectSchemaDto toAttackBranch(AiMenu menu) {
		Map<String, FieldSchemaDto> properties = this.createProperties(ActionType.ATTACK_ACTION);
		properties.put("attacker", this.toEnum(this.notation.encodeSlots(menu.getAttackers())));
		properties.put("target", this.toEnum(this.notation.encodeTargets(menu.getTargets())));
		return this.toObject(properties);
	}

	private ObjectSchemaDto toEquipBranch(AiMenu menu) {
		Map<String, FieldSchemaDto> properties = this.createProperties(ActionType.EQUIP_ACTION);
		properties.put("equipment", this.toEnum(this.notation.encodeCards(menu.getEquipment())));
		properties.put("card", this.toEnum(this.notation.encodeSlots(menu.getEquipSlots())));
		return this.toObject(properties);
	}

	private ObjectSchemaDto toPassBranch() {
		Map<String, FieldSchemaDto> properties = this.createProperties(ActionType.PASS_TURN);
		return this.toObject(properties);
	}

	private Map<String, FieldSchemaDto> createProperties(ActionType kind) {
		Map<String, FieldSchemaDto> properties = new LinkedHashMap<>();
		properties.put("kind", this.toConst(kind.name()));
		return properties;
	}

	/** Every property is required and no other is admitted, so the service holds the model to the menu (AI-10). */
	private ObjectSchemaDto toObject(Map<String, FieldSchemaDto> properties) {
		ObjectSchemaDto object = new ObjectSchemaDto();
		object.setType("object");
		object.setProperties(properties);
		object.setRequired(List.copyOf(properties.keySet()));
		object.setAdditionalProperties(false);
		return object;
	}

	private FieldSchemaDto toConst(String value) {
		FieldSchemaDto field = new FieldSchemaDto();
		field.setConstant(value);
		return field;
	}

	private FieldSchemaDto toEnum(List<String> values) {
		FieldSchemaDto field = new FieldSchemaDto();
		field.setValues(values);
		return field;
	}
}
