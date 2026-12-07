package com.dainws.games.crm.usecase.ai;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.usecase.ai.answer.AiAnswer;
import com.dainws.games.crm.usecase.ai.prompt.AiPrompt;

/** Answers what the test queued, takes the time the test says and notes whether it held the lock of the game. */
public class RecordingAiClient extends AiClient {
	private final AdjustableClock clock;
	private final Deque<AiAnswer> answers;
	private final List<Boolean> lockedWhileAsking;
	private Game game;
	private Duration modelTime;
	private RuntimeException failure;

	public RecordingAiClient(AdjustableClock clock) {
		super(new AiSettings());
		this.clock = clock;
		this.answers = new ArrayDeque<>();
		this.lockedWhileAsking = new ArrayList<>();
		this.modelTime = Duration.ZERO;
	}

	@Override
	public AiAnswer ask(AiPrompt prompt) {
		this.lockedWhileAsking.add(Thread.holdsLock(this.game));
		this.clock.advance(this.modelTime);
		if (this.failure != null) {
			throw this.failure;
		}

		return this.answers.poll();
	}

	public void addAnswer(AiAnswer answer) {
		this.answers.add(answer);
	}

	public void setGame(Game game) {
		this.game = game;
	}

	public void setModelTime(Duration modelTime) {
		this.modelTime = modelTime;
	}

	public void setFailure(RuntimeException failure) {
		this.failure = failure;
	}

	public List<Boolean> getLockedWhileAsking() {
		return List.copyOf(this.lockedWhileAsking);
	}
}
