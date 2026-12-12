package com.dainws.games.crm.configuration.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.repositories.CardRepository;

public abstract class AbstractCardRepositoryPopulator<T extends CardRepository & Deck> {
	private final Logger logger;

	protected AbstractCardRepositoryPopulator() {
		this.logger = LoggerFactory.getLogger(getClass());
	}

	/** DECK-4: the server does not start with a deck without leaders. */
	public final void load(T cardRepository) {
		this.populate(cardRepository);

		if (cardRepository.drawLeader().isEmpty()) {
			this.logger.error("The loaded deck has no leader, so no game could start");
			throw new IllegalStateException("The loaded deck has no leader");
		}
	}

	protected abstract void populate(T cardRepository);
}
