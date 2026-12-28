package com.dainws.games.crm.usecase.deck.format;

import java.util.HashSet;
import java.util.Set;

import com.dainws.games.crm.domain.core.card.CardType;
import com.fasterxml.jackson.databind.JsonNode;

/** Checks one deck and gathers everything wrong in it instead of stopping at the first problem (UPLOAD-3, CON-40). */
class DeckChecker {
	private final DeckPackage deckPackage;
	private final JsonNode deckJson;
	private final DeckFormat format;
	private final DeckProblems problems;
	private final Set<Long> cardCodes;
	private int imagesOfCards;
	private boolean hasSoundsInCards;

	DeckChecker(DeckPackage deckPackage, JsonNode deckJson) {
		this.deckPackage = deckPackage;
		this.deckJson = deckJson;
		this.format = new DeckFormat(deckJson);
		this.problems = new DeckProblems();
		this.cardCodes = new HashSet<>();
	}

	DeckProblems findProblems() {
		ObjectFormat deckFormat = this.format.ofDeck();
		for (DeckProblemReason reason : deckFormat.findProblemsOf(this.deckJson)) {
			this.problems.addOfFile(reason);
		}

		// Without a right list of cards nobody knows which images belong to the deck
		if (deckFormat.isRight(this.deckJson, DeckField.CARDS)) {
			this.checkCards();
		}

		this.checkSounds();
		this.checkUnexpectedFiles(this.deckPackage.getUnexpectedFiles());
		return this.problems;
	}

	private void checkCards() {
		for (JsonNode card : this.deckJson.get(DeckField.CARDS)) {
			this.checkCard(card);
		}

		this.checkUnexpectedFiles(this.deckPackage.countImages() - this.imagesOfCards);
	}

	private void checkCard(JsonNode card) {
		ObjectFormat cardFormat = this.format.ofCard(card);
		boolean hasRightCode = cardFormat.isRight(card, DeckField.CODE);
		boolean hasRightName = cardFormat.isRight(card, DeckField.NAME);

		for (DeckProblemReason reason : this.findProblemsOf(card, cardFormat)) {
			DeckProblem problem = new DeckProblem(reason);
			if (hasRightCode) {
				problem.setCardCode(card.get(DeckField.CODE).asText());
			}
			if (hasRightName) {
				problem.setCardName(card.get(DeckField.NAME).textValue());
			}
			this.problems.addOfCard(problem);
		}
	}

	private Set<DeckProblemReason> findProblemsOf(JsonNode card, ObjectFormat cardFormat) {
		Set<DeckProblemReason> reasons = cardFormat.findProblemsOf(card);
		if (!card.isObject()) {
			reasons.clear();
			reasons.add(DeckProblemReason.WRONG_VALUE);
		}

		if (!cardFormat.isRight(card, DeckField.TYPE)) {
			// Which fields the card can have depends on its type
			reasons.remove(DeckProblemReason.UNKNOWN_FIELD);
		} else if (this.isWarriorWithoutLife(card, cardFormat)) {
			reasons.add(DeckProblemReason.WRONG_VALUE);
		}

		if (card.has(DeckField.SOUNDS)) {
			this.hasSoundsInCards = true;
		}

		if (cardFormat.isRight(card, DeckField.CODE)) {
			this.checkCode(card, reasons);
		}

		return reasons;
	}

	/** CARD-9 */
	private boolean isWarriorWithoutLife(JsonNode card, ObjectFormat cardFormat) {
		boolean isWarrior = CardType.WARRIOR.name().equals(card.get(DeckField.TYPE).textValue());
		if (!isWarrior || !cardFormat.isRight(card, DeckField.HEALTH) || !cardFormat.isRight(card, DeckField.ARMOR)) {
			return false;
		}

		return !JsonRules.isPositive(card.get(DeckField.HEALTH)) && !JsonRules.isPositive(card.get(DeckField.ARMOR));
	}

	private void checkCode(JsonNode card, Set<DeckProblemReason> reasons) {
		long code = card.get(DeckField.CODE).longValue();

		if (this.cardCodes.add(code)) {
			this.checkImage(DeckImageKind.ILLUSTRATION.getFileNameOf(code), reasons);
			this.checkBorder(card, code, reasons);
		} else {
			reasons.add(DeckProblemReason.REPEATED_CODE);
		}
	}

	private void checkBorder(JsonNode card, long code, Set<DeckProblemReason> reasons) {
		if (card.path(DeckField.FRAME).asBoolean()) {
			this.checkImage(DeckImageKind.BORDER.getFileNameOf(code), reasons);
		}
	}

	private void checkImage(String fileName, Set<DeckProblemReason> reasons) {
		if (!this.deckPackage.hasImage(fileName)) {
			reasons.add(DeckProblemReason.MISSING_IMAGE);
			return;
		}

		this.imagesOfCards++;
		if (!this.deckPackage.hasCorrectImage(fileName)) {
			reasons.add(DeckProblemReason.WRONG_IMAGE);
		}
	}

	private void checkSounds() {
		if (this.hasSoundsInCards || this.deckPackage.hasSounds()) {
			this.problems.addOfFile(DeckProblemReason.SOUNDS_NOT_SUPPORTED);
		}
	}

	private void checkUnexpectedFiles(int amount) {
		for (int i = 0; i < amount; i++) {
			this.problems.addOfFile(DeckProblemReason.UNEXPECTED_FILE);
		}
	}
}
