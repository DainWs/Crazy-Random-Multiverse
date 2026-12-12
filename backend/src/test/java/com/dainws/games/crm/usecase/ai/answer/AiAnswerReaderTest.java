package com.dainws.games.crm.usecase.ai.answer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.fasterxml.jackson.databind.ObjectMapper;

class AiAnswerReaderTest {

	private static final PlayerCode AI_CODE = PlayerCode.from("ai-1");
	private static final PlayerCode RIVAL_CODE = PlayerCode.from("rival-1");

	GameCode gameCode;
	ActionContextTemplate playerTemplate;
	AiAnswerReader reader;

	@BeforeEach
	void beforeEach() {
		this.gameCode = new GameCode();
		this.playerTemplate = new ActionContextTemplate();
		this.playerTemplate.setGameCode(this.gameCode);
		this.playerTemplate.setSourcePlayerCode(AI_CODE);
		this.reader = new AiAnswerReader(new ObjectMapper(), new AiNotation());
	}

	// AI-10
	@Test
	void testGivenAnswerWithReasoning_whenRead_thenTheReasoningIsKept() {
		AiAnswer answer = this.read("{\"kind\":\"PASS_TURN\"}");

		assertEquals("why", answer.getReasoning());
	}

	// AI-12
	@Test
	void testGivenAnswerWithAnAction_whenRead_thenTheActionIsKeptAsTheModelWroteIt() {
		String action = "{\"kind\":\"PUT_ACTION\",\"card\":\"WARRIOR:5\",\"slot\":\"2-1\"}";

		AiAnswer answer = this.read(action);

		assertEquals(action, answer.getAction());
	}

	// AI-10
	@Test
	void testGivenPutAnswer_whenRead_thenTheTemplateHasTheCardAndTheSlotOfItsOwnZone() {
		AiAnswer answer = this.read("{\"kind\":\"PUT_ACTION\",\"card\":\"WARRIOR:5\",\"slot\":\"2-1\"}");

		ActionContextTemplate template = answer.getTemplate();
		assertEquals(ActionType.PUT_ACTION, template.getType());
		assertEquals(new CardCode(5, CardType.WARRIOR), template.getSourceCardCode());
		assertEquals(AI_CODE, template.getTargetPlayerCode());
		assertEquals(new Coordinate(2, 1), template.getTargetCoordinate());
	}

	// AI-10
	@Test
	void testGivenMoveAnswer_whenRead_thenTheTemplateMovesFromTheSlotOfTheCardToTheSlot() {
		AiAnswer answer = this.read("{\"kind\":\"MOVE_ACTION\",\"card\":\"1-0\",\"slot\":\"2-1\"}");

		ActionContextTemplate template = answer.getTemplate();
		assertEquals(ActionType.MOVE_ACTION, template.getType());
		assertEquals(new Coordinate(1, 0), template.getSourceCoordinate());
		assertEquals(AI_CODE, template.getTargetPlayerCode());
		assertEquals(new Coordinate(2, 1), template.getTargetCoordinate());
	}

	// AI-10
	@Test
	void testGivenAttackAnswer_whenRead_thenTheTemplateAttacksTheCardOfTheRival() {
		AiAnswer answer = this.read("{\"kind\":\"ATTACK_ACTION\",\"attacker\":\"1-0\",\"target\":\"rival-1@0-0\"}");

		ActionContextTemplate template = answer.getTemplate();
		assertEquals(ActionType.ATTACK_ACTION, template.getType());
		assertEquals(new Coordinate(1, 0), template.getSourceCoordinate());
		assertEquals(RIVAL_CODE, template.getTargetPlayerCode());
		assertEquals(new Coordinate(0, 0), template.getTargetCoordinate());
	}

	// AI-10
	@Test
	void testGivenEquipAnswer_whenRead_thenTheTemplateEquipsTheCardOfItsOwnZone() {
		AiAnswer answer = this.read("{\"kind\":\"EQUIP_ACTION\",\"equipment\":\"EQUIPMENT:2\",\"card\":\"0-0\"}");

		ActionContextTemplate template = answer.getTemplate();
		assertEquals(ActionType.EQUIP_ACTION, template.getType());
		assertEquals(new CardCode(2, CardType.EQUIPMENT), template.getSourceCardCode());
		assertEquals(AI_CODE, template.getTargetPlayerCode());
		assertEquals(new Coordinate(0, 0), template.getTargetCoordinate());
	}

	// AI-10
	@Test
	void testGivenPassAnswer_whenRead_thenTheTemplateIsOfTheGameAndThePlayer() {
		AiAnswer answer = this.read("{\"kind\":\"PASS_TURN\"}");

		ActionContextTemplate template = answer.getTemplate();
		assertEquals(ActionType.PASS_TURN, template.getType());
		assertEquals(this.gameCode, template.getGameCode());
		assertEquals(AI_CODE, template.getSourcePlayerCode());
	}

	// AI-15
	@ParameterizedTest
	@ValueSource(strings = {
			"not json",
			"",
			"{}",
			"{\"reasoning\":\"why\"}",
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"DANCE\"}}",
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"SURRENDER_ACTION\"}}",
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"PUT_ACTION\",\"card\":\"WARRIOR:5\"}}",
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"PUT_ACTION\",\"card\":\"WARRIOR-5\",\"slot\":\"2-1\"}}",
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"PUT_ACTION\",\"card\":\"WARRIOR:five\",\"slot\":\"2-1\"}}",
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"PUT_ACTION\",\"card\":\"WIZARD:5\",\"slot\":\"2-1\"}}",
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"PUT_ACTION\",\"card\":\"WARRIOR:5\",\"slot\":\"second\"}}",
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"ATTACK_ACTION\",\"attacker\":\"1-0\",\"target\":\"0-0\"}}"
	})
	void testGivenContentThatIsNotTheAgreedJson_whenRead_thenItCannotBeRead(String content) {
		AiAnswer answer = this.reader.read(content, this.playerTemplate);

		assertEquals(AiFailure.UNREADABLE, answer.getFailure());
	}

	private AiAnswer read(String actionJson) {
		String content = "{\"reasoning\":\"why\",\"action\":%s}".formatted(actionJson);
		return this.reader.read(content, this.playerTemplate);
	}
}
