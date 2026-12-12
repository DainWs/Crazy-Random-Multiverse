package com.dainws.games.crm.usecase;

import static com.dainws.games.crm.usecase.ai.AiGameFixture.AI_CODE;
import static com.dainws.games.crm.usecase.ai.AiGameFixture.WARRIOR_IN_HAND;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.board.Zone;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;
import com.dainws.games.crm.usecase.ai.AiGameFixture;

class PlayerActionFacadeTest {

	private static final Coordinate FREE_FRONT_SLOT = new Coordinate(2, 1);

	PlayerActionFacade facade;

	@BeforeEach
	void beforeEach() {
		MemoryCardRepository cardRepository = new MemoryCardRepository();
		cardRepository.set(AiGameFixture.createWarriorInHand());
		this.facade = new PlayerActionFacade(cardRepository);
	}

	@Test
	void testGivenGameOfTheCaller_whenPerform_thenTheActionChangesThatGame() {
		Game game = AiGameFixture.createGame();
		ActionContextTemplate template = this.createPlaceTemplate(game);

		this.facade.perform(game, template);

		Zone zone = game.getPlayerZone(game.getPlayer(AI_CODE));
		assertTrue(zone.hasCombatant(FREE_FRONT_SLOT));
	}

	private ActionContextTemplate createPlaceTemplate(Game game) {
		ActionContextTemplate template = new ActionContextTemplate();
		template.setType(ActionType.PUT_ACTION);
		template.setGameCode(game.getCode());
		template.setSourcePlayerCode(AI_CODE);
		template.setTargetPlayerCode(AI_CODE);
		template.setSourceCardCode(WARRIOR_IN_HAND);
		template.setTargetCoordinate(FREE_FRONT_SLOT);
		return template;
	}
}
