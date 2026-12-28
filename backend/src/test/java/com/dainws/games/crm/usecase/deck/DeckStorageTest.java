package com.dainws.games.crm.usecase.deck;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.usecase.deck.format.DeckFileBuilder;
import com.dainws.games.crm.usecase.deck.format.WebpImages;

class DeckStorageTest {

	private static final long IMAGE_BYTES = WebpImages.illustration().length;
	private static final String FOLDER_OF_PREVIOUS_RUN = "deck-3f0c1f0e-8a55-4b6c-9d0e-0123456789ab";

	@TempDir
	Path folder;

	DeckStorage storage;
	UploadedDeck deck;
	byte[] file;

	@BeforeEach
	void beforeEach() {
		this.storage = new DeckStorage();
		this.storage.setFolder(this.folder);
		this.storage.setLimit(DataSize.ofBytes(2 * IMAGE_BYTES));
		// The file has another card, the warrior 2, that the deck does not deal
		this.deck = new UploadedDeckBuilder() //
				.withCard(Equipment.builder().withCode(DeckFileBuilder.EQUIPMENT_CODE).build()) //
				.build();
		this.file = new DeckFileBuilder().build();
	}

	// UPLOAD-8
	@Test
	void testGivenStoredDeck_whenFindImage_thenItHasTheContentOfTheFile() throws IOException {
		this.store(this.deck);

		Path image = this.storage.findImage(this.deck.getCode(), DeckFileBuilder.LEADER_CODE).orElseThrow();

		assertArrayEquals(WebpImages.illustration(), Files.readAllBytes(image));
	}

	// UPLOAD-9
	@Test
	void testGivenCardThatIsNotDealt_whenFindImage_thenThereIsNone() throws IOException {
		this.store(this.deck);

		assertTrue(this.storage.findImage(this.deck.getCode(), DeckFileBuilder.WARRIOR_CODE).isEmpty());
	}

	// UPLOAD-8
	@Test
	void testGivenAnotherDeck_whenFindImage_thenThereIsNone() throws IOException {
		this.store(this.deck);
		UploadedDeck anotherDeck = new UploadedDeckBuilder().build();

		assertTrue(this.storage.findImage(anotherDeck.getCode(), DeckFileBuilder.LEADER_CODE).isEmpty());
	}

	// UPLOAD-5
	@Test
	void testGivenStoredDeck_whenFindImage_thenItsPathDoesNotHaveTheSecretCode() throws IOException {
		this.store(this.deck);

		Path image = this.storage.findImage(this.deck.getCode(), DeckFileBuilder.LEADER_CODE).orElseThrow();

		assertFalse(image.toString().contains(this.deck.getCode().text()));
	}

	// UPLOAD-6
	@Test
	void testGivenStoredDeck_whenRemove_thenNothingOfItIsLeft() throws IOException {
		this.store(this.deck);

		this.storage.remove(this.deck.getCode());

		assertEquals(List.of(), this.listFolder());
	}

	// UPLOAD-3
	@Test
	void testGivenFileThatFailsWhileItIsUnpacked_whenStore_thenNothingOfItIsLeft() {
		byte[] cutFile = Arrays.copyOf(this.file, this.file.length / 2);

		assertThrows(IOException.class, () -> this.storage.store(this.deck, new ByteArrayInputStream(cutFile)));

		assertEquals(List.of(), this.listFolder());
	}

	// UPLOAD-6
	@Test
	void testGivenDecksThatTakeTheLimit_whenIsOverLimit_thenReturnFalse() throws IOException {
		this.store(this.deck);

		assertFalse(this.storage.isOverLimit());
	}

	// UPLOAD-6
	@Test
	void testGivenDecksThatTakeMoreThanTheLimit_whenIsOverLimit_thenReturnTrue() throws IOException {
		this.store(this.deck);
		this.store(new UploadedDeckBuilder().build());

		assertTrue(this.storage.isOverLimit());
	}

	// UPLOAD-8
	@Test
	void testGivenDeckOfAPreviousRun_whenDeleteDecksOfPreviousRun_thenItIsDeleted() throws IOException {
		Path oldFolder = Files.createDirectory(this.folder.resolve(FOLDER_OF_PREVIOUS_RUN));
		Files.write(oldFolder.resolve("1"), WebpImages.illustration());

		this.storage.deleteDecksOfPreviousRun();

		assertEquals(List.of(), this.listFolder());
	}

	// UPLOAD-8
	@Test
	void testGivenFilesOfSomebodyElse_whenDeleteDecksOfPreviousRun_thenTheyAreKept() throws IOException {
		Path otherFolder = Files.createDirectory(this.folder.resolve("deck-photos"));
		Path otherFile = Files.write(this.folder.resolve("notes.txt"), new byte[1]);

		this.storage.deleteDecksOfPreviousRun();

		assertEquals(List.of(otherFolder, otherFile), this.listFolder());
	}

	// UPLOAD-8
	@Test
	void testGivenFolderThatDoesNotExist_whenDeleteDecksOfPreviousRun_thenItIsCreated() throws IOException {
		Path newFolder = this.folder.resolve("new");
		this.storage.setFolder(newFolder);

		this.storage.deleteDecksOfPreviousRun();

		assertTrue(Files.isDirectory(newFolder));
	}

	private void store(UploadedDeck uploadedDeck) throws IOException {
		this.storage.store(uploadedDeck, new ByteArrayInputStream(this.file));
	}

	private List<Path> listFolder() {
		try (Stream<Path> files = Files.list(this.folder)) {
			return files.sorted().toList();
		} catch (IOException exception) {
			throw new IllegalStateException(exception);
		}
	}
}
