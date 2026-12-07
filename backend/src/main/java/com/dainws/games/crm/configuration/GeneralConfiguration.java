package com.dainws.games.crm.configuration;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.random.RandomGenerator;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.SimpleApplicationEventMulticaster;

import com.dainws.games.crm.controller.events.GameEventMulticaster;
import com.dainws.games.crm.domain.core.GameLifeCycle;
import com.dainws.games.crm.domain.core.GameMode;
import com.dainws.games.crm.domain.mode.GameModeFactory;
import com.dainws.games.crm.usecase.ai.AiSettings;

@Configuration
@EnableConfigurationProperties(AiSettings.class)
public class GeneralConfiguration {

	@Bean(name = "applicationEventMulticaster")
	SimpleApplicationEventMulticaster simpleApplicationEventMulticaster() {
		return new GameEventMulticaster(Executors.newCachedThreadPool());
	}

	@Bean("aiExecutor")
	ExecutorService aiExecutor() {
		return Executors.newCachedThreadPool();
	}

	@Bean("availableGameModes")
	List<GameMode> availableGameModes(List<GameModeFactory> gameModeFactories) {
		List<GameMode> availableGameModes = new ArrayList<>();
		for (GameModeFactory gameModeFactory : gameModeFactories) {
			availableGameModes.add(gameModeFactory.getMode());
		}

		return availableGameModes;
	}

	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

	@Bean
	RandomGenerator randomGenerator() {
		return RandomGenerator.getDefault();
	}

	@Bean
	GameLifeCycle gameLifeCycle() {
		return new GameLifeCycle();
	}
}
