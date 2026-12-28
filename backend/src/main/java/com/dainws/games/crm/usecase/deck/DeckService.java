package com.dainws.games.crm.usecase.deck;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.core.dealer.DeckCode;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.repositories.DeckRepository;
import com.dainws.games.crm.domain.repositories.PartyRepository;
import com.dainws.games.crm.usecase.exception.DeckException;
import com.dainws.games.crm.usecase.exception.PartyException;

/**
 * The decks that the server keeps and the parties that use them. Its methods are synchronized so that a deck is never
 * removed for being unused while a party is choosing it. The lock of a party is taken inside this one, never the other
 * way around.
 */
@Service
public class DeckService {
	private final Logger logger;
	private final DeckRepository deckRepository;
	private final PartyRepository partyRepository;
	private final DeckStorage storage;
	private Clock clock;

	public DeckService(DeckRepository deckRepository, PartyRepository partyRepository, DeckStorage storage) {
		this.deckRepository = deckRepository;
		this.partyRepository = partyRepository;
		this.storage = storage;
		this.clock = Clock.systemUTC();

		this.logger = LoggerFactory.getLogger(getClass());
	}

	/** The files of the deck are already in the storage, so they count for its limit. */
	public synchronized void giveNewDeck(Party party, UploadedDeck deck) throws NotAllowedException {
		// UPLOAD-3: the party cannot lock nor be removed between its check and its new deck
		synchronized (party) {
			this.ensureCanHaveDeck(party);
			this.makeRoom();
			party.changeDeck(deck, this.clock.instant());
		}

		this.deckRepository.save(deck);
	}

	private void ensureCanHaveDeck(Party party) throws NotAllowedException {
		if (!this.partyRepository.has(party.getCode())) {
			throw PartyException.partyNotFound();
		}

		party.ensureUnlocked();
	}

	/** UPLOAD-6 */
	private void makeRoom() {
		while (this.storage.isOverLimit()) {
			this.removeLongestUnused();
		}
	}

	private void removeLongestUnused() {
		List<Party> parties = this.partyRepository.findAll();
		UploadedDeck deck = this.deckRepository.findAll().stream() //
				.filter(Predicate.not(keptDeck -> this.isUsed(keptDeck, parties))) //
				.min(Comparator.comparing(UploadedDeck::getUnusedSince)) //
				.orElseThrow(DeckException::storageFull);

		this.deckRepository.delete(deck.getCode());
		this.storage.remove(deck.getCode());
		this.logger.info("Removed an uploaded deck that no party uses since {}", deck.getUnusedSince());
	}

	private boolean isUsed(UploadedDeck deck, List<Party> parties) {
		return parties.stream() //
				.anyMatch(party -> party.usesDeck(deck));
	}

	public synchronized void giveKeptDeck(Party party, DeckCode deckCode) throws NotAllowedException {
		UploadedDeck deck = this.deckRepository.find(deckCode);
		party.changeDeck(deck, this.clock.instant());
	}

	public synchronized void giveServerDeck(Party party) throws NotAllowedException {
		party.useServerDeck(this.clock.instant());
	}

	@Autowired
	public void setClock(Clock clock) {
		this.clock = clock;
	}
}
