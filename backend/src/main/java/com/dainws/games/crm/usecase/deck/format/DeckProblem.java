package com.dainws.games.crm.usecase.deck.format;

import java.util.Objects;
import java.util.Optional;

/** Something wrong in a deck. A problem of the whole file has no card (CON-40). */
public class DeckProblem {
	private final DeckProblemReason reason;
	private String cardCode;
	private String cardName;

	public DeckProblem(DeckProblemReason reason) {
		this.reason = Objects.requireNonNull(reason);
	}

	public DeckProblemReason getReason() {
		return this.reason;
	}

	public Optional<String> getCardCode() {
		return Optional.ofNullable(this.cardCode);
	}

	public void setCardCode(String cardCode) {
		this.cardCode = cardCode;
	}

	public Optional<String> getCardName() {
		return Optional.ofNullable(this.cardName);
	}

	public void setCardName(String cardName) {
		this.cardName = cardName;
	}

	@Override
	public String toString() {
		return "%s %s".formatted(this.cardCode, this.reason);
	}
}
