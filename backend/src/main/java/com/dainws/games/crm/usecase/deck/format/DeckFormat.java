package com.dainws.games.crm.usecase.deck.format;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.WarriorRarity;
import com.dainws.games.crm.domain.core.card.statistics.ArmorType;
import com.dainws.games.crm.domain.core.card.statistics.DamageType;
import com.fasterxml.jackson.databind.JsonNode;

/** The fields of deck.json (FORMAT-4) and of its cards, which depend on their type and on the tags of the deck (FORMAT-5). */
class DeckFormat {
	static final int VERSION = 1;
	static final int MAX_CARDS = 2000;
	private static final int MAX_NAME = 40;
	private static final int MAX_TAGS = 100;
	private static final int MAX_ABILITY_TEXT = 600;
	private static final int MAX_ATTACKS = 99;
	private static final Pattern TAG = Pattern.compile("[A-Z0-9_]{1,20}");

	private final ObjectFormat deck;
	private final ObjectFormat cardOfUnknownType;
	private final Map<CardType, ObjectFormat> cardByType;

	DeckFormat(JsonNode deckJson) {
		this.deck = this.createDeckFormat();
		this.cardOfUnknownType = this.createCommonFormat();

		Predicate<JsonNode> tagsRule = this.createCardTagsRule(deckJson);
		this.cardByType = new EnumMap<>(CardType.class);
		this.cardByType.put(CardType.LEADER, this.createCommonFormat().allow(DeckField.TAGS, tagsRule));
		this.cardByType.put(CardType.WARRIOR, this.createWarriorFormat().allow(DeckField.TAGS, tagsRule));
		this.cardByType.put(CardType.EQUIPMENT, this.createEquipmentFormat());
		this.cardByType.put(CardType.SPELL, this.createSpellFormat());
	}

	private ObjectFormat createDeckFormat() {
		return new ObjectFormat() //
				.require(DeckField.FORMAT_VERSION, JsonRules.whole(VERSION, VERSION)) //
				.require(DeckField.NAME, JsonRules.text(1, MAX_NAME)) //
				.require(DeckField.CARDS, JsonRules.listOf(1, MAX_CARDS, JsonRules.anything())) //
				.allow(DeckField.TAGS, JsonRules.listOf(0, MAX_TAGS, JsonRules.matching(TAG)));
	}

	private ObjectFormat createCommonFormat() {
		int maxDescription = 200;
		return new ObjectFormat() //
				.require(DeckField.CODE, JsonRules.whole(0, Long.MAX_VALUE)) //
				.require(DeckField.TYPE, JsonRules.constantOf(CardType.class)) //
				.require(DeckField.NAME, JsonRules.text(1, MAX_NAME)) //
				.allow(DeckField.DESCRIPTION, JsonRules.text(0, maxDescription)) //
				.allow(DeckField.ABILITY_TEXT, JsonRules.text(0, MAX_ABILITY_TEXT)) //
				.allow(DeckField.ABILITIES, JsonRules.anything()) //
				.allow(DeckField.FRAME, JsonRules.yesOrNo()) //
				.allow(DeckField.SOUNDS, JsonRules.anything());
	}

	private ObjectFormat createWarriorFormat() {
		return this.createCommonFormat() //
				.require(DeckField.RARITY, JsonRules.constantOf(WarriorRarity.class)) //
				.require(DeckField.DAMAGE, JsonRules.amountFromZero()) //
				.require(DeckField.ARMOR, JsonRules.amountFromZero()) //
				.require(DeckField.HEALTH, JsonRules.amountFromZero()) //
				.require(DeckField.DAMAGE_TYPE, JsonRules.constantOf(DamageType.class)) //
				.require(DeckField.ARMOR_TYPE, JsonRules.constantOf(ArmorType.class)) //
				.require(DeckField.ATTACKS, JsonRules.whole(1, MAX_ATTACKS));
	}

	private ObjectFormat createEquipmentFormat() {
		return this.createCommonFormat() //
				.require(DeckField.DAMAGE, JsonRules.amount()) //
				.require(DeckField.ARMOR, JsonRules.amount()) //
				.require(DeckField.HEALTH, JsonRules.amount()) //
				.allow(DeckField.ATTACKS, JsonRules.whole(-MAX_ATTACKS, MAX_ATTACKS));
	}

	private ObjectFormat createSpellFormat() {
		return this.createCommonFormat() //
				.require(DeckField.AUTOMATIC, JsonRules.yesOrNo()) //
				.require(DeckField.ABILITY_TEXT, JsonRules.text(0, MAX_ABILITY_TEXT));
	}

	private Predicate<JsonNode> createCardTagsRule(JsonNode deckJson) {
		Set<String> tags = new HashSet<>();
		for (JsonNode tag : deckJson.path(DeckField.TAGS)) {
			tags.add(tag.asText());
		}

		return JsonRules.listOf(0, Integer.MAX_VALUE, JsonRules.anyOf(tags));
	}

	ObjectFormat ofDeck() {
		return this.deck;
	}

	/** A card whose type is not known is only checked in what every card has. */
	ObjectFormat ofCard(JsonNode card) {
		if (!this.cardOfUnknownType.isRight(card, DeckField.TYPE)) {
			return this.cardOfUnknownType;
		}

		CardType type = CardType.valueOf(card.get(DeckField.TYPE).textValue());
		return this.cardByType.get(type);
	}
}
