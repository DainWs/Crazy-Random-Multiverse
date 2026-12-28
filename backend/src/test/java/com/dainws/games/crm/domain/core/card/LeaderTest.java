package com.dainws.games.crm.domain.core.card;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.builder.CardBuilder;

class LeaderTest {

	@Test
	void testGivenPlacedLeader_whenCanAttack_thenReturnTrue() {
		Leader leader = CardBuilder.buildLeader();

		leader.startPlacementCooldown();

		assertTrue(leader.canAttack());
	}

	@Test
	void testGivenLeader_whenClone_thenCopyHasTheSameCodeAndStatistics() {
		Leader leader = CardBuilder.buildLeader();

		Leader copy = Leader.clone(leader);

		assertEquals(leader.toString(), copy.toString());
	}

	@Test
	void testGivenLeaderWithEquipment_whenClone_thenCopyHasTheStatisticsOfTheLeaderAlone() {
		Leader leader = CardBuilder.buildLeader();
		String leaderAlone = leader.toString();
		leader.equip(CardBuilder.buildEquipment());

		Leader copy = Leader.clone(leader);

		assertEquals(leaderAlone, copy.toString());
	}

	@Test
	void testGivenCopyOfLeader_whenItReceivesDamage_thenTheLeaderKeepsItsHealth() {
		Leader leader = CardBuilder.buildLeader();
		Leader copy = Leader.clone(leader);
		double health = leader.getHealth().getValue().number();

		copy.receiveDamageFrom(CardBuilder.buildLeader());

		assertEquals(health, leader.getHealth().getValue().number());
	}
}
