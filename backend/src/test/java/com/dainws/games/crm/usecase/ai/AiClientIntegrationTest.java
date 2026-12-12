package com.dainws.games.crm.usecase.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/** The call to the chat API against a local server of the JDK. It never reaches a real model. */
class AiClientIntegrationTest {

	private static final String ATTACK_CONTENT = "{\"reasoning\":\"why\",\"action\":{\"kind\":\"ATTACK_ACTION\","
			+ "\"attacker\":\"1-0\",\"target\":\"rival-2@0-0\"}}";

	ObjectMapper objectMapper;
	HttpServer server;
	CountDownLatch releaseServer;
	String requestMethod;
	String requestPath;
	String requestContentType;
	int responseStatus;
	boolean isModelSlow;
	String responseBody;
	AiSettings settings;
	AiClient client;
	AiPrompt prompt;

	@BeforeEach
	void beforeEach() throws IOException {
		this.objectMapper = new ObjectMapper();
		this.releaseServer = new CountDownLatch(1);
		this.responseStatus = HttpURLConnection.HTTP_OK;
		this.responseBody = this.chatResponse(ATTACK_CONTENT);

		this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		this.server.createContext("/v1/chat/completions", this::handle);
		this.server.start();

		this.settings = new AiSettings();
		this.settings.setInstructionsFile(new ClassPathResource("ai/instructions.txt"));
		this.settings.setUrl("http://127.0.0.1:%d/v1".formatted(this.server.getAddress().getPort()));
		this.settings.setModel("test-model");
		this.settings.setResponseTimeout(Duration.ofSeconds(5));
		this.settings.setReasoningEffort("none");
		this.settings.setTemperature(0);
		this.settings.setMaxTokens(1024);
		this.client = new AiClient(this.settings);

		Game game = AiGameFixture.createGame();
		Player ai = game.getPlayer(AiGameFixture.AI_CODE);
		this.prompt = new AiMapper().toPrompt(game, ai, new AiMenu(game, ai));
	}

	@AfterEach
	void afterEach() {
		this.releaseServer.countDown();
		this.server.stop(0);
	}

	// AI-6
	@Test
	void testGivenModelThatAnswers_whenAsk_thenTheActionIsRead() {
		AiAnswer answer = this.client.ask(this.prompt);

		assertEquals(ActionType.ATTACK_ACTION, answer.getTemplate().getType());
	}

	// AI-6
	@Test
	void testGivenModelThatAnswers_whenAsk_thenTheRequestIsAPostToTheChatCompletions() {
		this.client.ask(this.prompt);

		assertEquals("POST /v1/chat/completions", this.requestMethod + " " + this.requestPath);
	}

	// AI-6
	@Test
	void testGivenModelThatAnswers_whenAsk_thenTheRequestIsJson() {
		this.client.ask(this.prompt);

		assertEquals("application/json", this.requestContentType);
	}

	// AI-15
	@Test
	void testGivenServerError_whenAsk_thenTheModelFailed() {
		this.responseStatus = HttpURLConnection.HTTP_INTERNAL_ERROR;

		AiAnswer answer = this.client.ask(this.prompt);

		assertEquals(AiFailure.FAILED, answer.getFailure());
	}

	// AI-15
	@Test
	void testGivenServiceThatIsDown_whenAsk_thenTheModelFailed() {
		this.server.stop(0);

		AiAnswer answer = this.client.ask(this.prompt);

		assertEquals(AiFailure.FAILED, answer.getFailure());
	}

	// AI-15
	@Test
	void testGivenModelThatDoesNotAnswerInTime_whenAsk_thenItTimedOut() {
		this.settings.setResponseTimeout(Duration.ZERO);
		this.isModelSlow = true;

		AiAnswer answer = this.client.ask(this.prompt);

		assertEquals(AiFailure.TIMED_OUT, answer.getFailure());
	}

	// AI-15 (docs/constitution.md, section 7)
	@Test
	void testGivenRequestThatCannotBeWritten_whenAsk_thenTheModelFailedInsteadOfTimingOut() {
		RecordingAiMapper aiMapper = new RecordingAiMapper();
		aiMapper.setRequestFailure(new UncheckedIOException("cannot write", new IOException()));
		this.client.setAiMapper(aiMapper);

		AiAnswer answer = this.client.ask(this.prompt);

		assertEquals(AiFailure.FAILED, answer.getFailure());
	}

	// AI-15
	@Test
	void testGivenAnswerThatFailsUnexpectedly_whenAsk_thenTheModelFailed() {
		RecordingAiMapper aiMapper = new RecordingAiMapper();
		aiMapper.setAnswerFailure(new IllegalArgumentException("unexpected"));
		this.client.setAiMapper(aiMapper);

		AiAnswer answer = this.client.ask(this.prompt);

		assertEquals(AiFailure.FAILED, answer.getFailure());
	}

	private void handle(HttpExchange exchange) throws IOException {
		this.requestMethod = exchange.getRequestMethod();
		this.requestPath = exchange.getRequestURI().getPath();
		this.requestContentType = exchange.getRequestHeaders().getFirst("Content-Type");
		exchange.getRequestBody().readAllBytes();
		this.waitIfTheModelIsSlow();

		byte[] response = this.responseBody.getBytes(StandardCharsets.UTF_8);
		exchange.sendResponseHeaders(this.responseStatus, response.length);
		exchange.getResponseBody().write(response);
		exchange.close();
	}

	private void waitIfTheModelIsSlow() {
		if (this.isModelSlow) {
			try {
				this.releaseServer.await();
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
			}
		}
	}

	private String chatResponse(String content) throws IOException {
		ChoiceMessageDto message = new ChoiceMessageDto();
		message.setContent(content);

		ChoiceDto choice = new ChoiceDto();
		choice.setFinishReason("stop");
		choice.setMessage(message);

		ChatResponseDto response = new ChatResponseDto();
		response.setChoices(List.of(choice));
		return this.objectMapper.writeValueAsString(response);
	}
}
