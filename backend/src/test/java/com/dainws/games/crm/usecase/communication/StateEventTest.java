package com.dainws.games.crm.usecase.communication;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.event.EventCode;

class StateEventTest {

	// CON-23
	@Test
	void testGivenLoading_whenFrom_thenTheEventIsGameLoading() {
		assertEquals(EventCode.GAME_LOADING, StateEvent.from(Status.LOADING).get().getEventCode());
	}

	// CON-23
	@Test
	void testGivenInProgress_whenFrom_thenTheEventIsGameSync() {
		assertEquals(EventCode.GAME_SYNC, StateEvent.from(Status.IN_PROGRESS).get().getEventCode());
	}

	// CON-23
	@ParameterizedTest
	@EnumSource(value = Status.class, names = { "LOADING", "IN_PROGRESS" }, mode = EnumSource.Mode.EXCLUDE)
	void testGivenAnotherStatus_whenFrom_thenThereIsNoEvent(Status status) {
		assertEquals(Optional.empty(), StateEvent.from(status));
	}
}
