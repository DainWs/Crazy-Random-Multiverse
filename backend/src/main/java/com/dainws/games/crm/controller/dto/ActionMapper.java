package com.dainws.games.crm.controller.dto;

import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.usecase.dto.ActionDto;
import com.dainws.games.crm.usecase.dto.CardCodeDto;
import com.dainws.games.crm.usecase.dto.PositionDto;

public final class ActionMapper {

	private ActionMapper() {}

	public static ActionContextTemplate mapPutActionDto(ActionDto actionDto) {
		PlayerCode playerCode = toPlayerCode(actionDto.getSourcePlayerCode());

		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setType(ActionType.PUT_ACTION);
		contextTemplate.setGameCode(toGameCode(actionDto.getGameCode()));
		contextTemplate.setSourcePlayerCode(playerCode);
		contextTemplate.setSourceCardCode(toCardCode(actionDto.getSourceCardCode()));
		contextTemplate.setTargetPlayerCode(playerCode);
		contextTemplate.setTargetCoordinate(toPosition(actionDto.getTargetPosition()));
		return contextTemplate;
	}

	public static ActionContextTemplate mapMoveActionDto(ActionDto actionDto) {
		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setType(ActionType.MOVE_ACTION);
		contextTemplate.setGameCode(toGameCode(actionDto.getGameCode()));
		contextTemplate.setSourcePlayerCode(toPlayerCode(actionDto.getSourcePlayerCode()));
		contextTemplate.setSourceCoordinate(toPosition(actionDto.getSourcePosition()));
		contextTemplate.setTargetPlayerCode(toPlayerCode(actionDto.getTargetPlayerCode()));
		contextTemplate.setTargetCoordinate(toPosition(actionDto.getTargetPosition()));
		return contextTemplate;
	}

	public static ActionContextTemplate mapAttackActionDto(ActionDto actionDto) {
		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setType(ActionType.ATTACK_ACTION);
		contextTemplate.setGameCode(toGameCode(actionDto.getGameCode()));
		contextTemplate.setSourcePlayerCode(toPlayerCode(actionDto.getSourcePlayerCode()));
		contextTemplate.setSourceCoordinate(toPosition(actionDto.getSourcePosition()));
		contextTemplate.setTargetPlayerCode(toPlayerCode(actionDto.getTargetPlayerCode()));
		contextTemplate.setTargetCoordinate(toPosition(actionDto.getTargetPosition()));
		return contextTemplate;
	}

	public static ActionContextTemplate mapPassTurnActionDto(ActionDto actionDto) {
		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setType(ActionType.PASS_TURN);
		contextTemplate.setGameCode(toGameCode(actionDto.getGameCode()));
		contextTemplate.setSourcePlayerCode(toPlayerCode(actionDto.getSourcePlayerCode()));
		return contextTemplate;
	}

	public static ActionContextTemplate mapEquipActionDto(ActionDto actionDto) {
		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setType(ActionType.EQUIP_ACTION);
		contextTemplate.setGameCode(toGameCode(actionDto.getGameCode()));
		contextTemplate.setSourcePlayerCode(toPlayerCode(actionDto.getSourcePlayerCode()));
		contextTemplate.setSourceCardCode(toCardCode(actionDto.getSourceCardCode()));
		contextTemplate.setTargetPlayerCode(toPlayerCode(actionDto.getTargetPlayerCode()));
		contextTemplate.setTargetCoordinate(toPosition(actionDto.getTargetPosition()));
		return contextTemplate;
	}

	public static ActionContextTemplate mapSurrenderActionDto(ActionDto actionDto) {
		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setType(ActionType.SURRENDER_ACTION);
		contextTemplate.setGameCode(toGameCode(actionDto.getGameCode()));
		contextTemplate.setSourcePlayerCode(toPlayerCode(actionDto.getSourcePlayerCode()));
		return contextTemplate;
	}

	private static GameCode toGameCode(String gameCodeDto) {
		if (gameCodeDto == null) {
			return null;
		}

		return GameCode.from(gameCodeDto);
	}

	private static PlayerCode toPlayerCode(String playerCodeDto) {
		if (playerCodeDto == null) {
			return null;
		}

		return PlayerCode.from(playerCodeDto);
	}

	private static CardCode toCardCode(CardCodeDto dto) {
		if (dto == null) {
			return null;
		}

		return CardCode.from(dto.getCode(), dto.getType());
	}

	private static Coordinate toPosition(PositionDto dto) {
		if (dto == null) {
			return null;
		}

		return new Coordinate(dto.getRow(), dto.getColumn());
	}
}
