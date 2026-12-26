package com.dainws.games.crm.domain.core.card;

import com.dainws.games.crm.domain.core.card.statistics.Armor;
import com.dainws.games.crm.domain.core.card.statistics.Damage;
import com.dainws.games.crm.domain.core.card.statistics.DamageType;
import com.dainws.games.crm.domain.core.card.statistics.Health;

public class Leader extends Combatant {

	public Leader(long code) {
		super(code);
		this.damage = Damage.newInstance(10, DamageType.PHYSICAL);
		this.health = Health.newInstance(100);
		this.armor = Armor.NONE;
	}

	Leader(LeaderBuilder builder) {
		super(builder.code);
		this.damage = builder.damage;
		this.armor = builder.armor;
		this.health = builder.health;
		this.setAttacksPerTurn(builder.attacksPerTurn);
	}

	@Override
	public void startPlacementCooldown() {
		// BOARD-8: the leader has no cooldown when it is placed
	}

	@Override
	public CardType getType() {
		return CardType.LEADER;
	}

	public static LeaderBuilder builder(long code) {
		return new LeaderBuilder(code);
	}
}
