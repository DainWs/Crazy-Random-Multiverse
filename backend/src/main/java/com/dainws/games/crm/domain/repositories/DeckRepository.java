package com.dainws.games.crm.domain.repositories;

import java.util.List;

import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.DeckCode;
import com.dainws.games.crm.domain.core.exception.NotFoundException;

public interface DeckRepository {
	void save(Deck deck);

	void delete(DeckCode deckCode);

	Deck find(DeckCode deckCode) throws NotFoundException;

	List<Deck> findAll();
}
