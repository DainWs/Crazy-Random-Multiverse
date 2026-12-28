package com.dainws.games.crm.usecase.deck.format;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.CardTexts;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.card.WarriorRarity;
import com.dainws.games.crm.domain.core.card.statistics.Armor;
import com.dainws.games.crm.domain.core.card.statistics.ArmorType;
import com.dainws.games.crm.domain.core.card.statistics.Damage;
import com.dainws.games.crm.domain.core.card.statistics.DamageType;
import com.fasterxml.jackson.databind.JsonNode;

/** A card of a deck.json that has already been checked. */
class DeckCard {
	private final JsonNode json;
	private final Map<CardType, Supplier<Card>> creatorByType;

	DeckCard(JsonNode json) {
		this.json = json;
		this.creatorByType = new EnumMap<>(CardType.class);
		this.creatorByType.put(CardType.LEADER, this::createLeader);
		this.creatorByType.put(CardType.WARRIOR, this::createWarrior);
		this.creatorByType.put(CardType.EQUIPMENT, this::createEquipment);
	}

	/** Whether the game can play the card whole (UPLOAD-9). */
	boolean canBeDealt() {
		boolean hasAbility = this.json.has(DeckField.ABILITY_TEXT) || this.json.has(DeckField.ABILITIES);
		boolean hasTrueDamage = DamageType.TRUE.name().equals(this.json.path(DeckField.DAMAGE_TYPE).asText());
		return this.creatorByType.containsKey(this.getType()) && !hasAbility && !hasTrueDamage && !this.hasInfiniteValue();
	}

	private boolean hasInfiniteValue() {
		return JsonRules.isInfinite(this.json.path(DeckField.DAMAGE)) //
				|| JsonRules.isInfinite(this.json.path(DeckField.ARMOR)) //
				|| JsonRules.isInfinite(this.json.path(DeckField.HEALTH));
	}

	private CardType getType() {
		return CardType.valueOf(this.json.get(DeckField.TYPE).textValue());
	}

	/** Only for a card that can be dealt. */
	Card create() {
		String name = this.json.get(DeckField.NAME).textValue();
		String description = this.json.path(DeckField.DESCRIPTION).textValue();

		Card card = this.creatorByType.get(this.getType()).get();
		card.setTexts(new CardTexts(name, description));
		return card;
	}

	private Leader createLeader() {
		return new Leader(this.getCode());
	}

	private Warrior createWarrior() {
		WarriorRarity rarity = WarriorRarity.valueOf(this.json.get(DeckField.RARITY).textValue());
		DamageType damageType = DamageType.valueOf(this.json.get(DeckField.DAMAGE_TYPE).textValue());
		ArmorType armorType = ArmorType.valueOf(this.json.get(DeckField.ARMOR_TYPE).textValue());

		return Warrior.warriorBuilder(rarity) //
				.withCode(this.getCode()) //
				.withDamage(Damage.newInstance(this.getAmount(DeckField.DAMAGE), damageType)) //
				.withArmor(Armor.newInstance(this.getAmount(DeckField.ARMOR), armorType)) //
				.withHealth(this.getAmount(DeckField.HEALTH)) //
				.withAttacksPerTurn(this.getAttacks()) //
				.build();
	}

	private Equipment createEquipment() {
		return Equipment.builder() //
				.withCode(this.getCode()) //
				.withDamage(this.getAmount(DeckField.DAMAGE)) //
				.withArmor(this.getAmount(DeckField.ARMOR)) //
				.withHealth(this.getAmount(DeckField.HEALTH)) //
				.withExtraAttacksPerTurn(this.getAttacks()) //
				.build();
	}

	private long getCode() {
		return this.json.get(DeckField.CODE).longValue();
	}

	private double getAmount(String field) {
		return this.json.get(field).doubleValue();
	}

	/** Equipment without the field adds no attacks. */
	private int getAttacks() {
		return this.json.path(DeckField.ATTACKS).intValue();
	}
}
