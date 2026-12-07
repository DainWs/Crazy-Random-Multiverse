package com.dainws.games.crm.controller.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.exception.InvalidCodeException;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.usecase.dto.ActionDto;
import com.dainws.games.crm.usecase.dto.CardCodeDto;
import com.dainws.games.crm.usecase.dto.PositionDto;

class ActionMapperTest {

	private static final String PLAYER_CODE = "player-1";
	private static final String TARGET_PLAYER_CODE = "player-2";
	private static final long CARD_CODE = 42;

	@Test
	void testGivenPassTurnDto_whenMap_thenSourcePlayerIsTheDtoPlayer() {
		ActionDto actionDto = this.createActionDto(ActionType.PASS_TURN);

		ActionContextTemplate template = ActionMapper.mapPassTurnActionDto(actionDto);

		assertThat(template.getSourcePlayerCode())
				.isEqualTo(PlayerCode.from(PLAYER_CODE));
	}

	@Test
	void testGivenAttackDto_whenMap_thenTargetPlayerIsTheDtoPlayer() {
		ActionDto actionDto = this.createActionDto(ActionType.ATTACK_ACTION);
		actionDto.setTargetPlayerCode(TARGET_PLAYER_CODE);
		actionDto.setSourcePosition(new PositionDto());
		actionDto.setTargetPosition(new PositionDto());

		ActionContextTemplate template = ActionMapper.mapAttackActionDto(actionDto);

		assertThat(template.getTargetPlayerCode())
				.isEqualTo(PlayerCode.from(TARGET_PLAYER_CODE));
	}

	@Test
	void testGivenMoveDto_whenMap_thenTargetPlayerIsTheDtoTargetPlayer() {
		ActionDto actionDto = this.createActionDto(ActionType.MOVE_ACTION);
		actionDto.setTargetPlayerCode(TARGET_PLAYER_CODE);
		actionDto.setSourcePosition(new PositionDto());
		actionDto.setTargetPosition(new PositionDto());

		ActionContextTemplate template = ActionMapper.mapMoveActionDto(actionDto);

		assertThat(template.getTargetPlayerCode())
				.isEqualTo(PlayerCode.from(TARGET_PLAYER_CODE));
	}

	@Test
	void testGivenEquipDto_whenMap_thenTargetPlayerIsTheDtoTargetPlayer() {
		ActionDto actionDto = this.createActionDto(ActionType.EQUIP_ACTION);
		actionDto.setTargetPlayerCode(TARGET_PLAYER_CODE);
		actionDto.setSourceCardCode(this.createCardCodeDto());
		actionDto.setTargetPosition(new PositionDto());

		ActionContextTemplate template = ActionMapper.mapEquipActionDto(actionDto);

		assertThat(template.getTargetPlayerCode())
				.isEqualTo(PlayerCode.from(TARGET_PLAYER_CODE));
	}

	@Test
	void testGivenEquipDtoWithCardCodeText_whenMap_thenSourceCardCodeHasTheNumber() {
		ActionDto actionDto = this.createActionDto(ActionType.EQUIP_ACTION);
		actionDto.setSourceCardCode(this.createCardCodeDto());
		actionDto.setTargetPosition(new PositionDto());

		ActionContextTemplate template = ActionMapper.mapEquipActionDto(actionDto);

		assertThat(template.getSourceCardCode())
				.isEqualTo(new CardCode(CARD_CODE, CardType.EQUIPMENT));
	}

	@Test
	void testGivenSurrenderDto_whenMap_thenSourcePlayerIsTheDtoPlayer() {
		ActionDto actionDto = this.createActionDto(ActionType.SURRENDER_ACTION);

		ActionContextTemplate template = ActionMapper.mapSurrenderActionDto(actionDto);

		assertThat(template.getSourcePlayerCode())
				.isEqualTo(PlayerCode.from(PLAYER_CODE));
	}

	@Test
	void testGivenPutDto_whenMap_thenTargetPlayerIsTheSourcePlayer() {
		ActionDto actionDto = this.createActionDto(ActionType.PUT_ACTION);
		actionDto.setSourceCardCode(this.createCardCodeDto());
		actionDto.setTargetPosition(new PositionDto());

		ActionContextTemplate template = ActionMapper.mapPutActionDto(actionDto);

		assertThat(template.getTargetPlayerCode())
				.isEqualTo(PlayerCode.from(PLAYER_CODE));
	}

	@Test
	void testGivenPutDtoWithoutSourceCard_whenMap_thenSourceCardCodeIsNull() {
		ActionDto actionDto = this.createActionDto(ActionType.PUT_ACTION);

		ActionContextTemplate template = ActionMapper.mapPutActionDto(actionDto);

		assertThat(template.getSourceCardCode()).isNull();
	}

	@Test
	void testGivenPutDtoWithoutTargetPosition_whenMap_thenTargetCoordinateIsNull() {
		ActionDto actionDto = this.createActionDto(ActionType.PUT_ACTION);

		ActionContextTemplate template = ActionMapper.mapPutActionDto(actionDto);

		assertThat(template.getTargetCoordinate()).isNull();
	}

	@Test
	void testGivenDtoWithoutSourcePlayer_whenMapPassTurn_thenSourcePlayerCodeIsNull() {
		ActionDto actionDto = this.createActionDto(ActionType.PASS_TURN);
		actionDto.setSourcePlayerCode(null);

		ActionContextTemplate template = ActionMapper.mapPassTurnActionDto(actionDto);

		assertThat(template.getSourcePlayerCode()).isNull();
	}

	@Test
	void testGivenDtoWithoutGame_whenMapPassTurn_thenGameCodeIsNull() {
		ActionDto actionDto = this.createActionDto(ActionType.PASS_TURN);
		actionDto.setGameCode(null);

		ActionContextTemplate template = ActionMapper.mapPassTurnActionDto(actionDto);

		assertThat(template.getGameCode()).isNull();
	}

	@Test
	void testGivenEquipDtoWithCardCodeThatIsNotANumber_whenMap_thenThrowsInvalidCode() {
		ActionDto actionDto = this.createActionDto(ActionType.EQUIP_ACTION);
		CardCodeDto cardCodeDto = this.createCardCodeDto();
		cardCodeDto.setCode("not-a-number");
		actionDto.setSourceCardCode(cardCodeDto);
		actionDto.setTargetPosition(new PositionDto());

		assertThatThrownBy(() -> ActionMapper.mapEquipActionDto(actionDto))
				.isInstanceOf(InvalidCodeException.class);
	}

	@ParameterizedTest
	@MethodSource("mappersWithTheirType")
	void testGivenDto_whenMap_thenTemplateHasTheTypeOfTheAction(Function<ActionDto, ActionContextTemplate> mapper,
			ActionType expected) {
		ActionDto actionDto = this.createActionDto(expected);

		ActionContextTemplate template = mapper.apply(actionDto);

		assertThat(template.getType()).isEqualTo(expected);
	}

	static Stream<Arguments> mappersWithTheirType() {
		Function<ActionDto, ActionContextTemplate> put = ActionMapper::mapPutActionDto;
		Function<ActionDto, ActionContextTemplate> move = ActionMapper::mapMoveActionDto;
		Function<ActionDto, ActionContextTemplate> attack = ActionMapper::mapAttackActionDto;
		Function<ActionDto, ActionContextTemplate> equip = ActionMapper::mapEquipActionDto;
		Function<ActionDto, ActionContextTemplate> surrender = ActionMapper::mapSurrenderActionDto;
		Function<ActionDto, ActionContextTemplate> passTurn = ActionMapper::mapPassTurnActionDto;

		return Stream.of(
				Arguments.of(put, ActionType.PUT_ACTION),
				Arguments.of(move, ActionType.MOVE_ACTION),
				Arguments.of(attack, ActionType.ATTACK_ACTION),
				Arguments.of(equip, ActionType.EQUIP_ACTION),
				Arguments.of(surrender, ActionType.SURRENDER_ACTION),
				Arguments.of(passTurn, ActionType.PASS_TURN)
		);
	}

	private CardCodeDto createCardCodeDto() {
		CardCodeDto cardCodeDto = new CardCodeDto();
		cardCodeDto.setCode(String.valueOf(CARD_CODE));
		cardCodeDto.setType(CardType.EQUIPMENT);
		return cardCodeDto;
	}

	private ActionDto createActionDto(ActionType type) {
		ActionDto actionDto = new ActionDto();
		actionDto.setGameCode(new GameCode().text());
		actionDto.setType(type);
		actionDto.setSourcePlayerCode(PLAYER_CODE);
		return actionDto;
	}
}
