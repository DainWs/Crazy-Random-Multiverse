package com.dainws.games.crm.persistence.memory;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.springframework.util.unit.DataSize;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.PartyCode;
import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.usecase.RivalThread;
import com.dainws.games.crm.usecase.deck.DeckService;
import com.dainws.games.crm.usecase.deck.DeckStorage;

/** Another thread gives an uploaded deck to a party just before the party is deleted. */
public class DeckArrivingPartyRepository extends MemoryPartyRepository {
	private final RivalThread rival;
	private final DeckService deckService;

	public DeckArrivingPartyRepository(RivalThread rival) {
		DeckStorage storage = new DeckStorage();
		storage.setLimit(DataSize.ofMegabytes(1));

		this.rival = rival;
		this.deckService = new DeckService(new MemoryDeckRepository(), this, storage);
		this.deckService.setClock(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
	}

	@Override
	public void delete(PartyCode partyCode) {
		Party party = this.find(partyCode);
		this.rival.act(() -> this.giveNewDeckTo(party));
		super.delete(partyCode);
	}

	private UploadedDeck giveNewDeckTo(Party party) throws NotAllowedException {
		UploadedDeck deck = new UploadedDeckBuilder().build();
		this.deckService.giveNewDeck(party, deck);
		return deck;
	}
}
