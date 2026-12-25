package com.dainws.games.crm.domain.core;

import com.dainws.games.crm.domain.core.board.Board;
import com.dainws.games.crm.domain.core.dealer.Dealer;
import com.dainws.games.crm.domain.core.event.EventPublisher;
import com.dainws.games.crm.domain.core.event.EventPublisherMonitor;
import com.dainws.games.crm.domain.core.player.PlayerStorage;

public class MonitoredGameStrategy implements GameModeStrategy {
	private GameModeStrategy wrapper;
	private EventPublisherMonitor eventPublisherMonitor;

	public MonitoredGameStrategy(GameModeStrategy wrapper) {
		this.wrapper = wrapper;
		this.eventPublisherMonitor = new EventPublisherMonitor();
	}
	
	@Override
	public GameMode getGameMode() {
		return this.wrapper.getGameMode();
	}

	@Override
	public Dealer createDealer() {
		return this.wrapper.createDealer();
	}

	@Override
	public Turn createTurn(PlayerStorage players) {
		return this.wrapper.createTurn(players);
	}

	@Override
	public Board createBoard(PlayerStorage players) {
		return this.wrapper.createBoard(players);
	}

	@Override
	public PlayerStorage createPlayerStorage() {
		return this.wrapper.createPlayerStorage();
	}

	@Override
	public EventPublisher createEventPublisher() {
		return this.eventPublisherMonitor;
	}

	@Override
	public GameFlow createGameFlow() {
		return this.wrapper.createGameFlow();
	}

	public void setEventPublisher(EventPublisher eventPublisher) {
		this.eventPublisherMonitor.setWrapper(eventPublisher);
	}
	
	public EventPublisherMonitor getEventPublisherMonitor() {
		return eventPublisherMonitor;
	}
}
