package com.dainws.games.crm.usecase.deck;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.DeckCode;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.DeckExceptionCode;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.exception.PartyExceptionCode;
import com.dainws.games.crm.persistence.memory.MemoryDeckRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.usecase.deck.format.DeckFileBuilder;
import com.dainws.games.crm.usecase.deck.format.WebpImages;
import com.dainws.games.crm.usecase.exception.DeckException;

class DeckServiceTest {

	private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
	private static final int KEPT_DECKS = 2;

	@TempDir
	Path folder;

	MemoryDeckRepository deckRepository;
	MemoryPartyRepository partyRepository;
	DeckStorage storage;
	DeckService service;
	Party party;

	@BeforeEach
	void beforeEach() {
		this.storage = new DeckStorage();
		this.storage.setFolder(this.folder);
		// Each deck of these tests has one image
		this.storage.setLimit(DataSize.ofBytes(KEPT_DECKS * WebpImages.illustration().length));
		this.deckRepository = new MemoryDeckRepository();
		this.partyRepository = new MemoryPartyRepository();
		this.service = new DeckService(this.deckRepository, this.partyRepository, this.storage);
		this.service.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
		this.party = this.createParty();
	}

	// UPLOAD-1
	@Test
	void testGivenNewDeck_whenGiveNewDeck_thenThePartyPlaysWithIt() throws Exception {
		UploadedDeck deck = this.giveNewDeckTo(this.party);

		assertSame(deck, this.party.getDeck());
	}

	// UPLOAD-5
	@Test
	void testGivenDeckOfAnotherParty_whenGiveKeptDeck_thenThePartyPlaysWithIt() throws Exception {
		UploadedDeck deck = this.giveNewDeckTo(this.createParty());

		this.service.giveKeptDeck(this.party, DeckCode.from(deck.getCode().text()));

		assertSame(deck, this.party.getDeck());
	}

	// UPLOAD-7
	@Test
	void testGivenUnknownCode_whenGiveKeptDeck_thenThePartyKeepsItsDeck() throws Exception {
		UploadedDeck deck = this.giveNewDeckTo(this.party);

		assertThrows(NotFoundException.class, () -> this.service.giveKeptDeck(this.party, DeckCode.random()));

		assertSame(deck, this.party.getDeck());
	}

	// UPLOAD-2
	@Test
	void testGivenPartyWithUploadedDeck_whenGiveServerDeck_thenItPlaysWithTheOneOfTheServer() throws Exception {
		Deck serverDeck = this.party.getDeck();
		this.giveNewDeckTo(this.party);

		this.service.giveServerDeck(this.party);

		assertSame(serverDeck, this.party.getDeck());
	}

	// UPLOAD-3
	@Test
	void testGivenLockedParty_whenGiveNewDeck_thenCodeIsPartyLocked() {
		this.party.setCurrentGame(new GameCode());

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.giveNewDeckTo(this.party));

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// UPLOAD-3
	@Test
	void testGivenLockedParty_whenGiveNewDeck_thenItsFilesAreRemoved() throws IOException {
		this.party.setCurrentGame(new GameCode());
		UploadedDeck deck = this.storeDeck();

		assertThrows(NotAllowedException.class, () -> this.service.giveNewDeck(this.party, deck));

		assertTrue(this.isRemoved(deck));
	}

	// UPLOAD-6
	@Test
	void testGivenRoomForTheNewDeck_whenGiveNewDeck_thenTheUnusedOneIsKept() throws Exception {
		UploadedDeck unused = this.giveNewDeckTo(this.party);

		this.giveNewDeckTo(this.party);

		assertSame(unused, this.deckRepository.find(unused.getCode()));
	}

	// UPLOAD-6
	@Test
	void testGivenNoRoomForTheNewDeck_whenGiveNewDeck_thenTheLongestUnusedIsRemoved() throws Exception {
		UploadedDeck lately = this.giveNewDeckTo(this.party);
		UploadedDeck longAgo = this.giveNewDeckTo(this.party);
		this.service.giveServerDeck(this.party);
		lately.setUnusedSince(NOW.minusSeconds(1));
		longAgo.setUnusedSince(NOW.minusSeconds(2));

		UploadedDeck newDeck = this.giveNewDeckTo(this.party);

		assertEquals(List.of(false, true, false), //
				List.of(this.isRemoved(lately), this.isRemoved(longAgo), this.isRemoved(newDeck)));
	}

	// UPLOAD-6
	@Test
	void testGivenUsedDeckOlderThanAnUnusedOne_whenGiveNewDeck_thenTheUsedOneIsKept() throws Exception {
		UploadedDeck used = this.giveNewDeckTo(this.createParty());
		this.giveNewDeckTo(this.party);

		this.service.giveServerDeck(this.party);
		this.giveNewDeckTo(this.party);

		assertSame(used, this.deckRepository.find(used.getCode()));
	}

	// UPLOAD-6
	@Test
	void testGivenEveryDeckInUseAndNoRoom_whenGiveNewDeck_thenCodeIsStorageFull() throws Exception {
		this.giveNewDeckTo(this.createParty());
		this.giveNewDeckTo(this.createParty());

		DeckException exception = assertThrows(DeckException.class, () -> this.giveNewDeckTo(this.party));

		assertEquals(DeckExceptionCode.STORAGE_FULL, exception.getCode());
	}

	// UPLOAD-6
	@Test
	void testGivenEveryDeckInUseAndNoRoom_whenGiveNewDeck_thenThePartyKeepsItsDeck() throws Exception {
		UploadedDeck deck = this.giveNewDeckTo(this.party);
		this.giveNewDeckTo(this.createParty());

		assertThrows(DeckException.class, () -> this.giveNewDeckTo(this.party));

		assertSame(deck, this.party.getDeck());
	}

	// UPLOAD-6
	@Test
	@Timeout(30)
	void testGivenDeckChosenWhileOthersNeedRoom_whenEveryoneEnds_thenNoPartyHasARemovedDeck() throws Exception {
		int rounds = 200;
		UploadedDeck disputed = this.giveNewDeckTo(this.party);
		this.service.giveServerDeck(this.party);
		Party uploader = this.createParty();
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService executor = Executors.newFixedThreadPool(2);

		Future<Integer> brokenChoices = executor.submit(() -> {
			start.await();
			return this.countChoicesOfRemovedDeck(disputed, rounds);
		});
		Future<?> uploads = executor.submit(() -> {
			start.await();
			this.giveNewDecks(uploader, KEPT_DECKS + 1);
			return null;
		});
		start.countDown();
		uploads.get();
		executor.shutdown();
		executor.awaitTermination(30, TimeUnit.SECONDS);

		assertEquals(0, brokenChoices.get());
	}

	private int countChoicesOfRemovedDeck(UploadedDeck deck, int rounds) throws NotAllowedException {
		List<UploadedDeck> removed = new ArrayList<>();
		for (int i = 0; i < rounds; i++) {
			this.choose(deck);
			this.party.getUploadedDeck().filter(this::isRemoved).ifPresent(removed::add);
			this.service.giveServerDeck(this.party);
		}

		return removed.size();
	}

	private void choose(UploadedDeck deck) throws NotAllowedException {
		try {
			this.service.giveKeptDeck(this.party, deck.getCode());
		} catch (NotFoundException exception) {
			// It was removed before the party chose it, which is right
			this.service.giveServerDeck(this.party);
		}
	}

	private void giveNewDecks(Party uploader, int amount) throws Exception {
		for (int i = 0; i < amount; i++) {
			this.giveNewDeckTo(uploader);
		}
	}

	private UploadedDeck giveNewDeckTo(Party receiver) throws IOException, NotAllowedException {
		UploadedDeck deck = this.storeDeck();
		this.service.giveNewDeck(receiver, deck);
		return deck;
	}

	private UploadedDeck storeDeck() throws IOException {
		UploadedDeck deck = new UploadedDeckBuilder().build();
		this.storage.store(deck, new ByteArrayInputStream(new DeckFileBuilder().build()));
		return deck;
	}

	private boolean isRemoved(UploadedDeck deck) {
		return this.storage.findImage(deck.getCode(), DeckFileBuilder.LEADER_CODE).isEmpty();
	}

	private Party createParty() {
		Party newParty = new PartyBuilder().build();
		this.partyRepository.save(newParty);
		return newParty;
	}
}
