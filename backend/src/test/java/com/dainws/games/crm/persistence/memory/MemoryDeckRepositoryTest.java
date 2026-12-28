package com.dainws.games.crm.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotFoundException;

class MemoryDeckRepositoryTest {

	MemoryDeckRepository repository;
	UploadedDeck deck;

	@BeforeEach
	void beforeEach() {
		this.repository = new MemoryDeckRepository();
		this.deck = new UploadedDeckBuilder().build();
	}

	@Test
	void testGivenSavedDeck_whenFind_thenReturnIt() {
		this.repository.save(this.deck);

		assertSame(this.deck, this.repository.find(this.deck.getCode()));
	}

	// UPLOAD-7
	@Test
	void testGivenUnknownDeck_whenFind_thenCodeIsDeckNotFound() {
		NotFoundException exception = assertThrows(NotFoundException.class, () -> this.repository.find(this.deck.getCode()));

		assertEquals("exception.deck.not_found", exception.getCodeValue());
	}

	@Test
	void testGivenDeletedDeck_whenFindAll_thenItIsNotThere() {
		this.repository.save(this.deck);

		this.repository.delete(this.deck.getCode());

		assertEquals(List.of(), this.repository.findAll());
	}
}
