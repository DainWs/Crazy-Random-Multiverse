package com.dainws.games.crm.usecase.ai;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.usecase.ai.answer.AiAnswer;
import com.dainws.games.crm.usecase.ai.answer.AiFailure;
import com.dainws.games.crm.usecase.ai.prompt.AiPrompt;
import com.dainws.games.crm.usecase.ai.prompt.ChatRequestDto;

/** The call to the model through the chat API compatible with OpenAI (AI-6). It waits for the model, so it never holds a lock. */
public class AiClient {
	private final Logger logger;
	private final AiSettings settings;
	private final WebClient webClient;
	private AiMapper aiMapper;

	public AiClient(AiSettings settings) {
		this.settings = settings;
		this.webClient = WebClient.create();
		this.aiMapper = new AiMapper();

		this.logger = LoggerFactory.getLogger(getClass());
	}

	public AiAnswer ask(AiPrompt prompt) {
		String chatPath = "/chat/completions";
		ActionContextTemplate playerTemplate = prompt.getPlayerTemplate();

		try {
			ChatRequestDto request = this.aiMapper.toRequest(prompt, this.settings);
			String answer = this.webClient.post() //
					.uri(this.settings.getUrl() + chatPath) //
					.bodyValue(request) //
					.retrieve() //
					.bodyToMono(String.class) //
					.blockOptional(this.settings.getResponseTimeout()) //
					.orElse("");

			return this.aiMapper.toAnswer(answer, prompt);
		} 
		catch (WebClientResponseException e) {
			return this.fail(playerTemplate, AiFailure.FAILED, "the model answered the status " + e.getStatusCode());
		} 
		catch (WebClientRequestException e) {
			return this.fail(playerTemplate, AiFailure.FAILED, "the model could not be reached: " + e.getMessage());
		}
		catch (IllegalStateException e) {
			Duration timeout = this.settings.getResponseTimeout();
			return this.fail(playerTemplate, AiFailure.TIMED_OUT, "the model did not answer in " + timeout);
		}
		// Last net: the turn of the AI runs on a task with no caller to catch it, and it must pass (AI-15)
		catch (RuntimeException exception) {
			this.logger.error("The model of game {} failed unexpectedly", playerTemplate.getGameCode(), exception);
			return AiAnswer.failed(AiFailure.FAILED);
		}
	}

	private AiAnswer fail(ActionContextTemplate playerTemplate, AiFailure failure, String reason) {
		PlayerCode playerCode = playerTemplate.getSourcePlayerCode();
		GameCode gameCode = playerTemplate.getGameCode();

		this.logger.warn("The AI {} of game {} got no action: {}", playerCode, gameCode, reason);
		return AiAnswer.failed(failure);
	}

	public void setAiMapper(AiMapper aiMapper) {
		this.aiMapper = aiMapper;
	}
}
