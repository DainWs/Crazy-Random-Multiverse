package com.dainws.games.crm.configuration.persistence;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;

class AbstractCardRepositoryPopulatorTest {

	MemoryCardRepository cardRepository;

	@BeforeEach
	void beforeEach() {
		this.cardRepository = new MemoryCardRepository();
	}

	// DECK-4
	@Test
	void testGivenDeckWithoutLeaders_whenLoad_thenThrowsIllegalState() {
		Equipment equipment = Equipment.builder() //
				.withCode(0) //
				.withDamageBuff(5) //
				.build();
		ListCardRepositoryPopulator populator = new ListCardRepositoryPopulator(List.of(equipment));

		assertThrows(IllegalStateException.class, () -> populator.load(this.cardRepository));
	}

	// DECK-4
	@Test
	void testGivenDeckWithALeader_whenLoad_thenTheDeckIsLoaded() {
		ListCardRepositoryPopulator populator = new ListCardRepositoryPopulator(List.of(new Leader(0)));

		populator.load(this.cardRepository);

		assertTrue(this.cardRepository.drawLeader().isPresent());
	}
}
