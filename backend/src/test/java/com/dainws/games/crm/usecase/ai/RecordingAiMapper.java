package com.dainws.games.crm.usecase.ai;

import java.util.ArrayList;
import java.util.List;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.usecase.ai.prompt.AiPrompt;

/** Writes the real prompt and notes whether it held the lock of the game while writing it. */
public class RecordingAiMapper extends AiMapper {
	private final List<Boolean> lockedWhileWriting;
	private Game game;

	public RecordingAiMapper() {
		this.lockedWhileWriting = new ArrayList<>();
	}

	@Override
	public AiPrompt toPrompt(Game game, Player player, AiMenu menu) {
		this.lockedWhileWriting.add(Thread.holdsLock(this.game));
		return super.toPrompt(game, player, menu);
	}

	public void setGame(Game game) {
		this.game = game;
	}

	public List<Boolean> getLockedWhileWriting() {
		return List.copyOf(this.lockedWhileWriting);
	}
}
