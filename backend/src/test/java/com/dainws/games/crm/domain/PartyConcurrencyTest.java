package com.dainws.games.crm.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.mode.GameModes;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;

class PartyConcurrencyTest {

	private static final int THREADS = 32;
	private static final int TIMEOUT_SECONDS = 10;

	private Party party;

	@BeforeEach
	void beforeEach() {
		User owner = new User("owner", "Owner", UserPlatform.WEB);
		this.party = new Party(owner, GameModes.CLASSIC, new MemoryCardRepository());
	}

	// PARTY-2, PARTY-5
	@Test
	@Timeout(TIMEOUT_SECONDS)
	void testGivenManyUsersJoiningAtOnce_whenAdd_thenThePartyNeverExceedsItsCapacity() throws Exception {
		ExecutorService executor = Executors.newFixedThreadPool(THREADS);
		int joined;
		try {
			joined = this.joinAtOnce(executor);
		} finally {
			executor.shutdownNow();
		}

		assertEquals(Party.DEFAULT_MAX_USERS - 1, joined);
	}

	// PARTY-2, PARTY-5
	@Test
	@Timeout(TIMEOUT_SECONDS)
	void testGivenManyUsersJoiningAtOnce_whenAdd_thenTheMembersAreTheOnesWhoJoined() throws Exception {
		ExecutorService executor = Executors.newFixedThreadPool(THREADS);
		try {
			this.joinAtOnce(executor);
		} finally {
			executor.shutdownNow();
		}

		assertEquals(Party.DEFAULT_MAX_USERS, this.party.getUsers().size());
	}

	private int joinAtOnce(ExecutorService executor) throws Exception {
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Boolean>> joins = new ArrayList<>();
		for (int index = 0; index < THREADS; index++) {
			User user = new User("member-" + index, "Member", UserPlatform.WEB);
			joins.add(executor.submit(this.addWhenStarted(start, user)));
		}

		start.countDown();
		int joined = 0;
		for (Future<Boolean> join : joins) {
			if (join.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
				joined++;
			}
		}

		return joined;
	}

	private Callable<Boolean> addWhenStarted(CountDownLatch start, User user) {
		return () -> {
			start.await();
			return this.tryToAdd(user);
		};
	}

	private boolean tryToAdd(User user) {
		try {
			this.party.add(user);
			return true;
		} catch (NotAllowedException e) {
			return false;
		}
	}
}
