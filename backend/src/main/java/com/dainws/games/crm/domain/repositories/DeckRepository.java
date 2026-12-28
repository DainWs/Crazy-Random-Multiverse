package com.dainws.games.crm.domain.repositories;

import java.util.List;

import com.dainws.games.crm.domain.core.dealer.DeckCode;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotFoundException;

public interface DeckRepository {
	void save(UploadedDeck deck);

	void delete(DeckCode deckCode);

	UploadedDeck find(DeckCode deckCode) throws NotFoundException;

	List<UploadedDeck> findAll();
}
