package com.dainws.games.crm.usecase.deck.format;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import com.fasterxml.jackson.databind.JsonNode;

/** The fields that an object of deck.json has, each one with the values it admits. */
class ObjectFormat {
	private final Map<String, Predicate<JsonNode>> ruleByField;
	private final Set<String> requiredFields;

	ObjectFormat() {
		this.ruleByField = new HashMap<>();
		this.requiredFields = new HashSet<>();
	}

	ObjectFormat require(String field, Predicate<JsonNode> rule) {
		this.requiredFields.add(field);
		return this.allow(field, rule);
	}

	ObjectFormat allow(String field, Predicate<JsonNode> rule) {
		this.ruleByField.put(field, rule);
		return this;
	}

	boolean isRight(JsonNode object, String field) {
		return object.has(field) && this.ruleByField.get(field).test(object.get(field));
	}

	/** What is wrong in the object, each reason once however many fields have it. */
	Set<DeckProblemReason> findProblemsOf(JsonNode object) {
		Set<DeckProblemReason> reasons = EnumSet.noneOf(DeckProblemReason.class);

		Iterator<String> fields = object.fieldNames();
		while (fields.hasNext()) {
			this.addProblemOf(object, fields.next(), reasons);
		}

		for (String field : this.requiredFields) {
			if (!object.has(field)) {
				reasons.add(DeckProblemReason.MISSING_FIELD);
			}
		}

		return reasons;
	}

	private void addProblemOf(JsonNode object, String field, Set<DeckProblemReason> reasons) {
		if (!this.ruleByField.containsKey(field)) {
			reasons.add(DeckProblemReason.UNKNOWN_FIELD);
		} else if (!this.isRight(object, field)) {
			reasons.add(DeckProblemReason.WRONG_VALUE);
		}
	}
}
