package com.dainws.games.crm.domain.core.player;

public class DummyPlayer extends Player {

	public DummyPlayer(PlayerCode code, String name) {
		super(code, name);
	}

	@Override
	public boolean isAi() {
		return false;
	}

}
