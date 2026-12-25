package com.dainws.games.crm.domain.mode.classic;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.core.GameFlow;
import com.dainws.games.crm.domain.core.GameMode;
import com.dainws.games.crm.domain.core.GameModeStrategy;
import com.dainws.games.crm.domain.core.Turn;
import com.dainws.games.crm.domain.core.board.Board;
import com.dainws.games.crm.domain.core.board.Zone;
import com.dainws.games.crm.domain.core.board.ZoneWithLeader;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.dealer.Dealer;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.event.EventPublisher;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.core.player.PlayerStorage;
import com.dainws.games.crm.domain.mode.GameModes;

public class ClassicModeStrategy implements GameModeStrategy {

	public static final GameMode CLASSIC_MODE = new GameMode("CLASSIC_MODE");
	public static final int STARTING_ROUND = 0;
	private static final int STARTING_SEAT = 0;

	private Party party;
	private RandomGenerator random;
	private EventPublisher eventPublisher;

	public ClassicModeStrategy(Party party) {
		this.party = party;
		this.random = RandomGenerator.getDefault();
		this.eventPublisher = EventPublisher.NONE;
	}

	@Override
	public GameMode getGameMode() {
		return GameModes.CLASSIC;
	}

	@Override
	public Dealer createDealer() {
		Dealer dealer = new Dealer(this.party.getDeck());
		dealer.setDealStrategyFactory(new ClassicDealStrategyFactory());
		return dealer;
	}

	@Override
	public Turn createTurn(PlayerStorage players) {
		return new Turn(STARTING_SEAT, STARTING_ROUND);
	}

	@Override
	public Board createBoard(PlayerStorage players) {
		Board board = new Board(ZoneWithLeader::new, players);
		Deck deck = this.party.getDeck();

		for (Player player : players) {
			Leader leader = deck.drawLeader() //
					.orElseThrow(NotFoundException::cardNotFound);

			Zone zone = board.getZoneOf(player);
			zone.putCombatant(ZoneWithLeader.LEADER_COORDINATE, leader);
		}

		return board;
	}

	@Override
	public PlayerStorage createPlayerStorage() {
		List<Player> players = new ArrayList<>();

		for (User user : this.party.getUsers()) {
			players.add(new UserPlayer(user));
		}

		return new PlayerStorage(this.drawSeats(players));
	}

	private List<Player> drawSeats(List<Player> players) {
		List<Player> seats = new ArrayList<>();

		while (!players.isEmpty()) {
			seats.add(players.remove(this.random.nextInt(players.size())));
		}

		return seats;
	}

	@Override
	public EventPublisher createEventPublisher() {
		return this.eventPublisher;
	}

	@Override
	public GameFlow createGameFlow() {
		return new ClassicGameFlow();
	}

	public void setEventPublisher(EventPublisher eventPublisher) {
		this.eventPublisher = eventPublisher;
	}

	public void setRandom(RandomGenerator random) {
		this.random = random;
	}
}
