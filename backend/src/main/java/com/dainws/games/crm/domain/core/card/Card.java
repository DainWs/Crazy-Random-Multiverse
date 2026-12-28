package com.dainws.games.crm.domain.core.card;

import java.util.Objects;
import java.util.Optional;

public abstract class Card {
	private CardCode code;
	private CardTexts texts;

	protected Card(long code) {
		this.code = new CardCode(code, this.getType());
	}

	public final CardCode getCode() {
		return code;
	}

	public abstract CardType getType();

	/** Another card with the same values and its own equipment, because a deck deals the same card many times (DECK-2). */
	public abstract Card copy();

	protected final void copyTextsOf(Card card) {
		this.texts = card.texts;
	}

	/** Only the cards of an uploaded deck bring their texts. The others are translated by the client (CARD-7). */
	public Optional<CardTexts> getTexts() {
		return Optional.ofNullable(this.texts);
	}

	public void setTexts(CardTexts texts) {
		this.texts = texts;
	}

	public boolean isType(CardType type) {
		return Objects.equals(this.getType(), type);
	}

	@Override
	public final boolean equals(Object obj) {
		if (obj == this) {
			return true;
		}

		if (obj == null || !(obj instanceof Card)) {
			return false;
		}

		Card that = (Card) obj;
		return this.code.equals(that.code);
	}

	@Override
	public final int hashCode() {
		return Objects.hash(this.code);
	}

	@Override
	public String toString() {
		return this.code.toString();
	}
}
