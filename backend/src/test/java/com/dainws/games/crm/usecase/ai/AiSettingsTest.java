package com.dainws.games.crm.usecase.ai;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

class AiSettingsTest {

	// AI-6, AI-10, AI-15, AI-16
	@Test
	void testGivenPropertiesOfTheAi_whenBind_thenEachOneReachesItsSetting() {
		Map<String, String> properties = Map.of( //
				"crm.ai.url", "http://localhost:11434/v1", //
				"crm.ai.model", "gemma4:12b-it-q4_K_M", //
				"crm.ai.response-timeout", "PT120S", //
				"crm.ai.reasoning-effort", "none", //
				"crm.ai.temperature", "0.5", //
				"crm.ai.max-tokens", "1024", //
				"crm.ai.action-delay", "PT1S");
		Binder binder = new Binder(new MapConfigurationPropertySource(properties));

		AiSettings settings = binder.bind("crm.ai", Bindable.ofInstance(new AiSettings())).get();

		assertAll( //
				() -> assertEquals("http://localhost:11434/v1", settings.getUrl()), //
				() -> assertEquals("gemma4:12b-it-q4_K_M", settings.getModel()), //
				() -> assertEquals(Duration.ofSeconds(120), settings.getResponseTimeout()), //
				() -> assertEquals("none", settings.getReasoningEffort()), //
				() -> assertEquals(0.5, settings.getTemperature()), //
				() -> assertEquals(1024, settings.getMaxTokens()), //
				() -> assertEquals(Duration.ofSeconds(1), settings.getActionDelay()));
	}

	// AI-11
	@Test
	void testGivenInstructionsFile_whenGetInstructions_thenTheyAreTheTextOfTheFile() {
		Map<String, String> properties = Map.of("crm.ai.instructions-file", "classpath:ai/instructions.txt");
		Binder binder = new Binder(new MapConfigurationPropertySource(properties));
		AiSettings settings = binder.bind("crm.ai", Bindable.ofInstance(new AiSettings())).get();

		String instructions = settings.getInstructions();

		assertTrue(instructions.startsWith("You are an AI player of a card game."));
	}
}
