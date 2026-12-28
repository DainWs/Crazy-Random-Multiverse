package com.dainws.games.crm.usecase.deck.format;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.util.unit.DataSize;

import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.card.CardTexts;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.exception.DeckExceptionCode;
import com.dainws.games.crm.usecase.exception.DeckException;
import com.fasterxml.jackson.databind.node.ObjectNode;

class DeckReaderTest {

	private static final String LEADER_IMAGE = "images/1";
	private static final String WARRIOR_IMAGE = "images/2";
	private static final String WARRIOR_BORDER = "frames/2";
	private static final int MAX_IMAGE_BYTES = 1024 * 1024;

	DeckReader reader;
	DeckFileBuilder file;

	@BeforeEach
	void beforeEach() {
		this.reader = new DeckReader();
		this.reader.setMaxSize(DataSize.ofMegabytes(500));
		this.file = new DeckFileBuilder();
	}

	// FORMAT-4
	@Test
	void testGivenRightDeck_whenRead_thenReturnItsName() throws IOException {
		DeckContent content = this.read(this.file.build());

		assertEquals("Test deck", content.getName());
	}

	// FORMAT-5, FORMAT-6
	@Test
	void testGivenRightDeck_whenRead_thenReturnItsCardsWithTheirValues() throws IOException {
		DeckContent content = this.read(this.file.build());

		List<String> cards = content.getCards().stream() //
				.map(Card::toString) //
				.toList();
		assertEquals(List.of( //
				"leader.1[DMG=PHYSICAL 10.0,ARM=PHYSICAL 0.0,HP=100.0/100.0,EQUIPMENT=]", //
				"warrior.2[DMG=MAGIC 1.5,ARM=MAGIC 2.0,HP=10.0/10.0,EQUIPMENT=]", //
				"equipment.3[DMG=-0.25,ARM=0.0,HP=5.0,ATTACKS=0]"), cards);
	}

	// CON-41
	@Test
	void testGivenCardWithItsTexts_whenRead_thenTheCardHasThem() throws IOException {
		this.file.getWarrior().put("name", "Dragon").put("description", "It sleeps");

		CardTexts texts = this.findWarrior(this.read(this.file.build())).getTexts().orElseThrow();

		assertEquals("Dragon: It sleeps", texts.getName() + ": " + texts.getDescription().orElseThrow());
	}

	// FORMAT-7
	@Test
	void testGivenTextsWithMarkupAndParameters_whenRead_thenTheyAreNotChanged() throws IOException {
		this.file.getWarrior().put("name", "<b>{name}</b> @:leader | %s").put("description", "<img src=x> &amp; {{ 0 }}");

		CardTexts texts = this.findWarrior(this.read(this.file.build())).getTexts().orElseThrow();

		assertEquals("<b>{name}</b> @:leader | %s: <img src=x> &amp; {{ 0 }}",
				texts.getName() + ": " + texts.getDescription().orElseThrow());
	}

	// CON-41
	@Test
	void testGivenCardWithoutDescription_whenRead_thenItsTextsHaveNone() throws IOException {
		this.file.getWarrior().remove("description");

		CardTexts texts = this.findWarrior(this.read(this.file.build())).getTexts().orElseThrow();

		assertTrue(texts.getDescription().isEmpty());
	}

	// BOARD-9
	@Test
	void testGivenRightDeck_whenRead_thenTheWarriorHasItsAttacksPerTurn() throws IOException {
		Warrior warrior = (Warrior) this.read(this.file.build()).getCards().get(1);

		assertEquals(3, warrior.getAttacksPerTurn());
	}

	// EQUIP-9
	@Test
	void testGivenEquipmentWithAttacks_whenRead_thenItAddsThem() throws IOException {
		this.file.getEquipment().put("attacks", -2);

		Equipment equipment = (Equipment) this.read(this.file.build()).getCards().get(2);

		assertEquals(-2, equipment.getExtraAttacksPerTurn());
	}

	// FORMAT-1
	@Test
	void testGivenImagesBeforeTheData_whenRead_thenTheDeckIsAccepted() throws IOException {
		byte[] json = this.file.getDeck().toString().getBytes(StandardCharsets.UTF_8);
		byte[] deck = this.file.withFile("deck.json", json).buildWithoutJson();

		assertEquals(3, this.read(deck).getCards().size());
	}

	// FORMAT-4 to FORMAT-6
	@ParameterizedTest
	@MethodSource("changesThatFollowTheFormat")
	void testGivenValueInTheLimitOfItsField_whenRead_thenTheDeckIsAccepted(Consumer<DeckFileBuilder> change)
			throws IOException {
		change.accept(this.file);

		assertEquals("Test deck", this.read(this.file.build()).getName());
	}

	// UPLOAD-9
	@ParameterizedTest
	@MethodSource("changesOfCardsThatCannotBeDealt")
	void testGivenCardThatTheGameCannotPlayWhole_whenRead_thenItIsNotAmongTheCards(Consumer<DeckFileBuilder> change)
			throws IOException {
		change.accept(this.file);

		List<Long> codes = this.read(this.file.build()).getCards().stream() //
				.map(card -> card.getCode().code()) //
				.toList();

		assertEquals(List.of(DeckFileBuilder.LEADER_CODE), codes);
	}

	// CON-40, FORMAT-1, FORMAT-8
	@ParameterizedTest
	@MethodSource("changesWithAProblemOfTheFile")
	void testGivenProblemOfTheWholeFile_whenRead_thenItHasNoCard(Consumer<DeckFileBuilder> change, DeckProblemReason expected) {
		change.accept(this.file);

		assertEquals(List.of("null " + expected), this.readProblems(this.file.build()));
	}

	// CON-40
	@ParameterizedTest
	@MethodSource("changesWithAProblemOfTheWarrior")
	void testGivenProblemOfACard_whenRead_thenItHasTheCodeOfThatCard(
			Consumer<DeckFileBuilder> change, DeckProblemReason expected) {
		change.accept(this.file);

		assertEquals(List.of("2 " + expected), this.readProblems(this.file.build()));
	}

	// FORMAT-9
	@ParameterizedTest
	@MethodSource("filesThatCannotBeRead")
	void testGivenFileThatCannotBeRead_whenRead_thenThatIsTheOnlyProblem(byte[] deck) {
		assertEquals(List.of("null UNREADABLE"), this.readProblems(deck));
	}

	// FORMAT-4
	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"formatVersion\":2}", "{\"formatVersion\":\"1\"}", "{\"formatVersion\":1.0}" })
	void testGivenUnknownVersion_whenRead_thenThatIsTheOnlyProblem(String json) {
		byte[] deck = this.file.buildWithJson(json);

		assertEquals(List.of("null UNKNOWN_VERSION"), this.readProblems(deck));
	}

	// FORMAT-9
	@Test
	void testGivenAbilitiesWithTheDeepestNestingAllowed_whenRead_thenTheDeckIsAccepted() throws IOException {
		// The deck, the list of cards and the card are the other three levels
		byte[] deck = this.buildWithAbilities("[".repeat(29) + "]".repeat(29));

		assertEquals("Test deck", this.read(deck).getName());
	}

	// FORMAT-6
	@ParameterizedTest
	@ValueSource(strings = { "1e400", "-1e400", "1e999999999", "1e-999999999", "10000000000000000000000" })
	void testGivenNumberFarOutOfTheLimits_whenRead_thenItsValueIsWrong(String number) {
		String json = this.file.getDeck().toString().replace("1.5", number);

		assertEquals(List.of("2 WRONG_VALUE"), this.readProblems(this.file.buildWithJson(json)));
	}

	// FORMAT-5
	@Test
	void testGivenNameWithHalfACharacter_whenRead_thenItsValueIsWrong() {
		String json = this.file.getDeck().toString().replace("Card 2", "\\uD83D");

		assertEquals(List.of("2 WRONG_VALUE"), this.readProblems(this.file.buildWithJson(json)));
	}

	// CON-40
	@Test
	void testGivenCardWithoutRightName_whenRead_thenTheProblemHasNoName() {
		this.file.getWarrior().put("name", "");

		DeckProblem problem = this.readRejection(this.file.build()).getFirst().get(0);

		assertTrue(problem.getCardName().isEmpty());
	}

	// CON-40
	@Test
	void testGivenCardWithRightName_whenRead_thenTheProblemHasIt() {
		this.file.getWarrior().put("attacks", 0);

		DeckProblem problem = this.readRejection(this.file.build()).getFirst().get(0);

		assertEquals("Card 2", problem.getCardName().orElseThrow());
	}

	// CON-40
	@Test
	void testGivenCardWithoutRightCode_whenRead_thenTheProblemHasNoCode() {
		this.file.withoutFile(WARRIOR_IMAGE).getWarrior().put("code", -1);

		assertEquals(List.of("null WRONG_VALUE"), this.readProblems(this.file.build()));
	}

	// CON-40
	@Test
	void testGivenProblemsOfSeveralKinds_whenRead_thenTheOnesOfTheFileGoFirstAndTheCardsInTheirOrder() {
		this.file.withoutFile(LEADER_IMAGE).withFile("readme.txt", new byte[1]);
		this.file.getWarrior().put("attacks", 0).put("color", "RED");

		assertEquals(List.of("null UNEXPECTED_FILE", "1 MISSING_IMAGE", "2 UNKNOWN_FIELD", "2 WRONG_VALUE"), //
				this.readProblems(this.file.build()));
	}

	// CON-40
	@Test
	void testGivenSeveralUnexpectedFiles_whenRead_thenEachOneIsAProblem() {
		this.file.withFile("readme.txt", new byte[1]).withFile("images/9", WebpImages.illustration());

		assertEquals(List.of("null UNEXPECTED_FILE", "null UNEXPECTED_FILE"), this.readProblems(this.file.build()));
	}

	// FORMAT-1
	@Test
	void testGivenSoundsInTheZipAndInACard_whenRead_thenTheyAreASingleProblem() {
		this.file.withFile("sounds/2/put-1", new byte[1]).withFile("sounds/2/put-2", new byte[1]);
		this.file.getWarrior().putObject("sounds").put("put", 2);

		assertEquals(List.of("null SOUNDS_NOT_SUPPORTED"), this.readProblems(this.file.build()));
	}

	// FORMAT-1
	@Test
	void testGivenRepeatedFile_whenRead_thenItIsAnUnexpectedFile() {
		byte[] deck = this.file.withFile("images/8", WebpImages.illustration()).build();
		String text = new String(deck, StandardCharsets.ISO_8859_1).replace("images/8", LEADER_IMAGE);

		byte[] deckWithRepeatedFile = text.getBytes(StandardCharsets.ISO_8859_1);

		assertEquals(List.of("null UNEXPECTED_FILE"), this.readProblems(deckWithRepeatedFile));
	}

	// FORMAT-2
	@Test
	void testGivenZipThatUnpacksToMoreThanTheMaximum_whenRead_thenItIsTooLarge() {
		this.reader.setMaxSize(DataSize.ofKilobytes(100));
		byte[] deck = this.file.withFile("readme.txt", new byte[200 * 1024]).build();

		DeckException exception = assertThrows(DeckException.class, () -> this.read(deck));

		assertEquals(DeckExceptionCode.TOO_LARGE, exception.getCode());
	}

	// FORMAT-2
	@Test
	void testGivenZipThatUnpacksToMoreThanItDeclares_whenRead_thenItIsTooLarge() {
		this.reader.setMaxSize(DataSize.ofKilobytes(100));
		byte[] deck = this.file.withFile("readme.txt", new byte[200 * 1024]).build();
		this.declareOneByteInLastFile(deck);

		DeckException exception = assertThrows(DeckException.class, () -> this.read(deck));

		assertEquals(DeckExceptionCode.TOO_LARGE, exception.getCode());
	}

	static Stream<Consumer<DeckFileBuilder>> changesThatFollowTheFormat() {
		return Stream.of( //
				file -> file.getDeck().remove("tags"), //
				file -> addSpellsUntil(2000, file), //
				file -> file.getWarrior().put("name", "\uD83D\uDC32".repeat(40)), //
				file -> file.getWarrior().put("description", "a".repeat(200)), //
				file -> file.getWarrior().put("abilityText", "a".repeat(600)), //
				file -> file.getWarrior().putArray("tags").add("BEAST"), //
				file -> file.getWarrior().put("damage", 1_000_000).put("armor", 0.01), //
				file -> file.getWarrior().put("health", 0), //
				file -> file.getWarrior().put("attacks", 99), //
				file -> file.getWarrior().put("frame", false), //
				file -> file.withFile(WARRIOR_BORDER, WebpImages.border()).getWarrior().put("frame", true), //
				file -> file.getEquipment().put("health", -1_000_000).put("attacks", -99), //
				file -> file.withFile("images/" + Long.MAX_VALUE, WebpImages.illustration()).addSpell(Long.MAX_VALUE), //
				file -> file.withFile(WARRIOR_IMAGE, Arrays.copyOf(WebpImages.illustration(), MAX_IMAGE_BYTES)));
	}

	/** The deck has already the cards 1 to 3. */
	private static void addSpellsUntil(int cardCount, DeckFileBuilder file) {
		for (int code = 4; code <= cardCount; code++) {
			file.withFile("images/" + code, WebpImages.illustration()).addSpell(code);
		}
	}

	static Stream<Consumer<DeckFileBuilder>> changesOfCardsThatCannotBeDealt() {
		return Stream.of( //
				onlyWith(file -> file.getWarrior().put("abilityText", "")), //
				onlyWith(file -> file.getWarrior().putArray("abilities").addObject().put("whatever", "is ignored")), //
				onlyWith(file -> file.getWarrior().put("damage", "INFINITE")), //
				onlyWith(file -> file.getWarrior().put("armor", "INFINITE")), //
				onlyWith(file -> file.getWarrior().put("health", "INFINITE")), //
				onlyWith(file -> file.getWarrior().put("damageType", "TRUE")), //
				onlyWith(file -> {
					file.withoutFile(WARRIOR_IMAGE).getCards().remove(1);
					file.addSpell(4);
				}));
	}

	/** Leaves the changed card with the leader, without the equipment. */
	private static Consumer<DeckFileBuilder> onlyWith(Consumer<DeckFileBuilder> change) {
		return file -> {
			file.withoutFile("images/3").getCards().remove(2);
			change.accept(file);
		};
	}

	static Stream<Arguments> changesWithAProblemOfTheFile() {
		return Stream.of( //
				ofDeck(deck -> deck.put("author", "me"), DeckProblemReason.UNKNOWN_FIELD), //
				ofDeck(deck -> deck.remove("name"), DeckProblemReason.MISSING_FIELD), //
				ofDeck(deck -> deck.put("name", ""), DeckProblemReason.WRONG_VALUE), //
				ofDeck(deck -> deck.put("name", "a".repeat(41)), DeckProblemReason.WRONG_VALUE), //
				ofDeck(deck -> deck.putArray("tags").add("BEAST").add("undead"), DeckProblemReason.WRONG_VALUE), //
				ofDeck(deck -> deck.put("name", "").putArray("tags").add("undead"), DeckProblemReason.WRONG_VALUE), //
				ofDeck(deck -> deck.remove("cards"), DeckProblemReason.MISSING_FIELD), //
				ofFile(file -> addSpellsUntil(2001, file), DeckProblemReason.WRONG_VALUE), //
				ofDeck(deck -> deck.putArray("cards"), DeckProblemReason.WRONG_VALUE), //
				ofDeck(deck -> deck.put("cards", 3), DeckProblemReason.WRONG_VALUE), //
				ofFile(file -> file.withFile("readme.txt", new byte[1]), DeckProblemReason.UNEXPECTED_FILE), //
				ofFile(file -> file.withFile("images/", new byte[0]), DeckProblemReason.UNEXPECTED_FILE), //
				ofFile(file -> file.withFile("images/02", WebpImages.illustration()), DeckProblemReason.UNEXPECTED_FILE), //
				ofFile(file -> file.withFile("images/2.webp", WebpImages.illustration()), DeckProblemReason.UNEXPECTED_FILE), //
				ofFile(file -> file.withFile("../images/2", WebpImages.illustration()), DeckProblemReason.UNEXPECTED_FILE), //
				ofFile(file -> file.withFile("images/../../2", new byte[1]), DeckProblemReason.UNEXPECTED_FILE), //
				ofFile(file -> file.withFile("C:\\2", new byte[1]), DeckProblemReason.UNEXPECTED_FILE), //
				ofFile(file -> file.withFile(WARRIOR_BORDER, WebpImages.border()), DeckProblemReason.UNEXPECTED_FILE), //
				ofFile(file -> file.withFile("sounds/2/put-1", new byte[1]), DeckProblemReason.SOUNDS_NOT_SUPPORTED));
	}

	private static Arguments ofFile(Consumer<DeckFileBuilder> change, DeckProblemReason expected) {
		return Arguments.of(change, expected);
	}

	private static Arguments ofDeck(Consumer<ObjectNode> change, DeckProblemReason expected) {
		return ofFile(file -> change.accept(file.getDeck()), expected);
	}

	static Stream<Arguments> changesWithAProblemOfTheWarrior() {
		return Stream.of( //
				ofWarrior(card -> card.put("color", "RED"), DeckProblemReason.UNKNOWN_FIELD), //
				ofWarrior(card -> card.put("automatic", true), DeckProblemReason.UNKNOWN_FIELD), //
				ofWarrior(card -> card.remove("rarity"), DeckProblemReason.MISSING_FIELD), //
				ofWarrior(card -> card.remove("type"), DeckProblemReason.MISSING_FIELD), //
				ofWarrior(card -> card.put("type", "DRAGON"), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("type", "DRAGON").put("color", "RED"), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("rarity", "common"), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("rarity", "common").put("damage", -1), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("name", "a".repeat(41)), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("description", "a".repeat(201)), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.putNull("description"), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("abilityText", "a".repeat(601)), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.putArray("tags").add("DRAGON"), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("damage", 1_000_000.01), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("damage", 0.001), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("damage", -1), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("damage", "10"), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("health", 0).put("armor", 0), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("damageType", "INFINITE"), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("armorType", "TRUE"), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("attacks", 0), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("attacks", 100), DeckProblemReason.WRONG_VALUE), //
				ofWarrior(card -> card.put("attacks", 1.5), DeckProblemReason.WRONG_VALUE), //
				ofFile(file -> file.addWarrior(2), DeckProblemReason.REPEATED_CODE), //
				ofFile(file -> file.withoutFile(WARRIOR_IMAGE), DeckProblemReason.MISSING_IMAGE), //
				ofWarrior(card -> card.put("frame", true), DeckProblemReason.MISSING_IMAGE), //
				ofImage(new byte[0]), //
				ofImage(WebpImages.lossy(511, 512)), //
				ofImage(WebpImages.lossy(512, 768)), //
				ofImage(WebpImages.extended(512, 512, WebpImages.ANIMATION_FLAG)), //
				ofImage(Arrays.copyOf(WebpImages.illustration(), MAX_IMAGE_BYTES + 1)), //
				ofBorder(WebpImages.lossy(512, 768)), //
				ofBorder(WebpImages.extended(512, 512, WebpImages.TRANSPARENCY_FLAG)));
	}

	private static Arguments ofWarrior(Consumer<ObjectNode> change, DeckProblemReason expected) {
		return ofFile(file -> change.accept(file.getWarrior()), expected);
	}

	private static Arguments ofImage(byte[] image) {
		return ofFile(file -> file.withFile(WARRIOR_IMAGE, image), DeckProblemReason.WRONG_IMAGE);
	}

	private static Arguments ofBorder(byte[] border) {
		return ofFile(file -> file.withFile(WARRIOR_BORDER, border).getWarrior().put("frame", true), DeckProblemReason.WRONG_IMAGE);
	}

	static Stream<byte[]> filesThatCannotBeRead() {
		DeckFileBuilder file = new DeckFileBuilder();
		String json = file.getDeck().toString();
		byte[] deck = file.build();
		String repeatedKey = json.replaceFirst("\"name\"", "\"name\":\"Other\",\"name\"");
		byte[] notUtf8 = json.replace("Test deck", "Pi\u00F1ata").getBytes(StandardCharsets.ISO_8859_1);

		return Stream.of( //
				new byte[0], //
				"This is not a zip".getBytes(StandardCharsets.US_ASCII), //
				Arrays.copyOf(deck, deck.length / 4), //
				file.buildWithoutJson(), //
				file.buildWithJson(""), //
				file.buildWithJson("[]"), //
				file.buildWithJson(json.substring(1)), //
				file.buildWithJson(json + "{}"), //
				file.buildWithJson(repeatedKey), //
				file.buildWithJson(json.replace("1.5", "NaN")), //
				file.buildWithJson(json.replace("1.5", "Infinity")), //
				file.buildWithJson(notUtf8), //
				file.buildWithJson(json.getBytes(StandardCharsets.UTF_16BE)), //
				file.buildWithJson(json + " ".repeat(10 * 1024 * 1024)), //
				new DeckReaderTest().buildWithAbilities("[".repeat(30) + "]".repeat(30)));
	}

	private byte[] buildWithAbilities(String abilities) {
		DeckFileBuilder deckFile = new DeckFileBuilder();
		String json = deckFile.getDeck().toString();
		return deckFile.buildWithJson(json.replaceFirst("\"rarity\"", "\"abilities\":" + abilities + ",\"rarity\""));
	}

	private DeckContent read(byte[] deck) throws IOException {
		return this.reader.read(new ByteArrayInputStream(deck));
	}

	private Card findWarrior(DeckContent content) {
		return content.getCards().stream() //
				.filter(card -> card.isType(CardType.WARRIOR)) //
				.findFirst() //
				.orElseThrow();
	}

	private DeckProblems readRejection(byte[] deck) {
		return assertThrows(InvalidDeckException.class, () -> this.read(deck)).getProblems();
	}

	private List<String> readProblems(byte[] deck) {
		return this.readRejection(deck).getFirst().stream() //
				.map(this::describe) //
				.toList();
	}

	private String describe(DeckProblem problem) {
		return "%s %s".formatted(problem.getCardCode().orElse(null), problem.getReason());
	}

	private void declareOneByteInLastFile(byte[] deck) {
		int centralDirectorySignature = 0x02014B50;
		int unpackedSizePosition = 24;
		ByteBuffer buffer = ByteBuffer.wrap(deck).order(ByteOrder.LITTLE_ENDIAN);

		int position = deck.length - Integer.BYTES;
		while (buffer.getInt(position) != centralDirectorySignature) {
			position--;
		}
		buffer.putInt(position + unpackedSizePosition, 1);
	}
}
