package com.dainws.games.crm.controller.events;

import org.springframework.core.Ordered;

/**
 * The game reacts to an event before the other listeners, which only schedule work.
 */
public final class EventListenerOrder {

	public static final int REACT = Ordered.HIGHEST_PRECEDENCE;

	private EventListenerOrder() {
	}
}
