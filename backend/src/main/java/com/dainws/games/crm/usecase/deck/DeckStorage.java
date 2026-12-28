package com.dainws.games.crm.usecase.deck;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;
import org.springframework.util.unit.DataSize;

import com.dainws.games.crm.domain.core.dealer.DeckCode;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.usecase.deck.format.DeckImages;

import jakarta.annotation.PostConstruct;

/** The images of the uploaded decks, in a folder of the server that lasts until it restarts (UPLOAD-5, UPLOAD-8). */
@Component
public class DeckStorage {
	private static final String FOLDER_PREFIX = "deck-";
	/** Only the folders that this class creates, because the configured one could have files of somebody else. */
	private static final String FOLDER_PATTERN = FOLDER_PREFIX + "????????-????-????-????-????????????";

	private final Logger logger;
	private final Map<DeckCode, DeckImages> imagesByDeck;

	@Value("${crm.deck.folder}")
	private Path folder;

	@Value("${crm.deck.storage-limit}")
	private DataSize limit;

	public DeckStorage() {
		this.logger = LoggerFactory.getLogger(getClass());
		this.imagesByDeck = new ConcurrentHashMap<>();
	}

	@PostConstruct
	public void deleteDecksOfPreviousRun() throws IOException {
		Files.createDirectories(this.folder);

		try (DirectoryStream<Path> oldFolders = Files.newDirectoryStream(this.folder, FOLDER_PATTERN)) {
			for (Path oldFolder : oldFolders) {
				this.delete(oldFolder);
			}
		}
	}

	/** Takes out of the file the images of the cards that the deck deals, the only ones that somebody can ask for. */
	public void store(UploadedDeck deck, InputStream file) throws IOException {
		// The name is not the code of the deck, which is a secret
		Path deckFolder = this.folder.resolve(FOLDER_PREFIX + UUID.randomUUID());
		Files.createDirectories(deckFolder);

		DeckImages images = new DeckImages(deckFolder);
		this.imagesByDeck.put(deck.getCode(), images);
		try {
			images.unpack(file, deck.findAll());
		} catch (IOException | RuntimeException exception) {
			this.remove(deck.getCode());
			throw exception;
		}
	}

	public void remove(DeckCode deckCode) {
		DeckImages images = this.imagesByDeck.remove(deckCode);
		if (images != null) {
			this.delete(images.getFolder());
		}
	}

	private void delete(Path deckFolder) {
		try {
			FileSystemUtils.deleteRecursively(deckFolder);
		} catch (IOException exception) {
			// A file that is being sent cannot be deleted in Windows: the next start deletes what is left
			this.logger.warn("The folder {} of an uploaded deck could not be deleted", deckFolder, exception);
		}
	}

	public boolean isOverLimit() {
		long usedBytes = this.imagesByDeck.values().stream() //
				.mapToLong(DeckImages::getBytes) //
				.sum();
		return usedBytes > this.limit.toBytes();
	}

	public Optional<Path> findImage(DeckCode deckCode, long cardCode) {
		DeckImages images = this.imagesByDeck.get(deckCode);
		if (images == null) {
			return Optional.empty();
		}

		return images.find(cardCode);
	}

	public void setFolder(Path folder) {
		this.folder = folder;
	}

	public void setLimit(DataSize limit) {
		this.limit = limit;
	}
}
