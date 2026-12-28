package com.dainws.games.crm.domain.mode.classic;

import java.util.List;

import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.WarriorRarity;
import com.dainws.games.crm.domain.core.dealer.DealStrategy;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.EquipmentStrategy;
import com.dainws.games.crm.domain.core.dealer.WarriorStrategy;

/** What a Spell slot deals while spells do not exist (DECK-6). */
public class SpellSlotStrategy implements DealStrategy {
	private final DealStrategy equipment;
	private final DealStrategy uncommonWarrior;

	public SpellSlotStrategy() {
		this.equipment = new EquipmentStrategy();
		this.uncommonWarrior = new WarriorStrategy(WarriorRarity.UNCOMMON);
	}

	@Override
	public List<Card> drawFrom(Deck deck) {
		List<Card> cards = this.equipment.drawFrom(deck);
		if (cards.isEmpty() && deck.isUploaded()) {
			return this.uncommonWarrior.drawFrom(deck);
		}

		return cards;
	}
}
