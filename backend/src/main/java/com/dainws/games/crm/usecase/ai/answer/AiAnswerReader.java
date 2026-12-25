package com.dainws.games.crm.usecase.ai.answer;

import java.util.HashSet;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.exception.InvalidCodeException;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.dainws.games.crm.usecase.ai.action.ActionFormat;
import com.dainws.games.crm.usecase.ai.action.ActionFormats;
import com.dainws.games.crm.usecase.ai.prompt.MenuDto;
import com.dainws.games.crm.usecase.ai.prompt.SchemaPartWriter;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Reads the answer of the model (AI-10) into an action; anything else, or out of its menu, cannot be read (AI-15). */
public class AiAnswerReader {
	private final Logger logger;
	private final ObjectMapper objectMapper;
	private final ActionFormats actionFormats;

	public AiAnswerReader(ObjectMapper objectMapper, AiNotation notation) {
		this.objectMapper = objectMapper;
		this.actionFormats = new ActionFormats(notation, new SchemaPartWriter());
		this.logger = LoggerFactory.getLogger(getClass());
	}

	/** The player template has the game and the source player of the action; the answer never changes them. */
	public AiAnswer read(String content, ActionContextTemplate playerTemplate, MenuDto menu) {
		try {
			AnswerDto parsedAnswer = this.objectMapper.readValue(content, AnswerDto.class);
			AnswerDto answerDto = this.require(parsedAnswer, "answer");
			String reasoning = this.require(answerDto.getReasoning(), "reasoning");
			AnswerActionDto action = this.require(answerDto.getAction(), "action");
			ActionContextTemplate template = this.readAction(action, playerTemplate, menu);
			String actionText = this.objectMapper.writeValueAsString(action);
			return AiAnswer.of(reasoning, actionText, template);
		} catch (JsonProcessingException | IllegalArgumentException | InvalidCodeException exception) {
			// At trace: the cause can quote the cards of the hand (docs/constitution.md, section 8)
			this.logger.trace("The answer of the AI {} of game {} cannot be read", playerTemplate.getSourcePlayerCode(),
					playerTemplate.getGameCode(), exception);
			return AiAnswer.failed(AiFailure.UNREADABLE);
		}
	}

	private ActionContextTemplate readAction(AnswerActionDto action, ActionContextTemplate playerTemplate, MenuDto menu) {
		ActionType type = ActionType.valueOf(this.require(action.getKind(), SchemaPartWriter.KIND_FIELD));
		ActionFormat format = this.actionFormats.find(type) //
				.orElseThrow(() -> new IllegalArgumentException("The model cannot answer %s".formatted(type)));

		if (!this.readFieldNames(action).equals(format.getFields())) {
			throw new IllegalArgumentException("The %s of the answer has fields of another kind".formatted(type));
		}

		ActionContextTemplate template = new ActionContextTemplate();
		template.setType(type);
		template.setGameCode(playerTemplate.getGameCode());
		template.setSourcePlayerCode(playerTemplate.getSourcePlayerCode());
		format.read(action, template);
		if (!format.isInMenu(action, menu)) {
			throw new IllegalArgumentException("The %s of the answer is not in the menu".formatted(type));
		}

		return template;
	}

	/** The names of the fields the model wrote, besides the kind. */
	private Set<String> readFieldNames(AnswerActionDto action) {
		// A field the model did not write is null, and AnswerActionDto leaves the null fields out
		JsonNode actionNode = this.objectMapper.valueToTree(action);
		Set<String> fieldNames = new HashSet<>();
		actionNode.fieldNames().forEachRemaining(fieldNames::add);
		fieldNames.remove(SchemaPartWriter.KIND_FIELD);
		return fieldNames;
	}

	private <T> T require(T value, String field) {
		if (value == null) {
			throw new IllegalArgumentException("The answer has no %s".formatted(field));
		}

		return value;
	}
}
