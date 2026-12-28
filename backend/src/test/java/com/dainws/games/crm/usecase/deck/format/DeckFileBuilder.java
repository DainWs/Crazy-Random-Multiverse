package com.dainws.games.crm.usecase.deck.format;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Makes a .deck. Without changes it follows the format and has a leader, a warrior and a piece of equipment. */
public class DeckFileBuilder {
	public static final long LEADER_CODE = 1;
	public static final long WARRIOR_CODE = 2;
	public static final long EQUIPMENT_CODE = 3;
	private static final String JSON_NAME = "deck.json";

	private final Map<String, byte[]> files;
	private final ObjectNode deck;
	private final ArrayNode cards;

	public DeckFileBuilder() {
		this.files = new LinkedHashMap<>();
		this.deck = new ObjectMapper().createObjectNode();
		this.deck.put("formatVersion", 1).put("name", "Test deck");
		this.deck.putArray("tags").add("BEAST").add("UNDEAD");
		this.cards = this.deck.putArray("cards");

		this.addLeader(LEADER_CODE);
		this.addWarrior(WARRIOR_CODE);
		this.addEquipment(EQUIPMENT_CODE);
	}

	public ObjectNode addLeader(long code) {
		return this.addCard(code, "LEADER");
	}

	public ObjectNode addWarrior(long code) {
		return this.addCard(code, "WARRIOR") //
				.put("rarity", "COMMON") //
				.put("damage", 1.5) //
				.put("armor", 2) //
				.put("health", 10) //
				.put("damageType", "MAGIC") //
				.put("armorType", "MAGIC") //
				.put("attacks", 3);
	}

	public ObjectNode addEquipment(long code) {
		return this.addCard(code, "EQUIPMENT") //
				.put("damage", -0.25) //
				.put("armor", 0) //
				.put("health", 5);
	}

	public ObjectNode addSpell(long code) {
		return this.addCard(code, "SPELL") //
				.put("automatic", true) //
				.put("abilityText", "Heals");
	}

	private ObjectNode addCard(long code, String type) {
		this.withFile("images/" + code, WebpImages.illustration());
		return this.cards.addObject() //
				.put("code", code) //
				.put("type", type) //
				.put("name", "Card " + code);
	}

	/** The object that goes in deck.json, so a test can change it before it builds the file. */
	public ObjectNode getDeck() {
		return this.deck;
	}

	public ArrayNode getCards() {
		return this.cards;
	}

	public ObjectNode getLeader() {
		return (ObjectNode) this.cards.get(0);
	}

	public ObjectNode getWarrior() {
		return (ObjectNode) this.cards.get(1);
	}

	public ObjectNode getEquipment() {
		return (ObjectNode) this.cards.get(2);
	}

	public DeckFileBuilder withFile(String name, byte[] content) {
		this.files.put(name, content);
		return this;
	}

	public DeckFileBuilder withoutFile(String name) {
		this.files.remove(name);
		return this;
	}

	public byte[] build() {
		return this.buildWithJson(this.deck.toString());
	}

	public byte[] buildWithJson(String json) {
		return this.buildWithJson(json.getBytes(StandardCharsets.UTF_8));
	}

	public byte[] buildWithJson(byte[] json) {
		Map<String, byte[]> allFiles = new LinkedHashMap<>();
		allFiles.put(JSON_NAME, json);
		allFiles.putAll(this.files);
		return this.zip(allFiles);
	}

	public byte[] buildWithoutJson() {
		return this.zip(this.files);
	}

	private byte[] zip(Map<String, byte[]> allFiles) {
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		try (ZipOutputStream zip = new ZipOutputStream(output)) {
			for (Map.Entry<String, byte[]> file : allFiles.entrySet()) {
				zip.putNextEntry(new ZipEntry(file.getKey()));
				zip.write(file.getValue());
				zip.closeEntry();
			}
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}

		return output.toByteArray();
	}
}
