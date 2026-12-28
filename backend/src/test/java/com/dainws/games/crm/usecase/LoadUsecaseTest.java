package com.dainws.games.crm.usecase;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PlayerBuilder;
import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.card.Spell;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.dealer.Dealer;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.domain.resources.FixedResource;
import com.dainws.games.crm.domain.resources.GameResource;
import com.dainws.games.crm.domain.resources.Manifest;
import com.dainws.games.crm.domain.resources.ResourceType;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.usecase.deck.DeckStorage;
import com.dainws.games.crm.usecase.deck.format.DeckFileBuilder;
import com.dainws.games.crm.usecase.deck.format.WebpImages;
import com.dainws.games.crm.usecase.exception.AccessDeniedException;

class LoadUsecaseTest {

	private static final String URL_PREFIX = "/resources/";
	private static final String MEMBER_CODE = "player-1";
	private static final String SPECTATOR_CODE = "spectator-1";

	@TempDir
	Path folder;

	DeckStorage deckStorage;
	MemoryGameRepository gameRepository;
	LoadUsecase loadUsecase;
	Game game;

	@BeforeEach
	void beforeEach() {
		MemoryCardRepository serverDeck = new MemoryCardRepository();
		serverDeck.set(new Leader(0));
		serverDeck.set(Warrior.rareWarriorBuilder() //
				.withCode(4) //
				.withNoneArmor() //
				.withPhysicalDamage(5) //
				.withHealth(5) //
				.build());
		serverDeck.set(Equipment.builder().withCode(1).withDamageBuff(5).build());
		serverDeck.set(Spell.newInstance(0l, 1l));

		this.gameRepository = new MemoryGameRepository();
		this.game = this.createGameWith(serverDeck);

		this.deckStorage = new DeckStorage();
		this.deckStorage.setFolder(this.folder);
		this.loadUsecase = new LoadUsecase(this.gameRepository, this.deckStorage);
		this.loadUsecase.setResourcesUrlPrefix(URL_PREFIX);
	}

	private Game createGameWith(Deck deck) {
		Game newGame = new GameBuilder() //
				.withDealer(new Dealer(deck)) //
				.withPlayers(new PlayerBuilder().withCode(MEMBER_CODE).build(),
						new PlayerBuilder().withCode(SPECTATOR_CODE).withSpectator(true).build()) //
				.build();
		this.gameRepository.save(newGame);
		return newGame;
	}

	@Test
	void testGivenPlayerOfTheGame_whenGetManifest_thenFixedListsEveryFixedResource() {
		Manifest manifest = this.getManifest();

		List<String> expected = Arrays.stream(FixedResource.values()).map(FixedResource::getKey).toList();
		assertEquals(expected, manifest.getFixedResources().stream().map(GameResource::getKey).toList());
	}

	@Test
	void testGivenDeckOfTheServer_whenGetManifest_thenDynamicListsTheOnesWithResources() {
		Manifest manifest = this.getManifest();

		List<String> imageKeys = manifest.getDynamicResources().stream() //
				.filter(resource -> resource.getType() == ResourceType.IMAGE) //
				.map(GameResource::getKey) //
				.sorted() //
				.toList();
		assertEquals(List.of("equipment.1", "leader.0", "warrior.rare.4"), imageKeys);
	}

	@Test
	void testGivenUrlPrefix_whenGetManifest_thenResourcesUseIt() {
		this.loadUsecase.setResourcesUrlPrefix("/other/");

		Manifest manifest = this.getManifest();

		assertEquals("/other/icons/damage-physical.png", manifest.getFixedResources().get(0).getUrl());
	}

	@Test
	void testGivenSpectatorOfTheGame_whenGetManifest_thenTheyGetTheManifest() {
		Manifest manifest = this.loadUsecase.getManifest(this.game.getCode(), PlayerCode.from(SPECTATOR_CODE));

		assertFalse(manifest.getFixedResources().isEmpty());
	}

	@Test
	void testGivenGameThatDoesNotExist_whenGetManifest_thenThrowNotFound() {
		GameCode otherGame = new GameCode();
		PlayerCode member = PlayerCode.from(MEMBER_CODE);

		assertThrows(NotFoundException.class, () -> this.loadUsecase.getManifest(otherGame, member));
	}

	@Test
	void testGivenPlayerOutsideTheGame_whenGetManifest_thenThrowAccessDenied() {
		GameCode gameCode = this.game.getCode();
		PlayerCode outsider = PlayerCode.from("outsider");

		assertThrows(AccessDeniedException.class, () -> this.loadUsecase.getManifest(gameCode, outsider));
	}

	// CON-28, SPEC-3
	@Test
	void testGivenSpectatorWhoLeftTheGame_whenGetManifest_thenThrowAccessDenied() {
		GameCode gameCode = this.game.getCode();
		PlayerCode spectator = PlayerCode.from(SPECTATOR_CODE);
		this.game.getPlayer(spectator).leave();

		assertThrows(AccessDeniedException.class, () -> this.loadUsecase.getManifest(gameCode, spectator));
	}

	// CON-39
	@Test
	void testGivenUploadedDeck_whenGetManifest_thenDynamicListsTheImagesOfItsCardsUnderTheGame() {
		this.game = this.createGameWith(new UploadedDeckBuilder().withLeader(7).build());

		Manifest manifest = this.getManifest();

		String url = "/game/%s/resources/images/7".formatted(this.game.getCode().toBase64UrlSafe());
		assertEquals(List.of(new GameResource("leader.7", ResourceType.IMAGE, url)), manifest.getDynamicResources());
	}

	// CON-39
	@Test
	void testGivenUploadedDeck_whenGetManifest_thenFixedDoesNotChange() {
		List<GameResource> fixedOfTheServerDeck = this.getManifest().getFixedResources();
		this.game = this.createGameWith(new UploadedDeckBuilder().build());

		assertEquals(fixedOfTheServerDeck, this.getManifest().getFixedResources());
	}

	// CON-39
	@Test
	void testGivenCardOfTheUploadedDeck_whenGetImage_thenItIsTheOneOfItsFile() throws IOException {
		this.game = this.createGameWith(this.storeUploadedDeck());

		Path image = this.loadUsecase.getImage(this.game.getCode(), PlayerCode.from(MEMBER_CODE), 1);

		assertArrayEquals(WebpImages.illustration(), Files.readAllBytes(image));
	}

	// CON-39
	@Test
	void testGivenCodeOfNoCardOfTheUploadedDeck_whenGetImage_thenCodeIsCardNotFound() throws IOException {
		this.game = this.createGameWith(this.storeUploadedDeck());

		this.assertThereIsNoImageOfCard(99);
	}

	// CON-39
	@Test
	void testGivenDeckOfTheServer_whenGetImage_thenCodeIsCardNotFound() {
		this.assertThereIsNoImageOfCard(0);
	}

	private void assertThereIsNoImageOfCard(long cardCode) {
		GameCode gameCode = this.game.getCode();
		PlayerCode member = PlayerCode.from(MEMBER_CODE);

		NotFoundException exception = assertThrows(NotFoundException.class,
				() -> this.loadUsecase.getImage(gameCode, member, cardCode));

		assertEquals("exception.card.not_found", exception.getCodeValue());
	}

	// UPLOAD-8, scenario "A user who is not in the game"
	@Test
	void testGivenPlayerOutsideTheGame_whenGetImage_thenThrowAccessDenied() throws IOException {
		GameCode gameCode = this.createGameWith(this.storeUploadedDeck()).getCode();
		PlayerCode outsider = PlayerCode.from("outsider");

		assertThrows(AccessDeniedException.class, () -> this.loadUsecase.getImage(gameCode, outsider, 1));
	}

	// UPLOAD-8, SPEC-3
	@Test
	void testGivenSpectatorWhoLeftTheGame_whenGetImage_thenThrowAccessDenied() throws IOException {
		Game newGame = this.createGameWith(this.storeUploadedDeck());
		GameCode gameCode = newGame.getCode();
		PlayerCode spectator = PlayerCode.from(SPECTATOR_CODE);
		newGame.getPlayer(spectator).leave();

		assertThrows(AccessDeniedException.class, () -> this.loadUsecase.getImage(gameCode, spectator, 1));
	}

	private UploadedDeck storeUploadedDeck() throws IOException {
		UploadedDeck deck = new UploadedDeckBuilder().withLeader(1).build();
		this.deckStorage.store(deck, new ByteArrayInputStream(new DeckFileBuilder().build()));
		return deck;
	}

	private Manifest getManifest() {
		return this.loadUsecase.getManifest(this.game.getCode(), PlayerCode.from(MEMBER_CODE));
	}
}
