package com.dainws.games.crm.usecase.ai;

import org.springframework.stereotype.Component;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.player.Player;

/** The model of the AI. Writing reads the game, so it is called holding its lock; asking waits for the model, so it never is. */
@Component
public class AiClient {

	// TODO Phase 14.2, client of the chat API: build the user message and the schema of AI-7 to AI-10
	public AiPrompt write(Game game, Player player, AiMenu menu) {
		return new AiPrompt("", "");
	}

	// TODO Phase 14.2, client of the chat API: the call to crm.ai.url, answering a failure, a timeout or an unreadable answer
	public AiAnswer ask(AiPrompt prompt) {
		return AiAnswer.failed(AiFailure.FAILED);
	}
}
