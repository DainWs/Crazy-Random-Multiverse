package com.dainws.games.crm.persistence.memory;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.card.Spell;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.card.WarriorRarity;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.DeckCode;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.repositories.CardRepository;

public class MemoryCardRepository implements CardRepository, Deck {
	private Map<CardCode, Card> cards;

	public MemoryCardRepository() {
		this.cards = new ConcurrentHashMap<>();
	}

	public void set(Card card) {
		this.cards.put(card.getCode(), card);
	}

	public void remove(CardCode cardCode) {
		this.cards.remove(cardCode);
	}

	@Override
	public DeckCode getCode() {
		return DeckCode.NONE;
	}

	@Override
	public boolean isUploaded() {
		return false;
	}

	@Override
	public boolean has(CardCode cardCode) {
		return cardCode != null && this.cards.containsKey(cardCode);
	}

	@Override
	public Card find(CardCode cardCode) throws NotFoundException {
		if (this.has(cardCode)) {
			return this.cards.get(cardCode).copy();
		}

		throw NotFoundException.cardNotFound();
	}

	@Override
	public List<Card> findAll() {
		return this.cards.values().stream()
				.distinct()
				.collect(Collectors.toList());
	}

	@Override
	public List<Card> findByCardType(CardType cardType) {
		return this.findAll().stream()
				.filter(card -> card.isType(cardType))
				.collect(Collectors.toList());
	}

	@Override
	public List<Card> findWarriorsByRarity(WarriorRarity rarity) {
		return this.findByCardType(CardType.WARRIOR).stream()
				.map(warriorCard -> (Warrior) warriorCard)
				.filter(warrior -> warrior.isRarity(rarity))
				.collect(Collectors.toList());
	}

	@Override
	public Optional<Warrior> drawWarrior(WarriorRarity rarity) {
		List<Card> cards = this.findWarriorsByRarity(rarity);

		Collections.shuffle(cards);
		return cards.stream().findFirst().map(card -> ((Warrior) card).copy());
	}

	@Override
	public Optional<Equipment> drawEquipment() {
		List<Card> cards = this.findByCardType(CardType.EQUIPMENT);

		Collections.shuffle(cards);
		return cards.stream().findFirst().map(card -> ((Equipment) card).copy());
	}

	@Override
	public Optional<Leader> drawLeader() {
		List<Card> cards = this.findByCardType(CardType.LEADER);

		Collections.shuffle(cards);
		return cards.stream().findFirst().map(card -> ((Leader) card).copy());
	}

	@Override
	public Optional<Spell> drawSpell() {
		List<Card> cards = this.findByCardType(CardType.SPELL);

		Collections.shuffle(cards);
		return cards.stream().findFirst().map(card -> ((Spell) card).copy());
	}
}
