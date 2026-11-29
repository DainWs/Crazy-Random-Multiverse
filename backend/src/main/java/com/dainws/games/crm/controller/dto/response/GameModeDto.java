package com.dainws.games.crm.controller.dto.response;

import com.dainws.games.crm.domain.core.GameMode;
import com.dainws.games.crm.domain.mode.GameModes;

public enum GameModeDto {
	CLASSIC(GameModes.CLASSIC);

	private GameMode domainGameMode;

	private GameModeDto(GameMode domainGameMode) {
		this.domainGameMode = domainGameMode;
	}

	public GameMode getDomainGameMode() {
		return domainGameMode;
	}

	public static GameModeDto from(GameMode domainGameMode) {
		for (GameModeDto gameMode : values()) {
			if (gameMode.domainGameMode.equals(domainGameMode)) {
				return gameMode;
			}
		}

		throw new IllegalArgumentException("Unknown game mode " + domainGameMode);
	}
}
