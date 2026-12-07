package com.dainws.games.crm.usecase.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.card.CardType;

class RequiredActionFieldsValidatorTest {

	RequiredActionFieldsValidator validator;

	@BeforeEach
	void beforeEach() {
		this.validator = new RequiredActionFieldsValidator();
	}

	// CON-16, CON-37
	@ParameterizedTest
	@EnumSource(ActionType.class)
	void testGivenActionWithItsRequiredFields_whenIsValid_thenReturnTrue(ActionType type) {
		ActionDto actionDto = this.createCompleteActionDto(type);

		assertTrue(this.validator.isValid(actionDto, null));
	}

	// CON-37
	@ParameterizedTest
	@MethodSource("requiredFieldsToRemove")
	void testGivenActionWithoutARequiredField_whenIsValid_thenReturnFalse(ActionType type,
			Consumer<ActionDto> removeField) {
		ActionDto actionDto = this.createCompleteActionDto(type);
		removeField.accept(actionDto);

		assertFalse(this.validator.isValid(actionDto, null));
	}

	@Test
	void testGivenActionWithoutType_whenIsValid_thenReturnTrue() {
		ActionDto actionDto = new ActionDto();

		assertTrue(this.validator.isValid(actionDto, null));
	}

	static Stream<Arguments> requiredFieldsToRemove() {
		Consumer<ActionDto> removeSourceCard = actionDto -> actionDto.setSourceCardCode(null);
		Consumer<ActionDto> removeSourcePosition = actionDto -> actionDto.setSourcePosition(null);
		Consumer<ActionDto> removeTargetPlayer = actionDto -> actionDto.setTargetPlayerCode(null);
		Consumer<ActionDto> removeTargetPosition = actionDto -> actionDto.setTargetPosition(null);

		return Stream.of(
				Arguments.of(ActionType.PUT_ACTION, removeSourceCard),
				Arguments.of(ActionType.PUT_ACTION, removeTargetPosition),
				Arguments.of(ActionType.MOVE_ACTION, removeSourcePosition),
				Arguments.of(ActionType.MOVE_ACTION, removeTargetPlayer),
				Arguments.of(ActionType.MOVE_ACTION, removeTargetPosition),
				Arguments.of(ActionType.ATTACK_ACTION, removeSourcePosition),
				Arguments.of(ActionType.ATTACK_ACTION, removeTargetPlayer),
				Arguments.of(ActionType.ATTACK_ACTION, removeTargetPosition),
				Arguments.of(ActionType.EQUIP_ACTION, removeSourceCard),
				Arguments.of(ActionType.EQUIP_ACTION, removeTargetPlayer),
				Arguments.of(ActionType.EQUIP_ACTION, removeTargetPosition)
		);
	}

	private ActionDto createCompleteActionDto(ActionType type) {
		CardCodeDto cardCodeDto = new CardCodeDto();
		cardCodeDto.setCode("42");
		cardCodeDto.setType(CardType.EQUIPMENT);

		ActionDto actionDto = new ActionDto();
		actionDto.setType(type);
		actionDto.setSourceCardCode(cardCodeDto);
		actionDto.setSourcePosition(new PositionDto());
		actionDto.setTargetPlayerCode("player-2");
		actionDto.setTargetPosition(new PositionDto());
		return actionDto;
	}
}
