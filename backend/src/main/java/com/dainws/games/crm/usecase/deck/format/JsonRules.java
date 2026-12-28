package com.dainws.games.crm.usecase.deck.format;

import java.math.BigDecimal;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.fasterxml.jackson.databind.JsonNode;

/** What a value of deck.json can be (FORMAT-4 to FORMAT-6). */
class JsonRules {
	static final String INFINITE = "INFINITE";
	private static final BigDecimal MAX_AMOUNT = BigDecimal.valueOf(1_000_000);
	private static final int MAX_DECIMALS = 2;

	private JsonRules() {
	}

	static Predicate<JsonNode> anything() {
		return value -> true;
	}

	static Predicate<JsonNode> yesOrNo() {
		return JsonNode::isBoolean;
	}

	static Predicate<JsonNode> text(int minCharacters, int maxCharacters) {
		return value -> value.isTextual() && isBetween(countCharacters(value), minCharacters, maxCharacters) && isUnicode(value);
	}

	private static long countCharacters(JsonNode text) {
		return text.textValue().codePoints().count();
	}

	/** JSON can write half of a character, and a text with it cannot be sent in UTF-8 to anybody. */
	private static boolean isUnicode(JsonNode text) {
		return text.textValue().codePoints().noneMatch(character -> Character.getType(character) == Character.SURROGATE);
	}

	static Predicate<JsonNode> matching(Pattern pattern) {
		return value -> value.isTextual() && pattern.matcher(value.textValue()).matches();
	}

	static Predicate<JsonNode> anyOf(Set<String> texts) {
		return value -> value.isTextual() && texts.contains(value.textValue());
	}

	static Predicate<JsonNode> constantOf(Class<? extends Enum<?>> enumClass) {
		Set<String> names = Stream.of(enumClass.getEnumConstants()) //
				.map(Enum::name) //
				.collect(Collectors.toSet());
		return anyOf(names);
	}

	static Predicate<JsonNode> whole(long min, long max) {
		return value -> value.isIntegralNumber() && value.canConvertToLong() && isBetween(value.longValue(), min, max);
	}

	private static boolean isBetween(long number, long min, long max) {
		return number >= min && number <= max;
	}

	static Predicate<JsonNode> listOf(int minItems, int maxItems, Predicate<JsonNode> itemRule) {
		return value -> isListWith(value, minItems, maxItems) && hasOnly(value, itemRule);
	}

	private static boolean isListWith(JsonNode value, int minItems, int maxItems) {
		return value.isArray() && isBetween(value.size(), minItems, maxItems);
	}

	private static boolean hasOnly(JsonNode list, Predicate<JsonNode> itemRule) {
		for (JsonNode item : list) {
			if (!itemRule.test(item)) {
				return false;
			}
		}

		return true;
	}

	static Predicate<JsonNode> amount() {
		return value -> isInfinite(value) || isFiniteAmount(value);
	}

	static Predicate<JsonNode> amountFromZero() {
		return amount().and(value -> isInfinite(value) || value.decimalValue().signum() >= 0);
	}

	private static boolean isFiniteAmount(JsonNode value) {
		// A number that is too big for a double is read as an infinite one, which has no decimal value
		if (!value.isNumber() || !Double.isFinite(value.doubleValue())) {
			return false;
		}

		BigDecimal number = value.decimalValue().stripTrailingZeros();
		return number.abs().compareTo(MAX_AMOUNT) <= 0 && number.scale() <= MAX_DECIMALS;
	}

	static boolean isInfinite(JsonNode value) {
		return value.isTextual() && INFINITE.equals(value.textValue());
	}

	static boolean isPositive(JsonNode amount) {
		return isInfinite(amount) || amount.decimalValue().signum() > 0;
	}
}
