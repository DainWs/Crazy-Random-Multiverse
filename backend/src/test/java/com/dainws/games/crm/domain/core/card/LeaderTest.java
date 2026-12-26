package com.dainws.games.crm.domain.core.card;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.builder.CardBuilder;
import com.dainws.games.crm.domain.core.card.statistics.Armor;
import com.dainws.games.crm.domain.core.card.statistics.Damage;
import com.dainws.games.crm.domain.core.card.statistics.DamageType;
import com.dainws.games.crm.domain.core.card.statistics.Health;

class LeaderTest {

	private static final long CODE = 1L;

	@Test
	void testGivenPlacedLeader_whenCanAttack_thenReturnTrue() {
		Leader leader = CardBuilder.buildLeader();

		leader.startPlacementCooldown();

		assertTrue(leader.canAttack());
	}

	// BOARD-9
	@Test
	void testGivenLeaderWithTwoAttacks_whenItAttacksOnce_thenItCanAttackAgain() {
		Leader leader = Leader.builder(CODE)
				.withDamage(Damage.newInstance(5, DamageType.MAGIC))
				.withArmor(Armor.NONE)
				.withHealth(Health.newInstance(30))
				.withAttacksPerTurn(2)
				.build();

		CardBuilder.buildLeader().receiveDamageFrom(leader);

		assertTrue(leader.canAttack());
	}
}
