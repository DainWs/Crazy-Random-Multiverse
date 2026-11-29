package com.dainws.games.crm.usecase.dto;

import com.dainws.games.crm.controller.dto.response.GameModeDto;

import jakarta.validation.constraints.NotNull;

public class UpdatePartyRequest {
	@NotNull
	private Integer maxUsers;

	@NotNull
	private GameModeDto gameMode;
	
	public UpdatePartyRequest() {
	}

	public GameModeDto getGameMode() {
		return gameMode;
	}

	public void setGameMode(GameModeDto gameMode) {
		this.gameMode = gameMode;
	}

	public Integer getMaxUsers() {
		return maxUsers;
	}

	public void setMaxUsers(Integer maxUsers) {
		this.maxUsers = maxUsers;
	}
}
