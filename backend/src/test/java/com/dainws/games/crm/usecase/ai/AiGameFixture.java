package com.dainws.games.crm.usecase.ai;

import com.dainws.games.crm.domain.builder.CardBuilder;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PlayerBuilder;
import com.dainws.games.crm.domain.builder.WarriorBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.board.Zone;
import com.dainws.games.crm.domain.core.board.ZoneWithLeader;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.dealer.Dealer;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;

/**
 * A game of three with the AI first: its leader, a full back row and a front card, a warrior and an equipment in its hand;
 * a rival with its leader and a back card, and a rival with its leader alone.
 */
public final class AiGameFixture {
	public static final PlayerCode AI_CODE = PlayerCode.from("ai-1");
	public static final PlayerCode ARMED_RIVAL_CODE = PlayerCode.from("rival-1");
	public static final PlayerCode EXPOSED_RIVAL_CODE = PlayerCode.from("rival-2");
	public static final CardCode WARRIOR_IN_HAND = new CardCode(5, CardType.WARRIOR);
	public static final CardCode EQUIPMENT_IN_HAND = new CardCode(2, CardType.EQUIPMENT);

	private static final Coordinate LEADER = new Coordinate(0, 0);
	private static final Coordinate BACK_LEFT = new Coordinate(1, 0);
	private static final Coordinate BACK_MIDDLE = new Coordinate(1, 1);
	private static final Coordinate BACK_RIGHT = new Coordinate(1, 2);
	private static final Coordinate FRONT_LEFT = new Coordinate(2, 0);

	private AiGameFixture() {
	}

	public static Game createGame() {
		return createGame(createAi(), createArmedRival(), createExposedRival());
	}

	/** The same game, with the turn of the armed rival instead of the AI. */
	public static Game createGameWithTheArmedRivalFirst() {
		return createGame(createArmedRival(), createAi(), createExposedRival());
	}

	public static Warrior createWarriorInHand() {
		return new WarriorBuilder().useCommonWarrior().withCode(WARRIOR_IN_HAND.code()).build();
	}

	public static Equipment createEquipmentInHand() {
		return Equipment.builder().withCode(EQUIPMENT_IN_HAND.code()).withDamageBuff(5).build();
	}

	private static Game createGame(Player first, Player second, Player third) {
		Game game = new GameBuilder() //
				.withDealer(new Dealer(createDeck())) //
				.withZoneFactory(ZoneWithLeader::new) //
				.withPlayers(first, second, third) //
				.build();

		fillZone(game.getPlayerZone(game.getPlayer(AI_CODE)), BACK_LEFT, BACK_MIDDLE, BACK_RIGHT, FRONT_LEFT);
		fillZone(game.getPlayerZone(game.getPlayer(ARMED_RIVAL_CODE)), BACK_LEFT);
		fillZone(game.getPlayerZone(game.getPlayer(EXPOSED_RIVAL_CODE)));
		return game;
	}

	private static Deck createDeck() {
		MemoryCardRepository deck = new MemoryCardRepository();
		deck.set(createWarriorInHand());
		deck.set(createEquipmentInHand());
		return deck;
	}

	private static Player createAi() {
		return new PlayerBuilder().withCode(AI_CODE) //
				.withCardsInHand(createWarriorInHand(), createEquipmentInHand()) //
				.build();
	}

	private static Player createArmedRival() {
		return new PlayerBuilder().withCode(ARMED_RIVAL_CODE).build();
	}

	private static Player createExposedRival() {
		return new PlayerBuilder().withCode(EXPOSED_RIVAL_CODE).build();
	}

	private static void fillZone(Zone zone, Coordinate... warriorCoordinates) {
		zone.putCombatant(LEADER, CardBuilder.buildLeader());
		for (Coordinate coordinate : warriorCoordinates) {
			zone.putCombatant(coordinate, CardBuilder.buildCommonWarrior());
		}
	}
}
