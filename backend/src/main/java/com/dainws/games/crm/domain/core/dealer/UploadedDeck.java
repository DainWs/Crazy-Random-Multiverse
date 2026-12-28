package com.dainws.games.crm.domain.core.dealer;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.card.Spell;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.card.WarriorRarity;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.exception.PartyExceptionCode;

/** A deck made outside the game. It only holds the cards that can be dealt (UPLOAD-9). */
public class UploadedDeck implements Deck {
	private final DeckCode code;
	private final String name;
	private final List<Card> cards;
	private RandomGenerator random;
	private Instant unusedSince;

	private UploadedDeck(String name, List<Card> cards) {
		this.code = DeckCode.random();
		this.name = name;
		this.cards = List.copyOf(cards);
		this.random = RandomGenerator.getDefault();
		this.unusedSince = Instant.EPOCH;
	}

	// DECK-4
	private void ensureHasLeader() throws NotAllowedException {
		if (this.drawLeader().isEmpty()) {
			throw new NotAllowedException(PartyExceptionCode.DECK_WITHOUT_LEADER);
		}
	}

	@Override
	public DeckCode getCode() {
		return this.code;
	}

	@Override
	public boolean isUploaded() {
		return true;
	}

	public String getName() {
		return this.name;
	}

	public int getCardCount() {
		return this.cards.size();
	}

	@Override
	public List<Card> findAll() {
		return this.cards;
	}

	@Override
	public Card find(CardCode cardCode) throws NotFoundException {
		return this.cards.stream() //
				.filter(card -> card.getCode().equals(cardCode)) //
				.findFirst() //
				.map(Card::copy) //
				.orElseThrow(NotFoundException::cardNotFound);
	}

	@Override
	public Optional<Warrior> drawWarrior(WarriorRarity rarity) {
		List<Warrior> warriors = this.findAll(Warrior.class).stream() //
				.filter(warrior -> warrior.isRarity(rarity)) //
				.toList();
		return this.pick(warriors) //
				.map(Warrior::copy);
	}

	@Override
	public Optional<Equipment> drawEquipment() {
		List<Equipment> equipment = this.findAll(Equipment.class);
		return this.pick(equipment) //
				.map(Equipment::copy);
	}

	@Override
	public Optional<Leader> drawLeader() {
		List<Leader> leaders = this.findAll(Leader.class);
		return this.pick(leaders) //
				.map(Leader::copy);
	}

	@Override
	public Optional<Spell> drawSpell() {
		List<Spell> spells = this.findAll(Spell.class);
		return this.pick(spells) //
				.map(Spell::copy);
	}

	private <T extends Card> List<T> findAll(Class<T> cardClass) {
		return this.cards.stream() //
				.filter(cardClass::isInstance) //
				.map(cardClass::cast) //
				.toList();
	}

	// DECK-2. Several games can draw from the same deck at once
	private synchronized <T extends Card> Optional<T> pick(List<T> candidates) {
		if (candidates.isEmpty()) {
			return Optional.empty();
		}

		return Optional.of(candidates.get(this.random.nextInt(candidates.size())));
	}

	/** When the last party that had it stopped using it (UPLOAD-6). It means nothing while a party uses it. */
	public synchronized Instant getUnusedSince() {
		return this.unusedSince;
	}

	public synchronized void setUnusedSince(Instant unusedSince) {
		this.unusedSince = unusedSince;
	}

	public synchronized void setRandom(RandomGenerator random) {
		this.random = random;
	}

	public static UploadedDeck from(String name, List<Card> cards) throws NotAllowedException {
		UploadedDeck deck = new UploadedDeck(name, cards);
		deck.ensureHasLeader();
		return deck;
	}
}
