package com.dainws.games.crm.domain.core.card;

import com.dainws.games.crm.domain.core.card.statistics.Armor;
import com.dainws.games.crm.domain.core.card.statistics.Damage;
import com.dainws.games.crm.domain.core.card.statistics.DamageType;
import com.dainws.games.crm.domain.core.card.statistics.Health;
import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;

public class Leader extends Combatant {

	public Leader(long code) {
		super(code);
		this.damage = Damage.newInstance(10, DamageType.PHYSICAL);
		this.health = Health.newInstance(100);
		this.armor = Armor.NONE;
		this.setBaseAttacksPerTurn(DEFAULT_ATTACKS_PER_TURN);
	}

	@Override
	public void startPlacementCooldown() {
		// BOARD-8: the leader has no cooldown when it is placed
	}

	@Override
	public CardType getType() {
		return CardType.LEADER;
	}

	/** Every leader has the same values, so a copy only takes its code and its equipment (CARD-6, CARD-10). */
	@Override
	public Leader copy() {
		CardCode cardCode = this.getCode();
		Leader leader = new Leader(cardCode.code());
		leader.setTexts(this.getTexts());

		for (Equipment piece : this.getEquipment()) {
			leader.equip(piece.copy());
		}

		return leader;
	}
}
