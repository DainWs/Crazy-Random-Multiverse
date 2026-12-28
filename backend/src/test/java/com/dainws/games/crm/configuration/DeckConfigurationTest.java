package com.dainws.games.crm.configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.unit.DataSize;

import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.card.WarriorRarity;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.usecase.deck.DeckLoader;
import com.dainws.games.crm.usecase.deck.DeckStorage;
import com.dainws.games.crm.usecase.deck.format.DeckFileBuilder;
import com.dainws.games.crm.usecase.deck.format.DeckReader;
import com.dainws.games.crm.usecase.deck.format.InvalidDeckException;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class DeckConfigurationTest {

	private static final String SERVER_FILE = "crm-game.deck";

	@TempDir
	Path folder;

	DeckStorage storage;
	DeckLoader deckLoader;
	DeckConfiguration configuration;
	Logger configurationLogger;
	ListAppender<ILoggingEvent> logAppender;

	@BeforeEach
	void beforeEach() {
		this.storage = new DeckStorage();
		this.storage.setFolder(this.folder);
		DeckReader reader = new DeckReader();
		reader.setMaxSize(DataSize.ofMegabytes(5));
		this.deckLoader = new DeckLoader(reader, this.storage);
		this.configuration = new DeckConfiguration();
		this.configuration.serverFile = new ClassPathResource(SERVER_FILE);

		this.configurationLogger = (Logger) LoggerFactory.getLogger(DeckConfiguration.class);
		this.logAppender = new ListAppender<>();
		this.logAppender.start();
		this.configurationLogger.addAppender(this.logAppender);
	}

	@AfterEach
	void afterEach() {
		this.configurationLogger.detachAppender(this.logAppender);
	}

	// CARD-5
	@Test
	void testGivenFileOfTheServer_whenCreateServerDeck_thenEveryCardCanBeDealt() throws Exception {
		List<String> names = this.createServerDeck().findAll().stream() //
				.map(card -> card.getTexts().orElseThrow().getName()) //
				.toList();

		assertEquals(List.of("0", "1", "Hugo", "Perro", "Policía", "Jose", "Zombie", "Alien", "Argoth", "Odin", //
				"Pistolón", "Espada", "Armadura de hierro"), names);
	}

	// CARD-5
	@ParameterizedTest
	@MethodSource("warriors")
	void testGivenFileOfTheServer_whenCreateServerDeck_thenItsWarriorsHaveTheirValues(
			long code, WarriorRarity rarity, List<Double> expected) throws Exception {
		Warrior warrior = (Warrior) this.createServerDeck().find(new CardCode(code, CardType.WARRIOR));

		double damage = warrior.getDamage().getValue().number();
		double armor = warrior.getArmor().getValue().number();
		double health = warrior.getHealth().getValue().number();
		assertTrue(warrior.isRarity(rarity));
		assertEquals(expected, List.of(damage, armor, health));
	}

	// CARD-5
	@ParameterizedTest
	@MethodSource("equipment")
	void testGivenFileOfTheServer_whenCreateServerDeck_thenItsEquipmentHasItsValues(long code, List<Double> expected)
			throws Exception {
		Equipment equipment = (Equipment) this.createServerDeck().find(new CardCode(code, CardType.EQUIPMENT));

		double damage = equipment.getDamageValue().number();
		double armor = equipment.getArmorValue().number();
		double health = equipment.getHealthValue().number();
		assertEquals(expected, List.of(damage, armor, health));
	}

	// CARD-5, CON-41
	@Test
	void testGivenFileOfTheServer_whenCreateServerDeck_thenOnlyItsLeadersHaveNoDescription() throws Exception {
		List<CardType> typesWithoutDescription = this.createServerDeck().findAll().stream() //
				.filter(card -> card.getTexts().orElseThrow().getDescription().isEmpty()) //
				.map(card -> card.getType()) //
				.toList();

		assertEquals(List.of(CardType.LEADER, CardType.LEADER), typesWithoutDescription);
	}

	// CON-39
	@Test
	void testGivenFileOfTheServer_whenCreateServerDeck_thenTheStorageHasTheImageOfEveryCard() throws Exception {
		Deck deck = this.createServerDeck();

		boolean hasEveryImage = deck.findAll().stream() //
				.allMatch(card -> this.storage.findImage(deck.getCode(), card.getCode().code()).isPresent());
		assertTrue(hasEveryImage);
	}

	// DECK-4
	@Test
	void testGivenWrongFile_whenCreateServerDeck_thenThrowInvalidDeck() {
		this.configuration.serverFile = this.createFileWithoutAnImage();

		assertThrows(InvalidDeckException.class, this::createServerDeck);
	}

	// DECK-4
	@Test
	void testGivenWrongFile_whenCreateServerDeck_thenTheLogSaysTheProblemAndItsCard() {
		this.configuration.serverFile = this.createFileWithoutAnImage();

		assertThrows(InvalidDeckException.class, this::createServerDeck);

		assertEquals(List.of("The deck of the server has a problem: exception.deck.problem.missing_image, "
				+ "card code: 2, card name: Card 2"), this.getLogMessages());
	}

	// DECK-4
	@Test
	void testGivenFileWhoseOnlyLeaderCannotBeDealt_whenCreateServerDeck_thenThrowNotAllowed() {
		this.configuration.serverFile = this.createFileWithoutLeader();

		assertThrows(NotAllowedException.class, this::createServerDeck);
	}

	// DECK-4
	@Test
	void testGivenFileWhoseOnlyLeaderCannotBeDealt_whenCreateServerDeck_thenTheLogSaysIt() {
		this.configuration.serverFile = this.createFileWithoutLeader();

		assertThrows(NotAllowedException.class, this::createServerDeck);

		assertEquals(List.of("The deck of the server is rejected: exception.party.deck_without_leader"), this.getLogMessages());
	}

	static Stream<Arguments> warriors() {
		return Stream.of(
				Arguments.of(2, WarriorRarity.COMMON, List.of(5.0, 0.0, 5.0)),
				Arguments.of(3, WarriorRarity.UNCOMMON, List.of(10.0, 0.0, 10.0)),
				Arguments.of(4, WarriorRarity.UNCOMMON, List.of(5.0, 0.0, 10.0)),
				Arguments.of(5, WarriorRarity.COMMON, List.of(5.0, 0.0, 15.0)),
				Arguments.of(6, WarriorRarity.RARE, List.of(10.0, 5.0, 10.0)),
				Arguments.of(7, WarriorRarity.EPIC, List.of(5.0, 0.0, 15.0)),
				Arguments.of(8, WarriorRarity.LEGENDARY, List.of(5.0, 0.0, 15.0)),
				Arguments.of(9, WarriorRarity.MYTHIC, List.of(5.0, 0.0, 15.0))
		);
	}

	static Stream<Arguments> equipment() {
		return Stream.of(
				Arguments.of(10, List.of(15.0, 0.0, 0.0)),
				Arguments.of(11, List.of(5.0, 0.0, 0.0)),
				Arguments.of(12, List.of(0.0, 5.0, 0.0))
		);
	}

	private Deck createServerDeck() throws IOException, NotAllowedException {
		return this.configuration.serverDeck(this.deckLoader);
	}

	private ByteArrayResource createFileWithoutAnImage() {
		return new ByteArrayResource(new DeckFileBuilder().withoutFile("images/2").build());
	}

	private ByteArrayResource createFileWithoutLeader() {
		DeckFileBuilder file = new DeckFileBuilder();
		file.getLeader().put("abilityText", "Flies");
		return new ByteArrayResource(file.build());
	}

	private List<String> getLogMessages() {
		return this.logAppender.list.stream() //
				.map(ILoggingEvent::getFormattedMessage) //
				.toList();
	}
}
