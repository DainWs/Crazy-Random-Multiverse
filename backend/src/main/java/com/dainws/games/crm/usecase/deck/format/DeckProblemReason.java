package com.dainws.games.crm.usecase.deck.format;

/** Why a deck is rejected, with the key that the client translates (CON-40). */
public enum DeckProblemReason {
	UNREADABLE("unreadable"),
	UNKNOWN_VERSION("unknown_version"),
	SOUNDS_NOT_SUPPORTED("sounds_not_supported"),
	UNEXPECTED_FILE("unexpected_file"),
	UNKNOWN_FIELD("unknown_field"),
	MISSING_FIELD("missing_field"),
	WRONG_VALUE("wrong_value"),
	REPEATED_CODE("repeated_code"),
	MISSING_IMAGE("missing_image"),
	WRONG_IMAGE("wrong_image");

	private final String key;

	private DeckProblemReason(String name) {
		this.key = "exception.deck.problem." + name;
	}

	public String getKey() {
		return this.key;
	}
}
