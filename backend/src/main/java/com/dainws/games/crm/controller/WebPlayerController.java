package com.dainws.games.crm.controller;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.dainws.games.crm.controller.dto.ActionMapper;
import com.dainws.games.crm.controller.dto.response.ExceptionCodeDto;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionResult;
import com.dainws.games.crm.usecase.PlayerUsecase;
import com.dainws.games.crm.usecase.dto.ActionDto;
import com.dainws.games.crm.usecase.dto.ActionType;

@RestController
public class WebPlayerController implements PlayerController {

	private User userSession;

	private PlayerUsecase playerUsecase;
	
	private Map<ActionType, Function<ActionDto, ActionContextTemplate>> mappers;

	public WebPlayerController(PlayerUsecase playerUsecase) {
		this.playerUsecase = playerUsecase;

		this.mappers = new EnumMap<>(ActionType.class);
		this.mappers.put(ActionType.PUT_ACTION, ActionMapper::mapPutActionDto);
		this.mappers.put(ActionType.MOVE_ACTION, ActionMapper::mapMoveActionDto);
		this.mappers.put(ActionType.ATTACK_ACTION, ActionMapper::mapAttackActionDto);
		this.mappers.put(ActionType.EQUIP_ACTION, ActionMapper::mapEquipActionDto);
		this.mappers.put(ActionType.SURRENDER_ACTION, ActionMapper::mapSurrenderActionDto);
		this.mappers.put(ActionType.PASS_TURN, ActionMapper::mapPassTurnActionDto);
	}

	@Override
	public ResponseEntity<ExceptionCodeDto> dispatchAction(String gameCodeBase64UrlSafe, ActionDto actionDto) {
		GameCode gameCode = GameCode.fromBase64UrlSafe(gameCodeBase64UrlSafe);

		ActionContextTemplate contextTemplate = this.mappers.get(actionDto.getType())
				.apply(actionDto);

		if (!gameCode.equals(contextTemplate.getGameCode())) {
			return ResponseEntity.badRequest() //
				.body(new ExceptionCodeDto("exception.request.malformed"));
		}

		User user = this.userSession.clone();
		ActionType type = actionDto.getType();
		ActionResult result = this.playerUsecase.performAction(user, type, contextTemplate);

		return this.toResponse(result);
	}

	private ResponseEntity<ExceptionCodeDto> toResponse(ActionResult result) {
		if (result.isSuccessful()) {
			return ResponseEntity.ok().build();
		}

		ExceptionCodeDto exceptionCodeDto = new ExceptionCodeDto(result.getExceptionCode().value());
		return ResponseEntity.badRequest().body(exceptionCodeDto);
	}

	@Autowired
	public void setUserSession(User userSession) {
		this.userSession = userSession;
	}
}
