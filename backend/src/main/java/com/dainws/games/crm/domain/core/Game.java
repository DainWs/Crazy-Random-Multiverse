package com.dainws.games.crm.domain.core;

import java.util.function.Predicate;

import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.board.Board;
import com.dainws.games.crm.domain.core.board.Zone;
import com.dainws.games.crm.domain.core.dealer.Dealer;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.event.EventDetails;
import com.dainws.games.crm.domain.core.event.EventPublisher;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.domain.core.player.PlayerStorage;

public class Game {
	private GameCode code;
	private GameMode gameMode;
	private Status status;

	private boolean isRunning;
	private boolean isTurnStarted;
	private Turn turn;
	private Board board;
	private Dealer dealer;
	private PlayerStorage players;
	private EventPublisher eventPublisher;
	private GameFlow gameFlow;

	public Game(GameModeStrategy strategy) {
		this(new GameCode(), strategy);
	}

	public Game(GameCode code, GameModeStrategy strategy) {
		this.code = code;
		this.status = Status.NONE;
		this.gameMode = strategy.getGameMode();
		this.isRunning = true;

		this.dealer = strategy.createDealer();
		this.players = strategy.createPlayerStorage();
		this.board = strategy.createBoard(this.players);
		this.turn = strategy.createTurn(this.players);

		this.eventPublisher = strategy.createEventPublisher();
		this.gameFlow = strategy.createGameFlow();
	}

	void start() {
		this.status = Status.IN_PROGRESS;
		this.publishEvent(EventCode.GAME_START);
		this.gameFlow.onStartGame(this);
	}

	public void nextTurn() {
		this.gameFlow.onNextTurn(this);
	}

	/** Applies the consequences of a change of the board, such as the elimination of a player whose leader died. */
	public void update() {
		this.gameFlow.updateGame(this);
	}

	public void end() {
		this.stopRunning();
		this.status = Status.ENDED;
		this.publishEvent(EventCode.GAME_END);
		this.gameFlow.onEndGame(this);
	}

	public boolean inStatus(Status status) {
		return this.status.equals(status);
	}

	public boolean isInProgressWithTurn(Turn turn) {
		return this.inStatus(Status.IN_PROGRESS) && this.turn.equals(turn);
	}

	public Status getStatus() {
		return this.status;
	}

	public boolean hasStarted() {
		if (this.hasEnded()) {
			return true;
		}

		return this.inStatus(Status.IN_PROGRESS);
	}

	public boolean hasEnded() {
		return this.inStatus(Status.ENDED);
	}

	public void publishEvent(EventCode code) {
		EventDetails details = new EventDetails(this);
		this.eventPublisher.publish(code, details);
	}

	public void publishEvent(EventCode code, EventDetails details) {
		details.setGame(this);
		this.eventPublisher.publish(code, details);
	}

	void stopRunning() {
		this.isRunning = false;
	}

	public boolean isRunning() {
		return this.isRunning;
	}

	public GameMode getMode() {
		return this.gameMode;
	}

	public Player getPlayerWithTurn() {
		return this.turn.getPlayerWithTurn(this.players);
	}

	public void eliminate(Player player) {
		this.getPlayerZone(player).removeAllCombatants();
		player.getHand().removeAll();
		player.die();

		EventDetails details = new EventDetails(this);
		details.setTargetPlayer(player);
		this.publishEvent(EventCode.PLAYER_DIE, details);
		this.gameFlow.onPlayerDie(this);
	}

	public boolean canAct(Player player) {
		return player.equals(this.getPlayerWithTurn());
	}

	public Player getPlayer(PlayerCode code) {
		return this.players.firstMatch(player -> player.isCode(code));
	}

	/** An eliminated player still follows the game, until they leave it as a spectator (SPEC-1, SPEC-3). */
	public boolean isFollowedBy(PlayerCode code) {
		Player player = this.getPlayer(code);
		return player != null && !player.hasLeft();
	}

	public PlayerStorage getPlayers() {
		return this.players;
	}

	public PlayerStorage getPlayers(Predicate<Player> thatMatchs) {
		return this.players.filter(thatMatchs);
	}

	public PlayerStorage getAlivePlayers() {
		return this.players.filter(Player::isAlive);
	}

	public PlayerStorage getAliveRivalsOf(Player player) {
		return this.players.filter(rival -> rival.isAlive() && !rival.equals(player));
	}

	public PlayerStorage getDeathPlayers() {
		return this.players.filter(Player::isDeath);
	}

	public int countPlayers() {
		return this.players.size();
	}

	public int countAlivePlayers() {
		return this.players.countMatch(Player::isAlive);
	}

	public int countDeathPlayers() {
		return this.players.countMatch(Player::isDeath);
	}

	public Dealer getDealer() {
		return this.dealer;
	}

	/** The deck that the whole game is played with, even if its party changes to another one later. */
	public Deck getDeck() {
		return this.dealer.getDeck();
	}

	public void setBoard(Board board) {
		this.board = board;
	}

	public Board getBoard() {
		return board;
	}

	public Zone getPlayerZone(Player player) {
		return this.board.getZoneOf(player);
	}
	
	void setTurn(Turn turn) {
		this.turn = turn;
	}

	void markTurnStarted() {
		this.isTurnStarted = true;
	}

	public boolean isTurnStarted() {
		return this.isTurnStarted;
	}

	public Turn getTurn() {
		return turn;
	}

	public int getRoundNumber() {
		return this.turn.getRoundNumber();
	}

	public int getTurnNumber() {
		return this.turn.getTurnNumber();
	}

	public GameCode getCode() {
		return this.code;
	}
	
	void setStatus(Status status) {
		this.status = status;
	}
}
