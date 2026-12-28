package com.dainws.games.crm.domain.mode.classic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.card.WarriorRarity;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;

class SpellSlotStrategyTest {

	Warrior rare;
	Warrior uncommon;
	Equipment equipment;
	SpellSlotStrategy strategy;

	@BeforeEach
	void beforeEach() {
		this.rare = this.createWarrior(2, WarriorRarity.RARE);
		this.uncommon = this.createWarrior(3, WarriorRarity.UNCOMMON);
		this.equipment = Equipment.builder().withCode(4).build();
		this.strategy = new SpellSlotStrategy();
	}

	// DECK-6
	@Test
	void testGivenUploadedDeckWithEquipment_whenDrawFrom_thenItIsEquipment() {
		Deck deck = new UploadedDeckBuilder().withCard(this.uncommon).withCard(this.equipment).build();

		assertEquals(List.of(this.equipment), this.strategy.drawFrom(deck));
	}

	// DECK-6
	@Test
	void testGivenUploadedDeckWithoutEquipment_whenDrawFrom_thenItIsAnUncommonWarrior() {
		Deck deck = new UploadedDeckBuilder().withCard(this.rare).withCard(this.uncommon).build();

		assertEquals(List.of(this.uncommon), this.strategy.drawFrom(deck));
	}

	// DECK-3
	@Test
	void testGivenUploadedDeckWithoutEquipmentNorUncommonWarriors_whenDrawFrom_thenThereIsNothing() {
		Deck deck = new UploadedDeckBuilder().withCard(this.rare).build();

		assertTrue(this.strategy.drawFrom(deck).isEmpty());
	}

	// DECK-6, DECK-3
	@Test
	void testGivenServerDeckWithoutEquipment_whenDrawFrom_thenThereIsNothing() {
		MemoryCardRepository deck = new MemoryCardRepository();
		deck.set(this.uncommon);

		assertTrue(this.strategy.drawFrom(deck).isEmpty());
	}

	// ROUND-4, DECK-6
	@ParameterizedTest
	@CsvSource({ "3", "5", "7", "20" })
	void testGivenUploadedDeckWithoutEquipment_whenDealARoundWithSpellSlot_thenAnUncommonWarriorIsAmongTheCards(int round) {
		Deck deck = new UploadedDeckBuilder().withCard(this.rare).withCard(this.uncommon).build();

		List<Card> cards = new ClassicDealStrategyFactory().createStrategy(round).drawFrom(deck);

		assertTrue(cards.contains(this.uncommon));
	}

	private Warrior createWarrior(long code, WarriorRarity rarity) {
		return Warrior.warriorBuilder(rarity) //
				.withCode(code) //
				.withNoneDamage() //
				.withNoneArmor() //
				.withHealth(1) //
				.build();
	}
}
