package com.dainws.games.crm.usecase.deck;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.Callable;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.PartyCode;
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
import com.dainws.games.crm.usecase.PartyService;
import com.dainws.games.crm.usecase.RivalThread;
import com.dainws.games.crm.usecase.deck.format.DeckFileBuilder;
import com.dainws.games.crm.usecase.deck.format.WebpImages;
import com.dainws.games.crm.usecase.exception.DeckException;
import com.dainws.games.crm.usecase.exception.PartyException;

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
		this.service = this.createService(this.deckRepository);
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
	void testGivenRemovedParty_whenGiveNewDeck_thenCodeIsPartyNotFound() {
		this.partyRepository.delete(this.party.getCode());

		PartyException exception = assertThrows(PartyException.class, () -> this.giveNewDeckTo(this.party));

		assertEquals("exception.party.not_found", exception.getCodeValue());
	}

	// UPLOAD-3, UPLOAD-6
	@Test
	void testGivenLockedPartyAndNoRoom_whenGiveNewDeck_thenTheUnusedDeckIsKept() throws Exception {
		UploadedDeck unused = this.giveNewDeckTo(this.party);
		this.giveNewDeckTo(this.party);
		this.party.setCurrentGame(new GameCode());

		assertThrows(NotAllowedException.class, () -> this.giveNewDeckTo(this.party));

		assertFalse(this.isRemoved(unused));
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
	@Timeout(10)
	void testGivenAnotherPartyThatNeedsRoom_whenGiveKeptDeck_thenTheChosenDeckIsNotRemoved() throws Exception {
		try (RivalThread rival = new RivalThread()) {
			Party rivalParty = this.createParty();
			this.service = this.createService(new MemoryDeckRepository() {
				// The deck is already found, but the party does not have it yet
				@Override
				public UploadedDeck find(DeckCode deckCode) {
					UploadedDeck found = super.find(deckCode);
					rival.act(() -> DeckServiceTest.this.giveNewDeckTo(rivalParty));
					return found;
				}
			});
			UploadedDeck unused = this.giveNewDeckTo(this.party);
			this.giveNewDeckTo(this.party);

			this.service.giveKeptDeck(this.party, unused.getCode());
			rival.finish();

			assertFalse(this.isRemoved(unused));
		}
	}

	// UPLOAD-3
	@Test
	@Timeout(10)
	void testGivenPartyThatLocksWhileRoomIsMade_whenGiveNewDeck_thenItLocksWithTheNewDeck() throws Exception {
		try (RivalThread rival = new RivalThread()) {
			this.giveNewDeckTo(this.party);
			this.giveNewDeckTo(this.party);
			this.actWhileRoomIsMade(rival, () -> this.lock(this.party));

			UploadedDeck deck = this.giveNewDeckTo(this.party);
			rival.finish();

			assertSame(deck, this.party.getDeck());
		}
	}

	// UPLOAD-3
	@Test
	@Timeout(10)
	void testGivenPartyThatIsRemovedWhileRoomIsMade_whenGiveNewDeck_thenItIsRemovedWithoutDeck() throws Exception {
		try (RivalThread rival = new RivalThread()) {
			this.giveNewDeckTo(this.party);
			this.giveNewDeckTo(this.party);
			this.actWhileRoomIsMade(rival, () -> this.remove(this.party));

			this.giveNewDeckTo(this.party);
			rival.finish();

			assertTrue(this.party.getUploadedDeck().isEmpty());
		}
	}

	/** The party is already checked, and the server looks for the decks that nobody uses. */
	private void actWhileRoomIsMade(RivalThread rival, Callable<?> task) {
		this.partyRepository = new MemoryPartyRepository() {
			@Override
			public List<Party> findAll() {
				rival.act(task);
				return super.findAll();
			}
		};
		this.partyRepository.save(this.party);
		this.service = this.createService(this.deckRepository);
	}

	private GameCode lock(Party partyToLock) {
		GameCode gameCode = new GameCode();
		partyToLock.setCurrentGame(gameCode);
		return gameCode;
	}

	private PartyCode remove(Party partyToRemove) {
		PartyService partyService = new PartyService(this.partyRepository);
		partyService.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
		partyService.leaveParty(partyToRemove.getCode(), partyToRemove.getOwner());
		return partyToRemove.getCode();
	}

	private DeckService createService(MemoryDeckRepository decks) {
		DeckService newService = new DeckService(decks, this.partyRepository, this.storage);
		newService.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
		return newService;
	}

	private UploadedDeck giveNewDeckTo(Party receiver) throws IOException, NotAllowedException {
		UploadedDeck deck = new UploadedDeckBuilder().build();
		this.storage.store(deck, new ByteArrayInputStream(new DeckFileBuilder().build()));
		this.service.giveNewDeck(receiver, deck);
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
