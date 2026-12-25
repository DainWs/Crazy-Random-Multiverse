package com.dainws.games.crm.usecase.communication;

import java.util.Optional;

import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.event.EventCode;

/** The event that gives the state of a game to a socket that has just been bound (CON-23). */
public enum StateEvent {
	LOADING(Status.LOADING, EventCode.GAME_LOADING),
	IN_PROGRESS(Status.IN_PROGRESS, EventCode.GAME_SYNC);

	private final Status status;
	private final EventCode eventCode;

	StateEvent(Status status, EventCode eventCode) {
		this.status = status;
		this.eventCode = eventCode;
	}

	public EventCode getEventCode() {
		return this.eventCode;
	}

	/** Empty when the game has no state to send, because it has not started to load or it has ended. */
	public static Optional<StateEvent> from(Status status) {
		for (StateEvent stateEvent : values()) {
			if (stateEvent.status == status) {
				return Optional.of(stateEvent);
			}
		}

		return Optional.empty();
	}
}
