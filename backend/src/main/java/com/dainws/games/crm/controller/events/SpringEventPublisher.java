package com.dainws.games.crm.controller.events;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.dainws.games.crm.controller.dto.CommunicationMapper;
import com.dainws.games.crm.controller.dto.response.EventDto;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.event.EventDetails;
import com.dainws.games.crm.domain.core.event.EventPublisher;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.persistence.memory.MemoryEventSequence;

@Component
public class SpringEventPublisher implements EventPublisher {

	private ApplicationEventPublisher applicationEventPublisher;
	private MemoryEventSequence eventSequence;
	private CommunicationClient communicationClient;

	public SpringEventPublisher(ApplicationEventPublisher applicationEventPublisher, MemoryEventSequence eventSequence,
			CommunicationClient communicationClient) {
		this.applicationEventPublisher = applicationEventPublisher;
		this.eventSequence = eventSequence;
		this.communicationClient = communicationClient;
	}

	@Override
	public void publish(EventCode code) {
		this.publish(code, new EventDetails(null));
	}

	@Override
	public void publish(EventCode code, EventDetails details) {
		this.publish(new Event(code, details));
	}

	@Override
	public void publish(Event event) {
		event.setSequence(this.eventSequence.next(event.getGameCode()));
		// Sent before the game reacts, so the events of the reaction reach the clients after their cause (CON-22)
		this.sendToEachPlayer(event);
		this.applicationEventPublisher.publishEvent(event);
	}

	private void sendToEachPlayer(Event event) {
		CommunicationMapper mapper = new CommunicationMapper();

		for (Player player : event.getDetails().getGame().getPlayers()) {
			EventDto eventDto = mapper.mapToDto(event, player);
			this.communicationClient.sendEvent(player, eventDto);
		}
	}
}
