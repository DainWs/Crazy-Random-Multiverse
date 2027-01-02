package com.dainws.games.crm.domain.core.dealer;

import java.util.Objects;
import java.util.UUID;

import jakarta.annotation.Nullable;

/** Who has the code of an uploaded deck can use it, so it is a secret and it never goes to the log (UPLOAD-5). */
public class DeckCode {
	private final String text;

	private DeckCode(String text) {
		this.text = text;
	}

	public String text() {
		return this.text;
	}

	@Override
	public boolean equals(Object obj) {
		if (obj == null || this.getClass() != obj.getClass()) {
			return false;
		}

		DeckCode that = (DeckCode) obj;
		return this.text.equals(that.text);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.text);
	}

	@Override
	public String toString() {
		return "DeckCode[secret]";
	}

	public static DeckCode random() {
		return new DeckCode(UUID.randomUUID().toString());
	}

	@Nullable
	public static DeckCode fromOptional(String text) {
		if (text == null || text.isBlank()) {
			return null;
		}

		return new DeckCode(text);
	}

	/** Any text is a code: the one that is of no deck is rejected when the deck is looked for (UPLOAD-7). */
	public static DeckCode from(String text) {
		Objects.requireNonNull(text);
		return new DeckCode(text);
	}
}
