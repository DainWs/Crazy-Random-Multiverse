package com.dainws.games.crm.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PlayerBuilder;
import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.dealer.Dealer;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.mode.GameFactory;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.usecase.GameService;
import com.dainws.games.crm.usecase.LoadUsecase;
import com.dainws.games.crm.usecase.deck.DeckStorage;
import com.dainws.games.crm.usecase.deck.format.DeckFileBuilder;
import com.dainws.games.crm.usecase.deck.format.WebpImages;
import com.jayway.jsonpath.JsonPath;

class WebLoadControllerTest {

	private static final String RESOURCES_URL = "/game/{gameCode}/resources";
	private static final String IMAGE_URL = "/game/{gameCode}/resources/images/{cardCode}";
	private static final String USER_CODE = "user-1";

	@TempDir
	Path folder;

	private Game game;
	private MemoryGameRepository gameRepository;
	private DeckStorage deckStorage;
	private MockMvc mockMvc;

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

		this.gameRepository = new MemoryGameRepository();
		this.game = this.createGame(USER_CODE, serverDeck);
		this.deckStorage = new DeckStorage();
		this.deckStorage.setFolder(this.folder);

		LoadUsecase loadUsecase = new LoadUsecase(this.gameRepository, this.deckStorage);
		loadUsecase.setResourcesUrlPrefix("/resources/");
		GameService gameService = new GameService(null, this.gameRepository, new GameFactory(this.gameRepository));
		WebLoadController controller = new WebLoadController(gameService, loadUsecase);
		controller.setUserSession(new User(USER_CODE, "name", UserPlatform.WEB));
		this.mockMvc = MockMvcBuilders.standaloneSetup(controller) //
				.setControllerAdvice(new RestExceptionAdvice()) //
				.build();
	}

	private Game createGame(String userCode, Deck deck) {
		Game newGame = new GameBuilder() //
				.withDealer(new Dealer(deck)) //
				.withPlayers(new PlayerBuilder().withCode(userCode).build()) //
				.build();
		this.gameRepository.save(newGame);
		return newGame;
	}

	@Test
	void testGivenPlayerOfTheGame_whenGetResources_thenResponseIsOk() throws Exception {
		this.mockMvc.perform(get(RESOURCES_URL, this.encode(this.game.getCode()))) //
				.andExpect(status().isOk());
	}

	@Test
	void testGivenPlayerOfTheGame_whenGetResources_thenFixedCarriesTheFirstFixedResource() throws Exception {
		this.mockMvc.perform(get(RESOURCES_URL, this.encode(this.game.getCode()))) //
				.andExpect(jsonPath("$.fixed[0].key").value("icon.damage.physical")) //
				.andExpect(jsonPath("$.fixed[0].type").value("IMAGE")) //
				.andExpect(jsonPath("$.fixed[0].url").value("/resources/icons/damage-physical.png"));
	}

	@Test
	void testGivenPlayerOfTheGame_whenGetResources_thenDynamicCarriesTheAudioTypeAsText() throws Exception {
		this.mockMvc.perform(get(RESOURCES_URL, this.encode(this.game.getCode()))) //
				.andExpect(jsonPath("$.dynamic[?(@.key=='warrior.rare.4.put')].type").value("AUDIO"));
	}

	@Test
	void testGivenGameThatDoesNotExist_whenGetResources_thenBodyCarriesTheNotFoundKey() throws Exception {
		this.mockMvc.perform(get(RESOURCES_URL, this.encode(new GameCode()))) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.game.not_found"));
	}

	@Test
	void testGivenUserOutsideTheGame_whenGetResources_thenBodyCarriesTheAccessDeniedKey() throws Exception {
		Game otherGame = this.createGame("other-user", new MemoryCardRepository());

		this.mockMvc.perform(get(RESOURCES_URL, this.encode(otherGame.getCode()))) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.access_denied.wrong_game"));
	}

	@Test
	void testGivenGameCodeThatIsNotBase64_whenGetResources_thenBodyCarriesTheMalformedKey() throws Exception {
		this.mockMvc.perform(get(RESOURCES_URL, "***")) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.request.malformed"));
	}

	// CON-39
	@Test
	void testGivenUrlOfTheManifest_whenGetImage_thenBodyIsTheImageAsWebp() throws Exception {
		Game newGame = this.createGame(USER_CODE, this.storeUploadedDeck());
		String manifest = this.mockMvc.perform(get(RESOURCES_URL, this.encode(newGame.getCode()))) //
				.andReturn().getResponse().getContentAsString();
		String url = JsonPath.read(manifest, "$.dynamic[0].url");

		this.mockMvc.perform(get(url)) //
				.andExpect(status().isOk()) //
				.andExpect(content().contentType("image/webp")) //
				.andExpect(content().bytes(WebpImages.illustration()));
	}

	// CON-39
	@Test
	void testGivenCardWithoutImage_whenGetImage_thenBodyCarriesTheCardNotFoundKey() throws Exception {
		this.mockMvc.perform(get(IMAGE_URL, this.encode(this.game.getCode()), "99")) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.card.not_found"));
	}

	// UPLOAD-8, scenario "A user who is not in the game"
	@Test
	void testGivenUserOutsideTheGame_whenGetImage_thenBodyCarriesTheAccessDeniedKey() throws Exception {
		Game otherGame = this.createGame("other-user", this.storeUploadedDeck());

		this.mockMvc.perform(get(IMAGE_URL, this.encode(otherGame.getCode()), "1")) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.access_denied.wrong_game"));
	}

	// CON-37
	@Test
	void testGivenCardCodeThatIsNotANumber_whenGetImage_thenBodyCarriesTheMalformedKey() throws Exception {
		this.mockMvc.perform(get(IMAGE_URL, this.encode(this.game.getCode()), "dragon")) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.request.malformed"));
	}

	private UploadedDeck storeUploadedDeck() throws IOException {
		UploadedDeck deck = new UploadedDeckBuilder().withLeader(1).build();
		this.deckStorage.store(deck, new ByteArrayInputStream(new DeckFileBuilder().build()));
		return deck;
	}

	private String encode(GameCode gameCode) {
		byte[] bytes = gameCode.text().getBytes(StandardCharsets.UTF_8);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}
