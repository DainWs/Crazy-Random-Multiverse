package com.dainws.games.crm.domain.core.dealer;

import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.card.Spell;
import com.dainws.games.crm.domain.core.card.Warrior;

public class MemoryDeckPopulator extends AbstractDeckPopulator {

	@Override
	public Deck populate() {
		UploadedDeckBuilder deck = new UploadedDeckBuilder();
		this.addLeaders(deck);
		this.addEquipments(deck);
		this.addWarriors(deck);
		this.addSpells(deck);
		return deck.build();
	}

	private void addLeaders(UploadedDeckBuilder deck) {
		deck.withLeader(0);
		deck.withCard(new Leader(1));
	}

	private void addEquipments(UploadedDeckBuilder deck) {
		deck.withCard(Equipment.builder()
				.withCode(0)
				.withDamageBuff(15)
				.build());

		deck.withCard(Equipment.builder()
				.withCode(1)
				.withDamageBuff(5)
				.build());

		deck.withCard(Equipment.builder()
				.withCode(2)
				.withArmorBuff(5)
				.build());
	}

	private void addWarriors(UploadedDeckBuilder deck) {
		deck.withCard(Warrior.commonWarriorBuilder()
				.withCode(0)
				.withNoneArmor()
				.withPhysicalDamage(5)
				.withHealth(5)
				.build());

		deck.withCard(Warrior.uncommonWarriorBuilder()
				.withCode(1)
				.withNoneArmor()
				.withPhysicalDamage(10)
				.withHealth(10)
				.build());

		deck.withCard(Warrior.uncommonWarriorBuilder()
				.withCode(2)
				.withNoneArmor()
				.withPhysicalDamage(5)
				.withHealth(10)
				.withEquipment(Equipment.builder().withCode(0).withDamageBuff(15).build())
				.build());

		deck.withCard(Warrior.commonWarriorBuilder()
				.withCode(3)
				.withNoneArmor()
				.withPhysicalDamage(5)
				.withHealth(15)
				.build());
	}

	private void addSpells(UploadedDeckBuilder deck) {
		deck.withCard(Spell.newInstance(0l, 1l));
		deck.withCard(Spell.newInstance(1l, 2l));
	}

}
