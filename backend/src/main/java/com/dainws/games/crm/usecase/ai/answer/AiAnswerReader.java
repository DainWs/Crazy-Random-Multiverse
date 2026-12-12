package com.dainws.games.crm.usecase.ai.answer;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiConsumer;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.exception.InvalidCodeException;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Reads the answer of the model (AI-10) into an action of the player; anything else cannot be read (AI-15). */
public class AiAnswerReader {
	private final ObjectMapper objectMapper;
	private final AiNotation notation;
	private final Map<ActionType, BiConsumer<AnswerActionDto, ActionContextTemplate>> fieldReaders;

	public AiAnswerReader(ObjectMapper objectMapper, AiNotation notation) {
		this.objectMapper = objectMapper;
		this.notation = notation;

		this.fieldReaders = new EnumMap<>(ActionType.class);
		this.fieldReaders.put(ActionType.PUT_ACTION, this::readPut);
		this.fieldReaders.put(ActionType.MOVE_ACTION, this::readMove);
		this.fieldReaders.put(ActionType.ATTACK_ACTION, this::readAttack);
		this.fieldReaders.put(ActionType.EQUIP_ACTION, this::readEquip);
		this.fieldReaders.put(ActionType.PASS_TURN, this::readPass);
	}

	/** The player template has the game and the source player of the action; the answer never changes them. */
	public AiAnswer read(String content, ActionContextTemplate playerTemplate) {
		try {
			AnswerDto parsedAnswer = this.objectMapper.readValue(content, AnswerDto.class);
			AnswerDto answerDto = this.require(parsedAnswer, "answer");
			AnswerActionDto action = this.require(answerDto.getAction(), "action");
			ActionContextTemplate template = this.readAction(action, playerTemplate);
			String actionText = this.objectMapper.writeValueAsString(action);
			return AiAnswer.of(answerDto.getReasoning(), actionText, template);
		} catch (JsonProcessingException | IllegalArgumentException | InvalidCodeException exception) {
			return AiAnswer.failed(AiFailure.UNREADABLE);
		}
	}

	private ActionContextTemplate readAction(AnswerActionDto action, ActionContextTemplate playerTemplate) {
		ActionType type = ActionType.valueOf(this.require(action.getKind(), "kind"));
		BiConsumer<AnswerActionDto, ActionContextTemplate> fieldReader = this.fieldReaders.get(type);
		if (fieldReader == null) {
			throw new IllegalArgumentException("The model cannot answer %s".formatted(type));
		}

		ActionContextTemplate template = new ActionContextTemplate();
		template.setType(type);
		template.setGameCode(playerTemplate.getGameCode());
		template.setSourcePlayerCode(playerTemplate.getSourcePlayerCode());
		fieldReader.accept(action, template);
		return template;
	}

	private void readPut(AnswerActionDto action, ActionContextTemplate template) {
		template.setSourceCardCode(this.decodeCard(action.getCard(), "card"));
		template.setTargetPlayerCode(template.getSourcePlayerCode());
		template.setTargetCoordinate(this.decodeSlot(action.getSlot(), "slot"));
	}

	private void readMove(AnswerActionDto action, ActionContextTemplate template) {
		template.setSourceCoordinate(this.decodeSlot(action.getCard(), "card"));
		template.setTargetPlayerCode(template.getSourcePlayerCode());
		template.setTargetCoordinate(this.decodeSlot(action.getSlot(), "slot"));
	}

	private void readAttack(AnswerActionDto action, ActionContextTemplate template) {
		String target = this.require(action.getTarget(), "target");
		template.setSourceCoordinate(this.decodeSlot(action.getAttacker(), "attacker"));
		template.setTargetPlayerCode(this.notation.decodeTargetPlayer(target));
		template.setTargetCoordinate(this.notation.decodeTargetSlot(target));
	}

	private void readEquip(AnswerActionDto action, ActionContextTemplate template) {
		template.setSourceCardCode(this.decodeCard(action.getEquipment(), "equipment"));
		template.setTargetPlayerCode(template.getSourcePlayerCode());
		template.setTargetCoordinate(this.decodeSlot(action.getCard(), "card"));
	}

	/** Passing the turn has no field besides its kind (AI-10). */
	private void readPass(AnswerActionDto action, ActionContextTemplate template) {
	}

	private CardCode decodeCard(String text, String field) {
		return this.notation.decodeCard(this.require(text, field));
	}

	private Coordinate decodeSlot(String text, String field) {
		return this.notation.decodeSlot(this.require(text, field));
	}

	private <T> T require(T value, String field) {
		if (value == null) {
			throw new IllegalArgumentException("The answer has no %s".formatted(field));
		}

		return value;
	}
}
