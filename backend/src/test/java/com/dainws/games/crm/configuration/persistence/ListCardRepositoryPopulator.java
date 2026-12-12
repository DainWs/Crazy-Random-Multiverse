package com.dainws.games.crm.configuration.persistence;

import java.util.List;

import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;

public class ListCardRepositoryPopulator extends AbstractCardRepositoryPopulator<MemoryCardRepository> {
	private final List<Card> cards;

	public ListCardRepositoryPopulator(List<Card> cards) {
		this.cards = cards;
	}

	@Override
	protected void populate(MemoryCardRepository cardRepository) {
		this.cards.forEach(cardRepository::set);
	}
}
