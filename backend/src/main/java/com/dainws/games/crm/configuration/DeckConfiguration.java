package com.dainws.games.crm.configuration;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.usecase.deck.DeckLoader;
import com.dainws.games.crm.usecase.deck.format.DeckProblems;
import com.dainws.games.crm.usecase.deck.format.InvalidDeckException;

/** The server does not start when its own deck cannot be played (DECK-1, DECK-4). */
@Configuration(proxyBeanMethods = false)
public class DeckConfiguration {
	private final Logger logger;

	@Value("${crm.deck.server-file}")
	Resource serverFile;

	public DeckConfiguration() {
		this.logger = LoggerFactory.getLogger(getClass());
	}

	@Bean
	Deck serverDeck(DeckLoader deckLoader) throws IOException, NotAllowedException {
		try {
			return deckLoader.load(this.serverFile);
		} catch (InvalidDeckException exception) {
			DeckProblems problems = exception.getProblems();
			this.logger.error(problems.getMessage("The deck of the server has a problem:"));
			throw exception;
		} catch (NotAllowedException exception) {
			this.logger.error("The deck of the server is rejected: {}", exception.getCodeValue());
			throw exception;
		}
	}
}
