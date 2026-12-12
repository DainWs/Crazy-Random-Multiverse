package com.dainws.games.crm.usecase.ai.answer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;

import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.dainws.games.crm.usecase.ai.prompt.AttackMenuDto;
import com.dainws.games.crm.usecase.ai.prompt.EquipMenuDto;
import com.dainws.games.crm.usecase.ai.prompt.MenuDto;
import com.dainws.games.crm.usecase.ai.prompt.PlaceMenuDto;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class AiAnswerReaderTest {

	private static final PlayerCode AI_CODE = PlayerCode.from("ai-1");
	private static final PlayerCode RIVAL_CODE = PlayerCode.from("rival-1");

	GameCode gameCode;
	ActionContextTemplate playerTemplate;
	MenuDto menu;
	AiAnswerReader reader;
	Logger readerLogger;
	ListAppender<ILoggingEvent> logAppender;

	@BeforeEach
	void beforeEach() {
		this.gameCode = new GameCode();
		this.playerTemplate = new ActionContextTemplate();
		this.playerTemplate.setGameCode(this.gameCode);
		this.playerTemplate.setSourcePlayerCode(AI_CODE);
		this.menu = this.createMenu();
		this.reader = new AiAnswerReader(new ObjectMapper(), new AiNotation());

		this.readerLogger = (Logger) LoggerFactory.getLogger(AiAnswerReader.class);
		this.readerLogger.setLevel(Level.TRACE);
		this.logAppender = new ListAppender<>();
		this.logAppender.start();
		this.readerLogger.addAppender(this.logAppender);
	}

	@AfterEach
	void afterEach() {
		this.readerLogger.detachAppender(this.logAppender);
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
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"ATTACK_ACTION\",\"attacker\":\"1-0\",\"target\":\"0-0\"}}",
			"{\"action\":{\"kind\":\"PASS_TURN\"}}",
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"PASS_TURN\",\"card\":\"1-0\"}}",
			"{\"reasoning\":\"why\",\"action\":{\"kind\":\"PUT_ACTION\",\"card\":\"WARRIOR:5\",\"slot\":\"2-1\",\"attacker\":\"1-0\"}}"
	})
	void testGivenContentThatIsNotTheAgreedJson_whenRead_thenItCannotBeRead(String content) {
		AiAnswer answer = this.reader.read(content, this.playerTemplate, this.menu);

		assertEquals(AiFailure.UNREADABLE, answer.getFailure());
	}

	// AI-15 (docs/constitution.md, section 7)
	@Test
	void testGivenContentThatIsNotTheAgreedJson_whenRead_thenTheCauseIsLogged() {
		this.reader.read("not json", this.playerTemplate, this.menu);

		assertNotNull(this.logAppender.list.get(0).getThrowableProxy());
	}

	// AI-10, AI-15
	@ParameterizedTest
	@ValueSource(strings = {
			"{\"kind\":\"PUT_ACTION\",\"card\":\"WARRIOR:6\",\"slot\":\"2-1\"}",
			"{\"kind\":\"PUT_ACTION\",\"card\":\"WARRIOR:5\",\"slot\":\"2-2\"}",
			"{\"kind\":\"MOVE_ACTION\",\"card\":\"1-1\",\"slot\":\"2-1\"}",
			"{\"kind\":\"MOVE_ACTION\",\"card\":\"1-0\",\"slot\":\"2-2\"}",
			"{\"kind\":\"ATTACK_ACTION\",\"attacker\":\"1-1\",\"target\":\"rival-1@0-0\"}",
			"{\"kind\":\"ATTACK_ACTION\",\"attacker\":\"1-0\",\"target\":\"rival-1@1-0\"}",
			"{\"kind\":\"EQUIP_ACTION\",\"equipment\":\"EQUIPMENT:3\",\"card\":\"0-0\"}",
			"{\"kind\":\"EQUIP_ACTION\",\"equipment\":\"EQUIPMENT:2\",\"card\":\"1-2\"}"
	})
	void testGivenAnswerWithAValueOutOfTheMenu_whenRead_thenItCannotBeRead(String actionJson) {
		AiAnswer answer = this.read(actionJson);

		assertEquals(AiFailure.UNREADABLE, answer.getFailure());
	}

	// AI-9, AI-15
	@Test
	void testGivenMenuWithoutPlace_whenReadAPutAnswer_thenItCannotBeRead() {
		this.menu.setPlace(null);

		AiAnswer answer = this.read("{\"kind\":\"PUT_ACTION\",\"card\":\"WARRIOR:5\",\"slot\":\"2-1\"}");

		assertEquals(AiFailure.UNREADABLE, answer.getFailure());
	}

	private AiAnswer read(String actionJson) {
		String content = "{\"reasoning\":\"why\",\"action\":%s}".formatted(actionJson);
		return this.reader.read(content, this.playerTemplate, this.menu);
	}

	private MenuDto createMenu() {
		PlaceMenuDto place = new PlaceMenuDto();
		place.setCards(List.of("WARRIOR:5"));
		place.setSlots(List.of("2-1"));

		AttackMenuDto attack = new AttackMenuDto();
		attack.setAttackers(List.of("1-0"));
		attack.setTargets(List.of("rival-1@0-0"));

		EquipMenuDto equip = new EquipMenuDto();
		equip.setEquipment(List.of("EQUIPMENT:2"));
		equip.setCards(List.of("0-0"));

		MenuDto menuDto = new MenuDto();
		menuDto.setPlace(place);
		menuDto.setMove(Map.of("1-0", List.of("2-1")));
		menuDto.setAttack(attack);
		menuDto.setEquip(equip);
		menuDto.setPass(true);
		return menuDto;
	}
}
