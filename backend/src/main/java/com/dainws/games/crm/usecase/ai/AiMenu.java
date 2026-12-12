package com.dainws.games.crm.usecase.ai;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.board.Zone;
import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.player.Hand;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.core.player.PlayerCode;

/**
 * The actions the model may choose from (AI-9). It asks the domain at every call, so it is read under the lock of the game
 * and never kept. Passing the turn is always offered and surrendering never is: the kinds are not listed here.
 */
public class AiMenu {
	private final Game game;
	private final Player player;

	public AiMenu(Game game, Player player) {
		this.game = game;
		this.player = player;
	}

	public boolean hasPlace() {
		return !this.getPlaceCards().isEmpty() //
			&& !this.getPlaceSlots().isEmpty();
	}

	public List<CardCode> getPlaceCards() {
		List<Warrior> warriors = this.player.getHand().getWarriors();
		return warriors.stream() //
			.map(Card::getCode) //
			.distinct() //
			.toList();
	}

	public List<Coordinate> getPlaceSlots() {
		List<Warrior> warriors = this.player.getHand().getWarriors();
		if (warriors.isEmpty()) {
			return List.of();
		}

		return this.getOwnZone() //
			.getCoordinatesToPut(warriors.get(0));
	}

	public boolean hasMove() {
		return !this.getMoves().isEmpty();
	}

	public Map<Coordinate, List<Coordinate>> getMoves() {
		Zone zone = this.getOwnZone();

		Map<Coordinate, List<Coordinate>> moves = new LinkedHashMap<>();
		for (Coordinate from : zone.getOccupiedCoordinates()) {
			List<Coordinate> destinations = zone.getCoordinatesToMoveFrom(from);

			if (!destinations.isEmpty()) {
				moves.put(from, destinations);
			}
		}

		return moves;
	}

	public boolean hasAttack() {
		return !this.getAttackers().isEmpty() //
			&& !this.getTargets().isEmpty();
	}

	public List<Coordinate> getAttackers() {
		if (!this.game.canAct(this.player)) {
			return List.of();
		}

		return this.getOwnZone() //
			.getCoordinatesToAttackFrom();
	}

	public Map<PlayerCode, List<Coordinate>> getTargets() {
		Map<PlayerCode, List<Coordinate>> targets = new LinkedHashMap<>();
		for (Player rival : this.game.getAliveRivalsOf(this.player)) {

			List<Coordinate> targetable = this.game.getPlayerZone(rival)
					.getTargetableCoordinates();

			if (!targetable.isEmpty()) {
				targets.put(rival.getPlayerCode(), targetable);
			}
		}

		return targets;
	}

	public boolean hasEquip() {
		return !this.getEquipment().isEmpty() //
			&& !this.getEquipSlots().isEmpty();
	}

	public List<CardCode> getEquipment() {
		Hand hand = this.player.getHand();
		List<Card> equipment = hand.getCardsOf(CardType.EQUIPMENT);
		return equipment.stream() //
			.map(Card::getCode) //
			.distinct() //
			.toList();
	}

	public List<Coordinate> getEquipSlots() {
		return this.getOwnZone() //
			.getOccupiedCoordinates();
	}

	private Zone getOwnZone() {
		return this.game.getPlayerZone(this.player);
	}
}
