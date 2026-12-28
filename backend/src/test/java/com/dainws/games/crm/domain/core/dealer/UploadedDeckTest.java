package com.dainws.games.crm.domain.core.dealer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.card.WarriorRarity;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.exception.PartyExceptionCode;

class UploadedDeckTest {

	Warrior common;
	Warrior epic;
	UploadedDeck deck;

	@BeforeEach
	void beforeEach() {
		this.common = this.createWarrior(2, WarriorRarity.COMMON);
		this.epic = this.createWarrior(3, WarriorRarity.EPIC);
		this.deck = new UploadedDeckBuilder() //
				.withCard(this.common) //
				.withCard(this.epic) //
				.withCard(Equipment.builder().withCode(4).build()) //
				.withCard(Equipment.builder().withCode(5).build()) //
				.build();
	}

	// DECK-4, UPLOAD-3
	@Test
	void testGivenCardsWithoutLeader_whenFrom_thenCodeIsDeckWithoutLeader() {
		List<Card> cards = List.of(this.common);

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> UploadedDeck.from("Name", cards));

		assertEquals(PartyExceptionCode.DECK_WITHOUT_LEADER, exception.getCode());
	}

	// UPLOAD-4
	@Test
	void testGivenDeck_whenGetCardCount_thenReturnHowManyCardsItDeals() {
		assertEquals(5, this.deck.getCardCount());
	}

	// DECK-2
	@Test
	void testGivenWarriorsOfSeveralRarities_whenDrawWarrior_thenItHasThatRarity() {
		assertEquals(this.epic, this.deck.drawWarrior(WarriorRarity.EPIC).orElseThrow());
	}

	// DECK-3
	@Test
	void testGivenNoWarriorOfARarity_whenDrawWarrior_thenThereIsNone() {
		assertTrue(this.deck.drawWarrior(WarriorRarity.MYTHIC).isEmpty());
	}

	// UPLOAD-9
	@Test
	void testGivenDeck_whenDrawSpell_thenThereIsNone() {
		assertTrue(this.deck.drawSpell().isEmpty());
	}

	// HAND-2
	@Test
	void testGivenCodeOfOneOfItsCards_whenFind_thenReturnACopyOfThatCard() {
		Card found = this.deck.find(this.epic.getCode());

		assertEquals(this.epic, found);
		assertNotSame(this.epic, found);
	}

	// UPLOAD-9
	@Test
	void testGivenCodeOfNoneOfItsCards_whenFind_thenCodeIsCardNotFound() {
		CardCode unknown = new CardCode(99, CardType.WARRIOR);

		NotFoundException exception = assertThrows(NotFoundException.class, () -> this.deck.find(unknown));

		assertEquals("exception.card.not_found", exception.getCodeValue());
	}

	// DECK-2
	@Test
	void testGivenDrawnCard_whenDrawAgain_thenItIsAnotherCopy() {
		Warrior first = this.deck.drawWarrior(WarriorRarity.COMMON).orElseThrow();

		Warrior second = this.deck.drawWarrior(WarriorRarity.COMMON).orElseThrow();

		assertNotSame(first, second);
	}

	// DECK-2
	@ParameterizedTest
	@CsvSource({ "0, 4", "1, 5" })
	void testGivenSeveralCardsOfACategory_whenDraw_thenChanceChoosesOne(int drawn, long expected) {
		this.deck.setRandom(this.randomPicking(drawn));

		assertEquals(expected, this.deck.drawEquipment().orElseThrow().getCode().code());
	}

	private RandomGenerator randomPicking(int value) {
		return new RandomGenerator() {
			@Override
			public long nextLong() {
				return value;
			}

			@Override
			public int nextInt(int bound) {
				return value;
			}
		};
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
