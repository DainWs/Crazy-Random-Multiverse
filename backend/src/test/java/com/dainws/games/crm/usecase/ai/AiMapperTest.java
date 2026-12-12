package com.dainws.games.crm.usecase.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.usecase.ai.answer.AiAnswer;
import com.dainws.games.crm.usecase.ai.answer.AiFailure;
import com.dainws.games.crm.usecase.ai.answer.ChatResponseDto;
import com.dainws.games.crm.usecase.ai.answer.ChoiceDto;
import com.dainws.games.crm.usecase.ai.answer.ChoiceMessageDto;
import com.dainws.games.crm.usecase.ai.prompt.AiPrompt;
import com.dainws.games.crm.usecase.ai.prompt.ChatMessageDto;
import com.dainws.games.crm.usecase.ai.prompt.ChatRequestDto;
import com.dainws.games.crm.usecase.ai.prompt.UserMessageDto;
import com.fasterxml.jackson.databind.ObjectMapper;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class AiMapperTest {

	private static final String INSTRUCTIONS_FILE = "ai/instructions.txt";
	private static final String ATTACK_CONTENT = "{\"reasoning\":\"why\",\"action\":{\"kind\":\"ATTACK_ACTION\","
			+ "\"attacker\":\"1-0\",\"target\":\"rival-2@0-0\"}}";

	ObjectMapper objectMapper;
	AiSettings settings;
	AiMapper aiMapper;
	Game game;
	Player ai;
	AiPrompt prompt;
	Logger mapperLogger;
	ListAppender<ILoggingEvent> logAppender;

	@BeforeEach
	void beforeEach() {
		this.objectMapper = new ObjectMapper();
		this.settings = new AiSettings();
		this.settings.setInstructionsFile(new ClassPathResource(INSTRUCTIONS_FILE));
		this.settings.setModel("test-model");
		this.settings.setReasoningEffort("none");
		this.settings.setTemperature(0);
		this.settings.setMaxTokens(1024);

		this.aiMapper = new AiMapper();
		this.game = AiGameFixture.createGame();
		this.ai = this.game.getPlayer(AiGameFixture.AI_CODE);
		this.prompt = this.aiMapper.toPrompt(this.game, this.ai, new AiMenu(this.game, this.ai));

		this.mapperLogger = (Logger) LoggerFactory.getLogger(AiMapper.class);
		this.mapperLogger.setLevel(Level.TRACE);
		this.logAppender = new ListAppender<>();
		this.logAppender.start();
		this.mapperLogger.addAppender(this.logAppender);
	}

	@AfterEach
	void afterEach() {
		this.mapperLogger.detachAppender(this.logAppender);
	}

	// AI-7
	@Test
	void testGivenGameAndPlayer_whenToPrompt_thenTheUserMessageIsTheOneOfThePlayer() {
		assertEquals("ai-1", this.prompt.getUserMessage().getYou());
	}

	// AI-14
	@Test
	void testGivenGameAndPlayer_whenToPrompt_thenTheTemplateHasTheGameAndThePlayer() {
		assertEquals(this.game.getCode(), this.prompt.getPlayerTemplate().getGameCode());
		assertEquals(AiGameFixture.AI_CODE, this.prompt.getPlayerTemplate().getSourcePlayerCode());
	}

	// AI-10
	@Test
	void testGivenPrompt_whenToRequest_thenItCarriesTheModelAndTheSettingsOfTheAnswer() {
		ChatRequestDto request = this.aiMapper.toRequest(this.prompt, this.settings);

		assertEquals("test-model", request.getModel());
		assertEquals(0.0, request.getTemperature());
		assertEquals(1024, request.getMaxTokens());
		assertEquals("none", request.getReasoningEffort());
	}

	// AI-6, AI-10
	@Test
	void testGivenPrompt_whenToRequest_thenTheAnswerIsConstrainedToTheSchemaOfTheMenu() {
		ChatRequestDto request = this.aiMapper.toRequest(this.prompt, this.settings);

		assertEquals("json_schema", request.getResponseFormat().getType());
		assertEquals("action", request.getResponseFormat().getJsonSchema().getName());
		assertTrue(request.getResponseFormat().getJsonSchema().isStrict());
	}

	// AI-6, AI-10
	@Test
	void testGivenPrompt_whenToRequest_thenTheSchemaIsTheOneOfThePrompt() {
		ChatRequestDto request = this.aiMapper.toRequest(this.prompt, this.settings);

		assertSame(this.prompt.getSchema(), request.getResponseFormat().getJsonSchema().getSchema());
	}

	// AI-7, AI-11
	@Test
	void testGivenPrompt_whenToRequest_thenTheFirstMessageHasTheInstructions() throws IOException {
		ChatRequestDto request = this.aiMapper.toRequest(this.prompt, this.settings);

		assertEquals("system", request.getMessages().get(0).getRole());
		assertEquals(this.readInstructions(), request.getMessages().get(0).getContent());
	}

	// AI-7
	@Test
	void testGivenPrompt_whenToRequest_thenTheSecondMessageHasTheUserMessage() throws IOException {
		ChatRequestDto request = this.aiMapper.toRequest(this.prompt, this.settings);

		ChatMessageDto message = request.getMessages().get(1);
		UserMessageDto userMessage = this.objectMapper.readValue(message.getContent(), UserMessageDto.class);
		assertEquals("user", message.getRole());
		assertEquals("ai-1", userMessage.getYou());
	}

	// AI-10
	@Test
	void testGivenResponseWithAnAction_whenToAnswer_thenTheActionIsRead() throws IOException {
		AiAnswer answer = this.aiMapper.toAnswer(this.chatResponse("stop", ATTACK_CONTENT), this.prompt);

		assertEquals(ActionType.ATTACK_ACTION, answer.getTemplate().getType());
	}

	// AI-15
	@Test
	void testGivenAnswerCutAtTheMaxTokens_whenToAnswer_thenItCannotBeRead() throws IOException {
		AiAnswer answer = this.aiMapper.toAnswer(this.chatResponse("length", ATTACK_CONTENT), this.prompt);

		assertEquals(AiFailure.UNREADABLE, answer.getFailure());
	}

	// AI-15
	@Test
	void testGivenContentThatIsNotTheAgreedJson_whenToAnswer_thenItCannotBeRead() throws IOException {
		AiAnswer answer = this.aiMapper.toAnswer(this.chatResponse("stop", "I will attack"), this.prompt);

		assertEquals(AiFailure.UNREADABLE, answer.getFailure());
	}

	// AI-15
	@Test
	void testGivenResponseWithoutChoices_whenToAnswer_thenItCannotBeRead() {
		AiAnswer answer = this.aiMapper.toAnswer("{\"choices\":[]}", this.prompt);

		assertEquals(AiFailure.UNREADABLE, answer.getFailure());
	}

	// AI-15
	@Test
	void testGivenResponseThatIsNotJson_whenToAnswer_thenItCannotBeRead() {
		AiAnswer answer = this.aiMapper.toAnswer("<html>gateway</html>", this.prompt);

		assertEquals(AiFailure.UNREADABLE, answer.getFailure());
	}

	// AI-12 (docs/constitution.md, section 8)
	@Test
	void testGivenResponseThatIsNotJson_whenToAnswer_thenItsCauseIsLoggedOnlyAtTrace() {
		this.aiMapper.toAnswer("<html>gateway</html>", this.prompt);

		List<ILoggingEvent> eventsWithCause = this.logAppender.list.stream() //
				.filter(event -> event.getThrowableProxy() != null) //
				.toList();
		assertEquals(List.of(Level.TRACE), eventsWithCause.stream().map(ILoggingEvent::getLevel).toList());
	}

	private String chatResponse(String finishReason, String content) throws IOException {
		ChoiceMessageDto message = new ChoiceMessageDto();
		message.setContent(content);

		ChoiceDto choice = new ChoiceDto();
		choice.setFinishReason(finishReason);
		choice.setMessage(message);

		ChatResponseDto response = new ChatResponseDto();
		response.setChoices(List.of(choice));
		return this.objectMapper.writeValueAsString(response);
	}

	private String readInstructions() throws IOException {
		return new ClassPathResource(INSTRUCTIONS_FILE).getContentAsString(StandardCharsets.UTF_8);
	}
}
