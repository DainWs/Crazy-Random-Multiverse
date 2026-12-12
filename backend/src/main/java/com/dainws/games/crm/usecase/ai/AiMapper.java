package com.dainws.games.crm.usecase.ai;

import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.usecase.ai.answer.AiAnswer;
import com.dainws.games.crm.usecase.ai.answer.AiAnswerReader;
import com.dainws.games.crm.usecase.ai.answer.AiFailure;
import com.dainws.games.crm.usecase.ai.answer.ChatResponseDto;
import com.dainws.games.crm.usecase.ai.answer.ChoiceDto;
import com.dainws.games.crm.usecase.ai.answer.ChoiceMessageDto;
import com.dainws.games.crm.usecase.ai.prompt.AiMessageWriter;
import com.dainws.games.crm.usecase.ai.prompt.AiPrompt;
import com.dainws.games.crm.usecase.ai.prompt.AiSchemaWriter;
import com.dainws.games.crm.usecase.ai.prompt.ChatMessageDto;
import com.dainws.games.crm.usecase.ai.prompt.ChatRequestDto;
import com.dainws.games.crm.usecase.ai.prompt.JsonSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.MenuDto;
import com.dainws.games.crm.usecase.ai.prompt.ObjectSchemaDto;
import com.dainws.games.crm.usecase.ai.prompt.ResponseFormatDto;
import com.dainws.games.crm.usecase.ai.prompt.UserMessageDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Turns the game into the prompt and the request of the model, and its response into an answer (AI-7, AI-10). */
public class AiMapper {
	private final Logger logger;
	private final ObjectMapper objectMapper;
	private final AiMessageWriter messageWriter;
	private final AiSchemaWriter schemaWriter;
	private final AiAnswerReader answerReader;

	public AiMapper() {
		AiNotation notation = new AiNotation();
		this.objectMapper = new ObjectMapper();
		this.messageWriter = new AiMessageWriter(notation);
		this.schemaWriter = new AiSchemaWriter(notation);
		this.answerReader = new AiAnswerReader(this.objectMapper, notation);

		this.logger = LoggerFactory.getLogger(getClass());
	}

	/** It reads the game, so it is called holding its lock. */
	public AiPrompt toPrompt(Game game, Player player, AiMenu menu) {
		ActionContextTemplate playerTemplate = new ActionContextTemplate();
		playerTemplate.setGameCode(game.getCode());
		playerTemplate.setSourcePlayerCode(player.getPlayerCode());

		UserMessageDto messageDto = this.messageWriter.write(game, player, menu);
		ObjectSchemaDto schemaDto = this.schemaWriter.write(menu);
		return new AiPrompt(messageDto, schemaDto, playerTemplate);
	}

	public ChatRequestDto toRequest(AiPrompt prompt, AiSettings settings) {
		List<ChatMessageDto> messages = new ArrayList<>();
		messages.add(this.toMessage("system", settings.getInstructions()));
		messages.add(this.toMessage("user", this.toCompactJson(prompt)));

		ChatRequestDto request = new ChatRequestDto();
		request.setModel(settings.getModel());
		request.setMessages(messages);
		request.setResponseFormat(this.toResponseFormat(prompt));
		request.setTemperature(settings.getTemperature());
		request.setMaxTokens(settings.getMaxTokens());
		request.setReasoningEffort(settings.getReasoningEffort());
		return request;
	}

	private ChatMessageDto toMessage(String role, String content) {
		ChatMessageDto message = new ChatMessageDto();
		message.setRole(role);
		message.setContent(content);
		return message;
	}

	private String toCompactJson(AiPrompt prompt) {
		try {
			return this.objectMapper.writeValueAsString(prompt.getUserMessage());
		}
		catch (JsonProcessingException exception) {
			ActionContextTemplate playerTemplate = prompt.getPlayerTemplate();
			PlayerCode playerCode = playerTemplate.getSourcePlayerCode();
			GameCode gameCode = playerTemplate.getGameCode();
			String message = "The message for %s of game %s cannot be written"
					.formatted(playerCode, gameCode);

			throw new UncheckedIOException(message, exception);
		}
	}

	private ResponseFormatDto toResponseFormat(AiPrompt prompt) {
		JsonSchemaDto jsonSchema = new JsonSchemaDto();
		jsonSchema.setName("action");
		jsonSchema.setStrict(true);
		jsonSchema.setSchema(prompt.getSchema());

		ResponseFormatDto responseFormat = new ResponseFormatDto();
		responseFormat.setType("json_schema");
		responseFormat.setJsonSchema(jsonSchema);
		return responseFormat;
	}

	public AiAnswer toAnswer(String responseBody, AiPrompt prompt) {
		try {
			ChatResponseDto response = this.objectMapper.readValue(responseBody, ChatResponseDto.class);
			return this.toAnswer(response, prompt);
		} catch (JsonProcessingException exception) {
			ActionContextTemplate playerTemplate = prompt.getPlayerTemplate();
			this.logUnreadable(playerTemplate, "the response of the model is not the agreed JSON");
			// At trace: the cause can quote the answer, which can name the cards of the hand (docs/constitution.md, section 8)
			this.logger.trace("The response of the model for the AI {} of game {} cannot be read",
					playerTemplate.getSourcePlayerCode(), playerTemplate.getGameCode(), exception);
			return AiAnswer.failed(AiFailure.UNREADABLE);
		}
	}

	private AiAnswer toAnswer(ChatResponseDto response, AiPrompt prompt) {
		ActionContextTemplate playerTemplate = prompt.getPlayerTemplate();
		ChoiceDto choice = this.findFirstChoice(response);
		if (choice == null) {
			this.logUnreadable(playerTemplate, "the response of the model has no answer");
			return AiAnswer.failed(AiFailure.UNREADABLE);
		}

		if ("length".equals(choice.getFinishReason())) {
			this.logUnreadable(playerTemplate, "the answer was cut by the limit of tokens");
			return AiAnswer.failed(AiFailure.UNREADABLE);
		}

		String content = this.readContent(choice);
		MenuDto menu = prompt.getUserMessage().getMenu();
		return this.answerReader.read(content, playerTemplate, menu);
	}

	private ChoiceDto findFirstChoice(ChatResponseDto response) {
		if (response == null || response.getChoices() == null || response.getChoices().isEmpty()) {
			return null;
		}

		return response.getChoices().get(0);
	}

	private String readContent(ChoiceDto choice) {
		ChoiceMessageDto message = choice.getMessage();
		if (message == null || message.getContent() == null) {
			return "";
		}

		return message.getContent();
	}

	private void logUnreadable(ActionContextTemplate playerTemplate, String reason) {
		PlayerCode playerCode = playerTemplate.getSourcePlayerCode();
		GameCode gameCode = playerTemplate.getGameCode();

		this.logger.warn("The AI {} of game {} got no action: {}", playerCode, gameCode, reason);
	}
}
