package com.dainws.games.crm.domain.mode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameMode;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.mode.classic.ClassicModeStrategy;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;

class GameFactoryTest {

	MemoryGameRepository gameRepository;
	GameFactory gameFactory;

	@BeforeEach
	void beforeEach() {
		this.gameRepository = new MemoryGameRepository();
		this.gameFactory = new GameFactory(this.gameRepository);
		this.gameFactory.register(GameModes.CLASSIC, ClassicModeStrategy::new);
	}

	@Test
	void testGivenRegisteredMode_whenCreateGame_thenTheGameHasTheModeOfTheParty() {
		Party party = this.createParty(GameModes.CLASSIC);

		Game game = this.gameFactory.createGame(party);

		assertEquals(GameModes.CLASSIC, game.getMode());
	}

	@Test
	void testGivenRegisteredMode_whenCreateGame_thenTheGameIsSaved() {
		Party party = this.createParty(GameModes.CLASSIC);

		Game game = this.gameFactory.createGame(party);

		assertTrue(this.gameRepository.exists(game.getCode()));
	}

	@Test
	void testGivenModeNotRegistered_whenCreateGame_thenThrowsNotFound() {
		Party party = this.createParty(GameMode.NONE);

		assertThrows(NotFoundException.class, () -> this.gameFactory.createGame(party));
	}

	private Party createParty(GameMode gameMode) {
		return new PartyBuilder() //
				.withGameMode(gameMode) //
				.build();
	}
}
