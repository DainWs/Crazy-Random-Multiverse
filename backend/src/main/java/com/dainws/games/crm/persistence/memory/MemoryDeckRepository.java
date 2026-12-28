package com.dainws.games.crm.persistence.memory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.DeckCode;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.repositories.DeckRepository;

public class MemoryDeckRepository implements DeckRepository {
	private final Map<DeckCode, Deck> decks;

	public MemoryDeckRepository() {
		this.decks = new ConcurrentHashMap<>();
	}

	@Override
	public void save(Deck deck) {
		this.decks.put(deck.getCode(), deck);
	}

	@Override
	public void delete(DeckCode deckCode) {
		this.decks.remove(deckCode);
	}

	@Override
	public Deck find(DeckCode deckCode) throws NotFoundException {
		Deck deck = this.decks.get(deckCode);
		if (deck == null) {
			throw NotFoundException.deckNotFound();
		}

		return deck;
	}

	@Override
	public List<Deck> findAll() {
		return List.copyOf(this.decks.values());
	}
}
