package com.dainws.games.crm.controller;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import com.dainws.games.crm.configuration.DeckConfiguration;
import com.dainws.games.crm.configuration.PersistenceConfiguration;
import com.dainws.games.crm.configuration.SecurityConfiguration;
import com.dainws.games.crm.domain.RecordingUserClient;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.repositories.PartyRepository;
import com.dainws.games.crm.usecase.PartyOwnerService;
import com.dainws.games.crm.usecase.deck.DeckLoader;
import com.dainws.games.crm.usecase.deck.DeckService;
import com.dainws.games.crm.usecase.deck.DeckStorage;
import com.dainws.games.crm.usecase.deck.DeckUsecase;
import com.dainws.games.crm.usecase.deck.format.DeckReader;

/** The real web server with only what opens and uploads a deck: the whole application would open the port of the sockets. */
@Configuration
@EnableAutoConfiguration
@Import({ PersistenceConfiguration.class, SecurityConfiguration.class, DeckConfiguration.class, WebDeckController.class,
		RestExceptionAdvice.class, DeckUsecase.class, DeckService.class, DeckLoader.class, DeckStorage.class, DeckReader.class })
public class DeckUploadTestConfiguration {

	@Bean
	User userSession() {
		return new User("user-1", "Owner", UserPlatform.WEB);
	}

	@Bean
	RecordingUserClient userClient() {
		return new RecordingUserClient();
	}

	@Bean
	PartyOwnerService partyOwnerService(PartyRepository partyRepository) {
		return new PartyOwnerService(partyRepository, null);
	}

	@Bean
	Clock clock() {
		return Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
	}
}
