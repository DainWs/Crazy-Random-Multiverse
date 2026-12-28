package com.dainws.games.crm.persistence.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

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
	@Timeout(10)
	void testGivenSavesFromSeveralThreads_whenFindAll_thenEveryDeckIsKept() {
		int amount = 200;
		List<UploadedDeck> decks = Stream.generate(() -> new UploadedDeckBuilder().build()) //
				.limit(amount) //
				.toList();

		decks.parallelStream().forEach(this.repository::save);

		assertEquals(Set.copyOf(decks), Set.copyOf(this.repository.findAll()));
	}

	@Test
	void testGivenDeletedDeck_whenFindAll_thenItIsNotThere() {
		this.repository.save(this.deck);

		this.repository.delete(this.deck.getCode());

		assertEquals(List.of(), this.repository.findAll());
	}
}
