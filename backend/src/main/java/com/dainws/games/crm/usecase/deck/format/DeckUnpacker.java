package com.dainws.games.crm.usecase.deck.format;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;

import com.dainws.games.crm.usecase.exception.DeckException;

/** Unpacks one deck in memory, counting what really comes out instead of trusting the sizes of the zip (FORMAT-2). */
class DeckUnpacker {
	private static final String JSON_NAME = "deck.json";
	private static final String SOUNDS_FOLDER = "sounds/";
	private static final int MAX_JSON_BYTES = 10 * 1024 * 1024;
	private static final int MAX_IMAGES = DeckImageKind.values().length * DeckFormat.MAX_CARDS;
	private static final int BUFFER_BYTES = 8192;

	private final long maxBytes;
	private final DeckPackage deckPackage;
	private final byte[] buffer;
	private long unpackedBytes;

	DeckUnpacker(long maxBytes) {
		this.maxBytes = maxBytes;
		this.deckPackage = new DeckPackage();
		this.buffer = new byte[BUFFER_BYTES];
	}

	DeckPackage unpack(InputStream content) throws IOException {
		// A name that is not in UTF-8 is not of the format, and with this charset it can always be read
		ZipInputStream zip = new ZipInputStream(content, StandardCharsets.ISO_8859_1);

		try {
			ZipEntry entry = this.nextEntry(zip);
			while (entry != null) {
				this.unpackEntry(zip, entry.getName());
				entry = this.nextEntry(zip);
			}
		} catch (ZipException | EOFException exception) {
			throw InvalidDeckException.unreadable(exception);
		}

		return this.deckPackage;
	}

	private ZipEntry nextEntry(ZipInputStream zip) throws IOException {
		try {
			return zip.getNextEntry();
		} catch (IllegalArgumentException exception) {
			// Java 17 rejects like this a name that says it is in UTF-8 and is not
			throw InvalidDeckException.unreadable(exception);
		}
	}

	private void unpackEntry(ZipInputStream zip, String fileName) throws IOException {
		Optional<DeckImageKind> imageKind = DeckImageKind.ofFile(fileName);

		if (fileName.equals(JSON_NAME) && this.deckPackage.getJson().isEmpty()) {
			this.unpackJson(zip);
		} else if (imageKind.isPresent() && this.canAddImage(fileName)) {
			this.unpackImage(zip, fileName, imageKind.get());
		} else if (fileName.startsWith(SOUNDS_FOLDER)) {
			this.discardContent(zip);
			this.deckPackage.addSound();
		} else {
			this.discardContent(zip);
			this.deckPackage.addUnexpectedFile();
		}
	}

	/** More images than a deck can have are not kept, and the rest are files without a card anyway. */
	private boolean canAddImage(String fileName) {
		return !this.deckPackage.hasImage(fileName) && this.deckPackage.countImages() < MAX_IMAGES;
	}

	private void unpackJson(ZipInputStream zip) throws IOException {
		byte[] json = this.readContent(zip, MAX_JSON_BYTES);
		if (json.length > MAX_JSON_BYTES) {
			throw InvalidDeckException.unreadable();
		}

		this.deckPackage.setJson(json);
	}

	private void unpackImage(ZipInputStream zip, String fileName, DeckImageKind kind) throws IOException {
		byte[] image = this.readContent(zip, DeckImageKind.MAX_BYTES);

		if (kind.admits(image)) {
			this.deckPackage.addCorrectImage(fileName);
		} else {
			this.deckPackage.addWrongImage(fileName);
		}
	}

	private void discardContent(ZipInputStream zip) throws IOException {
		this.readContent(zip, 0);
	}

	/** Reads the file to its end but keeps at most one byte over the maximum, which is how the caller knows it is over. */
	private byte[] readContent(ZipInputStream zip, int maxKeptBytes) throws IOException {
		ByteArrayOutputStream kept = new ByteArrayOutputStream();

		int readBytes = zip.read(this.buffer);
		while (readBytes >= 0) {
			this.countUnpacked(readBytes);

			int missingBytes = maxKeptBytes + 1 - kept.size();
			kept.write(this.buffer, 0, Math.min(readBytes, missingBytes));
			readBytes = zip.read(this.buffer);
		}

		return kept.toByteArray();
	}

	private void countUnpacked(int bytes) {
		this.unpackedBytes += bytes;

		if (this.unpackedBytes > this.maxBytes) {
			throw DeckException.tooLarge();
		}
	}
}
