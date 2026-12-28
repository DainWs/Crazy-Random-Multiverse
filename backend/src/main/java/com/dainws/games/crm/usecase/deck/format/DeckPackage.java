package com.dainws.games.crm.usecase.deck.format;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** What the zip of a deck has inside, before its cards are known (FORMAT-1). */
class DeckPackage {
	private byte[] json;
	private final Map<String, Boolean> correctImageByName;
	private int unexpectedFiles;
	private boolean hasSounds;

	DeckPackage() {
		this.correctImageByName = new HashMap<>();
	}

	Optional<byte[]> getJson() {
		return Optional.ofNullable(this.json);
	}

	void setJson(byte[] json) {
		this.json = json;
	}

	int countImages() {
		return this.correctImageByName.size();
	}

	boolean hasImage(String fileName) {
		return this.correctImageByName.containsKey(fileName);
	}

	boolean hasCorrectImage(String fileName) {
		return this.correctImageByName.getOrDefault(fileName, false);
	}

	void addCorrectImage(String fileName) {
		this.correctImageByName.put(fileName, true);
	}

	void addWrongImage(String fileName) {
		this.correctImageByName.put(fileName, false);
	}

	int getUnexpectedFiles() {
		return this.unexpectedFiles;
	}

	void addUnexpectedFile() {
		this.unexpectedFiles++;
	}

	boolean hasSounds() {
		return this.hasSounds;
	}

	void addSound() {
		this.hasSounds = true;
	}
}
