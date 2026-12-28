package com.dainws.games.crm.usecase.deck.format;

import java.util.List;

import com.dainws.games.crm.domain.core.card.Card;

/** What the game uses of a deck that follows the format: its name and the cards that it can deal (UPLOAD-9). */
public class DeckContent {
	private final String name;
	private final List<Card> cards;

	public DeckContent(String name, List<Card> cards) {
		this.name = name;
		this.cards = List.copyOf(cards);
	}

	public String getName() {
		return this.name;
	}

	public List<Card> getCards() {
		return this.cards;
	}
}
