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
		this.setAttacksPerTurn(DEFAULT_ATTACKS_PER_TURN);
	}

	@Override
	public void startPlacementCooldown() {
		// BOARD-8: the leader has no cooldown when it is placed
	}

	@Override
	public CardType getType() {
		return CardType.LEADER;
	}

	public static Leader clone(Leader prototype) {
		CardCode cardCode = prototype.getCode();

		Leader leader = new Leader(cardCode.code());
		leader.damage = prototype.getBaseDamage();
		leader.armor = prototype.getBaseArmor();
		leader.health = prototype.getBaseHealth();
		leader.setAttacksPerTurn(prototype.getAttacksPerTurn());
		return leader;
	}
}
