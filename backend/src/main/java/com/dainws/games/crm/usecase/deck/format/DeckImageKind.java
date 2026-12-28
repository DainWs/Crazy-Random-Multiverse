package com.dainws.games.crm.usecase.deck.format;

import java.util.Optional;
import java.util.regex.Pattern;

/** The images that a card can have, with what each one has to be (FORMAT-1 to FORMAT-3). */
public enum DeckImageKind {
	ILLUSTRATION("images/", 512, false),
	BORDER("frames/", 768, true);

	static final int MAX_BYTES = 1024 * 1024;
	private static final int WIDTH = 512;
	/** The longest number of a card, so a name of the zip that no card can have is not even kept. */
	private static final Pattern NUMBER = Pattern.compile("\\d{1,19}");

	private final String folder;
	private final int height;
	private final boolean isTransparencyRequired;

	private DeckImageKind(String folder, int height, boolean isTransparencyRequired) {
		this.folder = folder;
		this.height = height;
		this.isTransparencyRequired = isTransparencyRequired;
	}

	public String getFileNameOf(long cardCode) {
		return this.folder + cardCode;
	}

	private boolean canHaveName(String fileName) {
		return fileName.startsWith(this.folder) //
				&& NUMBER.matcher(fileName.substring(this.folder.length())).matches();
	}

	boolean admits(byte[] content) {
		Optional<WebpHeader> header = WebpHeader.from(content);
		if (header.isEmpty() || content.length > MAX_BYTES) {
			return false;
		}

		return this.admits(header.get());
	}

	private boolean admits(WebpHeader header) {
		boolean hasTransparency = !this.isTransparencyRequired || header.isTransparent();
		return header.hasSize(WIDTH, this.height) && hasTransparency && !header.isAnimated();
	}

	static Optional<DeckImageKind> ofFile(String fileName) {
		for (DeckImageKind kind : values()) {
			if (kind.canHaveName(fileName)) {
				return Optional.of(kind);
			}
		}

		return Optional.empty();
	}
}
