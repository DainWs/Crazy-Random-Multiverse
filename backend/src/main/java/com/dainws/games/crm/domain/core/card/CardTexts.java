package com.dainws.games.crm.domain.core.card;

import java.util.Objects;
import java.util.Optional;

/** The texts that a card of an uploaded deck brings, in the language of the deck (CON-41). */
public class CardTexts {
	private final String name;
	private final String description;

	/** The description is null in a card without one. */
	public CardTexts(String name, String description) {
		this.name = Objects.requireNonNull(name);
		this.description = description;
	}

	public String getName() {
		return this.name;
	}

	public Optional<String> getDescription() {
		return Optional.ofNullable(this.description);
	}
}
