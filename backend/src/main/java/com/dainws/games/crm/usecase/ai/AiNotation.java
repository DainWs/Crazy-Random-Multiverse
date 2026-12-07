package com.dainws.games.crm.usecase.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.player.PlayerCode;

/** How the slots and the cards are written in the menu and in the answer (AI-9): "1-0", "player@1-0" and "WARRIOR:5". */
public class AiNotation {
	private final String slotSeparator;
	private final String cardSeparator;
	private final String targetSeparator;
	private final int partsOfAPair;

	public AiNotation() {
		this.slotSeparator = "-";
		this.cardSeparator = ":";
		this.targetSeparator = "@";
		this.partsOfAPair = 2;
	}

	public String encodeSlot(Coordinate coordinate) {
		return coordinate.getRow() + slotSeparator + coordinate.getColumn();
	}

	public String encodeTarget(PlayerCode playerCode, Coordinate coordinate) {
		return playerCode.getCode() + targetSeparator + this.encodeSlot(coordinate);
	}

	public String encodeCard(CardCode cardCode) {
		return cardCode.type().name() + cardSeparator + cardCode.codeText();
	}

	public List<String> encodeSlots(List<Coordinate> coordinates) {
		return coordinates.stream() //
				.map(this::encodeSlot) //
				.toList();
	}

	public List<String> encodeCards(List<CardCode> cardCodes) {
		return cardCodes.stream() //
				.map(this::encodeCard) //
				.toList();
	}

	public List<String> encodeTargets(Map<PlayerCode, List<Coordinate>> targets) {
		List<String> encodedTargets = new ArrayList<>();
		for (Map.Entry<PlayerCode, List<Coordinate>> rival : targets.entrySet()) {
			for (Coordinate coordinate : rival.getValue()) {
				encodedTargets.add(this.encodeTarget(rival.getKey(), coordinate));
			}
		}

		return encodedTargets;
	}

	public Coordinate decodeSlot(String text) {
		String[] parts = text.split(slotSeparator, -1);
		if (parts.length != partsOfAPair) {
			throw new IllegalArgumentException("The slot %s is not <row>-<column>".formatted(text));
		}

		return new Coordinate(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
	}

	public PlayerCode decodeTargetPlayer(String text) {
		int separatorIndex = this.findTargetSeparator(text);
		return PlayerCode.from(text.substring(0, separatorIndex));
	}

	public Coordinate decodeTargetSlot(String text) {
		int separatorIndex = this.findTargetSeparator(text);
		return this.decodeSlot(text.substring(separatorIndex + targetSeparator.length()));
	}

	public CardCode decodeCard(String text) {
		String[] parts = text.split(cardSeparator, -1);
		if (parts.length != partsOfAPair) {
			throw new IllegalArgumentException("The card %s is not <TYPE>:<code>".formatted(text));
		}

		return CardCode.from(parts[1], CardType.valueOf(parts[0]));
	}

	private int findTargetSeparator(String text) {
		int separatorIndex = text.indexOf(targetSeparator);
		if (separatorIndex < 0) {
			throw new IllegalArgumentException("The target %s is not <player>@<row>-<column>".formatted(text));
		}

		return separatorIndex;
	}
}
