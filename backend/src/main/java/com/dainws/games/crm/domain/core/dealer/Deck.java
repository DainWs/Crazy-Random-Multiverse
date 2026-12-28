package com.dainws.games.crm.domain.core.dealer;

import java.util.List;
import java.util.Optional;

import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.card.Spell;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.card.WarriorRarity;
import com.dainws.games.crm.domain.core.exception.NotFoundException;

public interface Deck {
	DeckCode getCode();

	/** Whether it was made outside the game (VAR-3). */
	boolean isUploaded();

	/** Every card that it can deal. */
	List<Card> findAll();

	/** A new copy of one of its cards. */
	Card find(CardCode cardCode) throws NotFoundException;

	Optional<Warrior> drawWarrior(WarriorRarity rarity);

	Optional<Equipment> drawEquipment();

	Optional<Leader> drawLeader();

	Optional<Spell> drawSpell();
}
