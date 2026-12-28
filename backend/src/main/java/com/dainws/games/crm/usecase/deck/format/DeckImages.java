package com.dainws.games.crm.usecase.deck.format;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import com.dainws.games.crm.domain.core.card.Card;

/** The illustrations of a deck in its own folder, each one in a file whose name is the number of its card. */
public class DeckImages {
	private final Path folder;
	private final Map<Long, Path> imageByCard;
	private final AtomicLong bytes;

	public DeckImages(Path folder) {
		this.folder = folder;
		this.imageByCard = new ConcurrentHashMap<>();
		this.bytes = new AtomicLong();
	}

	/** Only for a file that DeckReader has already accepted, so its content and its size are known to be right. */
	public void unpack(InputStream file, List<Card> cards) throws IOException {
		Map<String, Long> cardByFileName = new HashMap<>();
		for (Card card : cards) {
			long cardCode = card.getCode().code();
			cardByFileName.put(DeckImageKind.ILLUSTRATION.getFileNameOf(cardCode), cardCode);
		}

		try (ZipInputStream zip = new ZipInputStream(file, StandardCharsets.ISO_8859_1)) {
			this.writeImages(zip, cardByFileName);
		}
	}

	private void writeImages(ZipInputStream zip, Map<String, Long> cardByFileName) throws IOException {
		ZipEntry entry = zip.getNextEntry();
		while (entry != null) {
			if (cardByFileName.containsKey(entry.getName())) {
				this.write(zip, cardByFileName.get(entry.getName()));
			}
			entry = zip.getNextEntry();
		}
	}

	private void write(InputStream content, long cardCode) throws IOException {
		Path image = this.folder.resolve(Long.toString(cardCode));

		this.bytes.addAndGet(Files.copy(content, image));
		this.imageByCard.put(cardCode, image);
	}

	public Path getFolder() {
		return this.folder;
	}

	public Optional<Path> find(long cardCode) {
		return Optional.ofNullable(this.imageByCard.get(cardCode));
	}

	public long getBytes() {
		return this.bytes.get();
	}
}
