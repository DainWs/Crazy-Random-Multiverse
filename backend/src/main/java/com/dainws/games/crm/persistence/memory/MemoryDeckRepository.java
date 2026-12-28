package com.dainws.games.crm.persistence.memory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dainws.games.crm.domain.core.dealer.DeckCode;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.repositories.DeckRepository;

public class MemoryDeckRepository implements DeckRepository {
	private final Map<DeckCode, UploadedDeck> decks;

	public MemoryDeckRepository() {
		this.decks = new ConcurrentHashMap<>();
	}

	@Override
	public void save(UploadedDeck deck) {
		this.decks.put(deck.getCode(), deck);
	}

	@Override
	public void delete(DeckCode deckCode) {
		this.decks.remove(deckCode);
	}

	@Override
	public UploadedDeck find(DeckCode deckCode) throws NotFoundException {
		UploadedDeck deck = this.decks.get(deckCode);
		if (deck == null) {
			throw NotFoundException.deckNotFound();
		}

		return deck;
	}

	@Override
	public List<UploadedDeck> findAll() {
		return List.copyOf(this.decks.values());
	}
}
