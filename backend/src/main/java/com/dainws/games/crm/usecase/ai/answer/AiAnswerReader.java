package com.dainws.games.crm.usecase.ai.answer;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.exception.InvalidCodeException;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.dainws.games.crm.usecase.ai.prompt.AttackMenuDto;
import com.dainws.games.crm.usecase.ai.prompt.EquipMenuDto;
import com.dainws.games.crm.usecase.ai.prompt.MenuDto;
import com.dainws.games.crm.usecase.ai.prompt.PlaceMenuDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Reads the answer of the model (AI-10) into an action; anything else, or out of its menu, cannot be read (AI-15). */
public class AiAnswerReader {
	private final Logger logger;
	private final ObjectMapper objectMapper;
	private final AiNotation notation;
	private final Map<ActionType, Set<String>> branchFields;
	private final Map<ActionType, BiConsumer<AnswerActionDto, ActionContextTemplate>> fieldReaders;
	private final Map<ActionType, BiPredicate<AnswerActionDto, MenuDto>> menuChecks;

	public AiAnswerReader(ObjectMapper objectMapper, AiNotation notation) {
		this.objectMapper = objectMapper;
		this.notation = notation;

		// Each branch of the schema has these fields and no other (AI-10)
		this.branchFields = new EnumMap<>(ActionType.class);
		this.branchFields.put(ActionType.PUT_ACTION, Set.of("kind", "card", "slot"));
		this.branchFields.put(ActionType.MOVE_ACTION, Set.of("kind", "card", "slot"));
		this.branchFields.put(ActionType.ATTACK_ACTION, Set.of("kind", "attacker", "target"));
		this.branchFields.put(ActionType.EQUIP_ACTION, Set.of("kind", "equipment", "card"));
		this.branchFields.put(ActionType.PASS_TURN, Set.of("kind"));

		this.fieldReaders = new EnumMap<>(ActionType.class);
		this.fieldReaders.put(ActionType.PUT_ACTION, this::readPut);
		this.fieldReaders.put(ActionType.MOVE_ACTION, this::readMove);
		this.fieldReaders.put(ActionType.ATTACK_ACTION, this::readAttack);
		this.fieldReaders.put(ActionType.EQUIP_ACTION, this::readEquip);
		this.fieldReaders.put(ActionType.PASS_TURN, this::readPass);

		this.menuChecks = new EnumMap<>(ActionType.class);
		this.menuChecks.put(ActionType.PUT_ACTION, this::isPutInMenu);
		this.menuChecks.put(ActionType.MOVE_ACTION, this::isMoveInMenu);
		this.menuChecks.put(ActionType.ATTACK_ACTION, this::isAttackInMenu);
		this.menuChecks.put(ActionType.EQUIP_ACTION, this::isEquipInMenu);
		this.menuChecks.put(ActionType.PASS_TURN, this::isPassInMenu);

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
		ActionType type = ActionType.valueOf(this.require(action.getKind(), "kind"));
		BiConsumer<AnswerActionDto, ActionContextTemplate> fieldReader = this.fieldReaders.get(type);
		if (fieldReader == null) {
			throw new IllegalArgumentException("The model cannot answer %s".formatted(type));
		}

		if (!this.readFieldNames(action).equals(this.branchFields.get(type))) {
			throw new IllegalArgumentException("The %s of the answer has fields of another kind".formatted(type));
		}

		ActionContextTemplate template = new ActionContextTemplate();
		template.setType(type);
		template.setGameCode(playerTemplate.getGameCode());
		template.setSourcePlayerCode(playerTemplate.getSourcePlayerCode());
		fieldReader.accept(action, template);
		if (!this.menuChecks.get(type).test(action, menu)) {
			throw new IllegalArgumentException("The %s of the answer is not in the menu".formatted(type));
		}

		return template;
	}

	private Set<String> readFieldNames(AnswerActionDto action) {
		// A field the model did not write is null, and AnswerActionDto leaves the null fields out
		JsonNode actionNode = this.objectMapper.valueToTree(action);
		Set<String> fieldNames = new HashSet<>();
		actionNode.fieldNames().forEachRemaining(fieldNames::add);
		return fieldNames;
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

	private boolean isPutInMenu(AnswerActionDto action, MenuDto menu) {
		PlaceMenuDto place = menu.getPlace();
		return place != null && place.getCards().contains(action.getCard()) && place.getSlots().contains(action.getSlot());
	}

	private boolean isMoveInMenu(AnswerActionDto action, MenuDto menu) {
		Map<String, List<String>> moves = menu.getMove();
		return moves != null && moves.containsKey(action.getCard()) && moves.get(action.getCard()).contains(action.getSlot());
	}

	private boolean isAttackInMenu(AnswerActionDto action, MenuDto menu) {
		AttackMenuDto attack = menu.getAttack();
		return attack != null && attack.getAttackers().contains(action.getAttacker())
				&& attack.getTargets().contains(action.getTarget());
	}

	private boolean isEquipInMenu(AnswerActionDto action, MenuDto menu) {
		EquipMenuDto equip = menu.getEquip();
		return equip != null && equip.getEquipment().contains(action.getEquipment()) && equip.getCards().contains(action.getCard());
	}

	private boolean isPassInMenu(AnswerActionDto action, MenuDto menu) {
		return Boolean.TRUE.equals(menu.getPass());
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
