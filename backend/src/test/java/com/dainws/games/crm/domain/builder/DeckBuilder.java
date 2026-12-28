package com.dainws.games.crm.domain.builder;

import java.util.ArrayList;
import java.util.List;

import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;

/** By default the deck only has the leader 1. */
public class DeckBuilder {
	private String name;
	private List<Card> cards;

	public DeckBuilder() {
		this.name = "Uploaded deck";
		this.cards = new ArrayList<>();
		this.cards.add(new Leader(1));
	}

	public DeckBuilder withName(String name) {
		this.name = name;
		return this;
	}

	/** The only leader of the deck, instead of the one of the builder. */
	public DeckBuilder withLeader(long code) {
		this.cards.removeIf(card -> card.isType(CardType.LEADER));
		return this.withCard(new Leader(code));
	}

	public DeckBuilder withCard(Card card) {
		this.cards.add(card);
		return this;
	}

	public Deck build() {
		try {
			return Deck.from(this.name, this.cards);
		} catch (NotAllowedException e) {
			throw new IllegalStateException("The deck of the test cannot be created", e);
		}
	}
}
