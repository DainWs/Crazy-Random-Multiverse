package com.dainws.games.crm.usecase.ai;

import java.util.ArrayList;
import java.util.List;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.usecase.ai.answer.AiAnswer;
import com.dainws.games.crm.usecase.ai.prompt.AiPrompt;
import com.dainws.games.crm.usecase.ai.prompt.ChatRequestDto;

/** Writes the real prompt noting whether it held the lock of the game, and fails the request or the answer when told to. */
public class RecordingAiMapper extends AiMapper {
	private final List<Boolean> lockedWhileWriting;
	private Game game;
	private RuntimeException requestFailure;
	private RuntimeException answerFailure;

	public RecordingAiMapper() {
		this.lockedWhileWriting = new ArrayList<>();
	}

	@Override
	public AiPrompt toPrompt(Game game, Player player, AiMenu menu) {
		this.lockedWhileWriting.add(Thread.holdsLock(this.game));
		return super.toPrompt(game, player, menu);
	}

	@Override
	public ChatRequestDto toRequest(AiPrompt prompt, AiSettings settings) {
		if (this.requestFailure != null) {
			throw this.requestFailure;
		}

		return super.toRequest(prompt, settings);
	}

	@Override
	public AiAnswer toAnswer(String responseBody, AiPrompt prompt) {
		if (this.answerFailure != null) {
			throw this.answerFailure;
		}

		return super.toAnswer(responseBody, prompt);
	}

	public void setGame(Game game) {
		this.game = game;
	}

	public void setRequestFailure(RuntimeException requestFailure) {
		this.requestFailure = requestFailure;
	}

	public void setAnswerFailure(RuntimeException answerFailure) {
		this.answerFailure = answerFailure;
	}

	public List<Boolean> getLockedWhileWriting() {
		return List.copyOf(this.lockedWhileWriting);
	}
}
