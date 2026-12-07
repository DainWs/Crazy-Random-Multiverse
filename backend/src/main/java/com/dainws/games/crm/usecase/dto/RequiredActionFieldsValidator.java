package com.dainws.games.crm.usecase.dto;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.dainws.games.crm.domain.core.action.ActionType;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** The table of the required fields of each type of action (CON-16). A missing type is the business of its own @NotNull. */
public class RequiredActionFieldsValidator implements ConstraintValidator<RequiredActionFields, ActionDto> {
	private Map<ActionType, List<Function<ActionDto, Object>>> requiredFields;

	public RequiredActionFieldsValidator() {
		Function<ActionDto, Object> sourceCard = ActionDto::getSourceCardCode;
		Function<ActionDto, Object> sourcePosition = ActionDto::getSourcePosition;
		Function<ActionDto, Object> targetPlayer = ActionDto::getTargetPlayerCode;
		Function<ActionDto, Object> targetPosition = ActionDto::getTargetPosition;

		this.requiredFields = new EnumMap<>(ActionType.class);
		this.requiredFields.put(ActionType.PUT_ACTION, List.of(sourceCard, targetPosition));
		this.requiredFields.put(ActionType.MOVE_ACTION, List.of(sourcePosition, targetPlayer, targetPosition));
		this.requiredFields.put(ActionType.ATTACK_ACTION, List.of(sourcePosition, targetPlayer, targetPosition));
		this.requiredFields.put(ActionType.EQUIP_ACTION, List.of(sourceCard, targetPlayer, targetPosition));
		this.requiredFields.put(ActionType.SURRENDER_ACTION, List.of());
		this.requiredFields.put(ActionType.PASS_TURN, List.of());
	}

	@Override
	public boolean isValid(ActionDto actionDto, ConstraintValidatorContext context) {
		boolean hasRequiredFields = true;
		if (actionDto.getType() != null) {
			List<Function<ActionDto, Object>> fields = this.requiredFields.get(actionDto.getType());
			hasRequiredFields = fields.stream().allMatch(field -> field.apply(actionDto) != null);
		}

		return hasRequiredFields;
	}
}
