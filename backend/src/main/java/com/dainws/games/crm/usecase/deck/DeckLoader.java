package com.dainws.games.crm.usecase.deck;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Component;

import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.usecase.deck.format.DeckContent;
import com.dainws.games.crm.usecase.deck.format.DeckReader;

/** Turns the file of a deck into a deck that can be played, with its images in the storage. */
@Component
public class DeckLoader {
	private final DeckReader reader;
	private final DeckStorage storage;

	public DeckLoader(DeckReader reader, DeckStorage storage) {
		this.reader = reader;
		this.storage = storage;
	}

	public UploadedDeck load(InputStreamSource file) throws IOException, NotAllowedException {
		DeckContent content = this.read(file);
		UploadedDeck deck = UploadedDeck.from(content.getName(), content.getCards());

		try (InputStream input = this.open(file)) {
			this.storage.store(deck, input);
		}

		return deck;
	}

	private DeckContent read(InputStreamSource file) throws IOException {
		try (InputStream input = this.open(file)) {
			return this.reader.read(input);
		}
	}

	private InputStream open(InputStreamSource file) throws IOException {
		return new BufferedInputStream(file.getInputStream());
	}

	/** For a deck that nobody is going to play with. */
	public void discard(UploadedDeck deck) {
		this.storage.remove(deck.getCode());
	}
}
