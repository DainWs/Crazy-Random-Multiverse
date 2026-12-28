package com.dainws.games.crm.usecase.deck;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.InputStreamSource;
import org.springframework.util.unit.DataSize;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.PartyCode;
import com.dainws.games.crm.domain.RecordingUserClient;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.DeckExceptionCode;
import com.dainws.games.crm.domain.core.exception.ExceptionCode;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.PartyExceptionCode;
import com.dainws.games.crm.persistence.memory.MemoryDeckRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.usecase.PartyOwnerService;
import com.dainws.games.crm.usecase.deck.format.DeckFileBuilder;
import com.dainws.games.crm.usecase.deck.format.DeckReader;
import com.dainws.games.crm.usecase.deck.format.InvalidDeckException;
import com.dainws.games.crm.usecase.exception.DeckException;
import com.dainws.games.crm.usecase.exception.PartyException;

class DeckUsecaseTest {

	private static final byte[] DECK_FILE = new DeckFileBuilder().build();

	@TempDir
	Path folder;

	MemoryPartyRepository partyRepository;
	RecordingUserClient userClient;
	DeckUsecase usecase;
	User owner;
	User member;
	Party party;
	PartyCode partyCode;

	@BeforeEach
	void beforeEach() throws NotAllowedException {
		this.owner = new User("user-1", "Owner", UserPlatform.WEB);
		this.member = new User("user-2", "Member", UserPlatform.WEB);
		this.party = new PartyBuilder().withOwner(this.owner).build();
		this.party.add(this.member);
		this.partyCode = this.party.getCode();
		this.partyRepository = new MemoryPartyRepository();
		this.partyRepository.save(this.party);
		this.userClient = new RecordingUserClient();

		DeckStorage storage = new DeckStorage();
		storage.setFolder(this.folder);
		storage.setLimit(DataSize.ofMegabytes(1));
		DeckReader reader = new DeckReader();
		reader.setMaxSize(DataSize.ofMegabytes(1));
		DeckService service = new DeckService(new MemoryDeckRepository(), this.partyRepository, storage);
		service.setClock(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
		PartyOwnerService partyOwnerService = new PartyOwnerService(this.partyRepository, null);
		this.usecase = new DeckUsecase(partyOwnerService, service, new DeckLoader(reader, storage));
		this.usecase.setUserClient(this.userClient);
	}

	// UPLOAD-1
	@Test
	void testGivenRightDeck_whenUpload_thenThePartyPlaysWithIt() throws Exception {
		UploadedDeck deck = this.upload(this.owner);

		assertSame(deck, this.party.getDeck());
	}

	// UPLOAD-4
	@Test
	void testGivenRightDeck_whenUpload_thenEveryMemberReceivesTheParty() throws Exception {
		this.upload(this.owner);

		assertEquals(List.of(this.owner, this.member), this.userClient.getRecipients());
	}

	// UPLOAD-3, scenario "A deck with a wrong card"
	@Test
	void testGivenDeckWithoutAnImage_whenUpload_thenThePartyKeepsTheDeckItHad() {
		Deck previousDeck = this.party.getDeck();
		byte[] wrongDeck = new DeckFileBuilder().withoutFile("images/2").build();

		assertThrows(InvalidDeckException.class,
				() -> this.usecase.upload(this.owner, this.partyCode, () -> new ByteArrayInputStream(wrongDeck)));

		assertSame(previousDeck, this.party.getDeck());
	}

	// UPLOAD-3, DECK-4
	@Test
	void testGivenDeckWhoseOnlyLeaderCannotBeDealt_whenUpload_thenCodeIsDeckWithoutLeader() {
		DeckFileBuilder file = new DeckFileBuilder();
		file.getLeader().put("abilityText", "Flies");
		byte[] deckWithoutLeader = file.build();

		NotAllowedException exception = assertThrows(NotAllowedException.class,
				() -> this.usecase.upload(this.owner, this.partyCode, () -> new ByteArrayInputStream(deckWithoutLeader)));

		assertEquals(PartyExceptionCode.DECK_WITHOUT_LEADER, exception.getCode());
	}

	// UPLOAD-1
	@Test
	void testGivenUserWhoIsNotTheOwner_whenUpload_thenTheFileIsNotReceived() {
		InputStreamSource neverOpened = () -> {
			throw new IOException("The file has been received");
		};

		assertThrows(PartyException.class, () -> this.usecase.upload(this.member, this.partyCode, neverOpened));
	}

	// UPLOAD-1
	@Test
	void testGivenLockedParty_whenUpload_thenTheFileIsNotReceived() {
		this.party.setCurrentGame(new GameCode());
		InputStreamSource neverOpened = () -> {
			throw new IOException("The file has been received");
		};

		assertThrows(NotAllowedException.class, () -> this.usecase.upload(this.owner, this.partyCode, neverOpened));
	}

	// UPLOAD-3
	@Test
	void testGivenPartyLockedWhileTheFileIsReceived_whenUpload_thenCodeIsPartyLocked() {
		InputStreamSource file = this.fileThatWhenReceived(() -> this.party.setCurrentGame(new GameCode()));

		NotAllowedException exception = assertThrows(NotAllowedException.class,
				() -> this.usecase.upload(this.owner, this.partyCode, file));

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// UPLOAD-3
	@Test
	void testGivenPartyLockedWhileTheFileIsReceived_whenUpload_thenItsFilesAreDeleted() {
		InputStreamSource file = this.fileThatWhenReceived(() -> this.party.setCurrentGame(new GameCode()));

		assertThrows(NotAllowedException.class, () -> this.usecase.upload(this.owner, this.partyCode, file));

		assertEquals(0, this.countKeptDecks());
	}

	// UPLOAD-3
	@Test
	void testGivenPartyRemovedWhileTheFileIsReceived_whenUpload_thenCodeIsPartyNotFound() {
		InputStreamSource file = this.fileThatWhenReceived(() -> this.partyRepository.delete(this.partyCode));

		PartyException exception = assertThrows(PartyException.class,
				() -> this.usecase.upload(this.owner, this.partyCode, file));

		assertEquals("exception.party.not_found", exception.getCodeValue());
	}

	// UPLOAD-3
	@Test
	void testGivenPartyRemovedWhileTheFileIsReceived_whenUpload_thenItsFilesAreDeleted() {
		InputStreamSource file = this.fileThatWhenReceived(() -> this.partyRepository.delete(this.partyCode));

		assertThrows(PartyException.class, () -> this.usecase.upload(this.owner, this.partyCode, file));

		assertEquals(0, this.countKeptDecks());
	}

	// CON-35
	@Test
	void testGivenOwnerWhoLeavesWhileTheFileIsReceived_whenUpload_thenCodeIsUserIsNotPartyOwner() {
		InputStreamSource file = this.fileThatWhenReceived(() -> this.party.removeWhenUnlocked(this.owner.getCode()));

		PartyException exception = assertThrows(PartyException.class,
				() -> this.usecase.upload(this.owner, this.partyCode, file));

		assertEquals("exception.party.user_is_not_party_owner", exception.getCodeValue());
	}

	// UPLOAD-3
	@Test
	void testGivenUploadInProgress_whenTheSameUserUploads_thenCodeIsUploadInProgress() throws Exception {
		Set<ExceptionCode> rejections = new HashSet<>();
		InputStreamSource file = this.fileThatWhenReceived(() -> {
			DeckException exception = assertThrows(DeckException.class, () -> this.upload(this.owner));
			rejections.add(exception.getCode());
		});

		this.usecase.upload(this.owner, this.partyCode, file);

		assertEquals(Set.of(DeckExceptionCode.UPLOAD_IN_PROGRESS), rejections);
	}

	// UPLOAD-3
	@Test
	void testGivenRejectedUpload_whenTheSameUserUploadsAgain_thenItIsAccepted() {
		assertThrows(InvalidDeckException.class,
				() -> this.usecase.upload(this.owner, this.partyCode, () -> new ByteArrayInputStream(new byte[0])));

		assertDoesNotThrow(() -> this.upload(this.owner));
	}

	// UPLOAD-2
	@Test
	void testGivenParty_whenChooseServerDeck_thenEveryMemberReceivesTheParty() throws Exception {
		this.usecase.chooseServerDeck(this.owner, this.partyCode);

		assertEquals(List.of(this.owner, this.member), this.userClient.getRecipients());
	}

	// UPLOAD-5, scenario "The same deck in another party"
	@Test
	void testGivenDeckOfAnotherParty_whenChoose_thenThePartyPlaysWithIt() throws Exception {
		UploadedDeck deck = this.upload(this.owner);
		User newOwner = new User("user-3", "Owner", UserPlatform.WEB);
		Party newParty = new PartyBuilder().withOwner(newOwner).build();
		this.partyRepository.save(newParty);

		this.usecase.choose(newOwner, newParty.getCode(), deck.getCode());

		assertSame(deck, newParty.getDeck());
	}

	// UPLOAD-2
	@Test
	void testGivenUserWhoIsNotTheOwner_whenChoose_thenThePartyKeepsItsDeck() throws Exception {
		UploadedDeck deck = this.upload(this.owner);
		this.usecase.chooseServerDeck(this.owner, this.partyCode);
		Deck serverDeck = this.party.getDeck();

		assertThrows(PartyException.class, () -> this.usecase.choose(this.member, this.partyCode, deck.getCode()));

		assertSame(serverDeck, this.party.getDeck());
	}

	private UploadedDeck upload(User user) throws IOException, NotAllowedException {
		return this.usecase.upload(user, this.partyCode, () -> new ByteArrayInputStream(DECK_FILE));
	}

	private InputStreamSource fileThatWhenReceived(Runnable event) {
		return () -> {
			event.run();
			return new ByteArrayInputStream(DECK_FILE);
		};
	}

	private long countKeptDecks() {
		try (Stream<Path> decks = Files.list(this.folder)) {
			return decks.count();
		} catch (IOException exception) {
			throw new IllegalStateException(exception);
		}
	}
}
