package com.dainws.games.crm.controller.events;

import java.util.ArrayList;
import java.util.List;

import com.corundumstudio.socketio.Configuration;
import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;
import com.dainws.games.crm.controller.dto.CommunicationMapper;
import com.dainws.games.crm.controller.dto.response.EventDto;
import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.persistence.memory.MemoryUserRepository;

public class RecordingCommunicationClient extends CommunicationClient {
	private List<SentEvent> sentEvents;
	private List<String> sentChannels;
	private List<Boolean> lockedWhenSent;

	public RecordingCommunicationClient() {
		super(new MemoryUserRepository(), new SocketIOServer(new Configuration()));
		this.sentEvents = new ArrayList<>();
		this.sentChannels = new ArrayList<>();
		this.lockedWhenSent = new ArrayList<>();
	}

	@Override
	public void sendEvent(Player player, EventDto eventDto) {
		this.sentEvents.add(new SentEvent(player, eventDto));
	}

	@Override
	public void sendEvent(SocketIOClient client, Player player, Event event) {
		this.sentEvents.add(new SentEvent(player, new CommunicationMapper().mapToDto(event, player)));
		this.sentChannels.add(GAME_EVENT_CHANNEL);
		this.lockedWhenSent.add(Thread.holdsLock(event.getDetails().getGame()));
	}

	@Override
	public void sendPartyInfo(User to, Party party) {
	}

	@Override
	public void sendPartyInfo(SocketIOClient client, Party party) {
		this.sentChannels.add(PARTY_INFO_CHANNEL);
	}

	@Override
	public void sendUserSynced(SocketIOClient client) {
		this.sentChannels.add(USER_SYNCED_CHANNEL);
	}

	public List<String> getSentChannels() {
		return List.copyOf(this.sentChannels);
	}

	/** Whether the sending thread held the lock of the game, for each state sent to one socket. */
	public List<Boolean> getLockedWhenSent() {
		return List.copyOf(this.lockedWhenSent);
	}

	public List<SentEvent> getSentEvents() {
		return List.copyOf(this.sentEvents);
	}
}
