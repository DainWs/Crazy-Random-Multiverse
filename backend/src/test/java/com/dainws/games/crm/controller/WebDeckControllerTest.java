package com.dainws.games.crm.controller;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.unit.DataSize;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.persistence.memory.MemoryDeckRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.usecase.PartyOwnerService;
import com.dainws.games.crm.usecase.deck.DeckLoader;
import com.dainws.games.crm.usecase.deck.DeckService;
import com.dainws.games.crm.usecase.deck.DeckStorage;
import com.dainws.games.crm.usecase.deck.DeckUsecase;
import com.dainws.games.crm.usecase.deck.format.DeckFileBuilder;
import com.dainws.games.crm.usecase.deck.format.DeckReader;

class WebDeckControllerTest {

	private static final String DECK_URL = "/party/{partyCode}/deck";
	private static final String DECK_PART = "deck";

	@TempDir
	Path folder;

	Party party;
	DeckFileBuilder file;
	MockMvc mockMvc;

	@BeforeEach
	void beforeEach() {
		User owner = new User("user-1", "Owner", UserPlatform.WEB);
		this.party = new PartyBuilder().withOwner(owner).build();
		this.file = new DeckFileBuilder();
		MemoryPartyRepository partyRepository = new MemoryPartyRepository();
		partyRepository.save(this.party);

		WebDeckController controller = new WebDeckController(this.createUsecase(partyRepository));
		controller.setUserSession(owner);
		this.mockMvc = MockMvcBuilders.standaloneSetup(controller) //
				.setControllerAdvice(new RestExceptionAdvice()) //
				.build();
	}

	// CON-35, UPLOAD-5
	@Test
	void testGivenRightDeck_whenUploadDeck_thenBodyIsTheUploadedDeckWithItsCode() throws Exception {
		ResultActions response = this.upload(this.file.build());

		UploadedDeck deck = this.party.getUploadedDeck().orElseThrow();
		String body = "{\"code\":\"%s\",\"name\":\"Test deck\",\"cardCount\":3}".formatted(deck.getCode().text());
		response.andExpect(status().isOk()) //
				.andExpect(content().json(body, true));
	}

	// CON-40
	@Test
	void testGivenDeckWithAWrongCard_whenUploadDeck_thenBodySaysWhichCardAndWhy() throws Exception {
		this.file.withoutFile("images/2");

		String body = """
				{
					"key": "exception.deck.invalid",
					"problems": [
						{ "cardCode": "2", "cardName": "Card 2", "reason": "exception.deck.problem.missing_image" }
					],
					"problemCount": 1
				}""";
		this.upload(this.file.build()) //
				.andExpect(status().isBadRequest()) //
				.andExpect(content().json(body, true));
	}

	// CON-40
	@Test
	void testGivenFileThatIsNotADeck_whenUploadDeck_thenTheProblemHasNoCard() throws Exception {
		String body = """
				{
					"key": "exception.deck.invalid",
					"problems": [ { "cardCode": null, "cardName": null, "reason": "exception.deck.problem.unreadable" } ],
					"problemCount": 1
				}""";
		this.upload(new byte[1]) //
				.andExpect(status().isBadRequest()) //
				.andExpect(content().json(body, true));
	}

	// FORMAT-2
	@Test
	void testGivenDeckThatUnpacksToTooMuch_whenUploadDeck_thenBodyCarriesTheTooLargeKey() throws Exception {
		this.file.withFile("readme.txt", new byte[2 * 1024 * 1024]);

		this.upload(this.file.build()) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.deck.too_large"));
	}

	// CON-37
	@Test
	void testGivenRequestWithoutThePartOfTheDeck_whenUploadDeck_thenBodyCarriesTheMalformedKey() throws Exception {
		this.mockMvc.perform(multipart(DECK_URL, this.getPartyCodeInBase64()).file("other", this.file.build())) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.request.malformed"));
	}

	// UPLOAD-5
	@Test
	void testGivenCodeOfAKeptDeck_whenChangeDeck_thenThePartyPlaysWithIt() throws Exception {
		this.upload(this.file.build());
		UploadedDeck deck = this.party.getUploadedDeck().orElseThrow();
		this.upload(this.file.build());

		this.changeDeck("{\"deckCode\":\"%s\"}".formatted(deck.getCode().text())) //
				.andExpect(status().isOk());

		assertSame(deck, this.party.getDeck());
	}

	// UPLOAD-2
	@Test
	void testGivenBodyWithoutCode_whenChangeDeck_thenThePartyHasNoUploadedDeck() throws Exception {
		this.upload(this.file.build());

		this.changeDeck("{}") //
				.andExpect(status().isOk());

		assertTrue(this.party.getUploadedDeck().isEmpty());
	}

	// UPLOAD-7, scenario "The server restarted"
	@Test
	void testGivenCodeOfNoDeck_whenChangeDeck_thenBodyCarriesTheNotFoundKey() throws Exception {
		this.changeDeck("{\"deckCode\":\"unknown\"}") //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.deck.not_found"));
	}

	private ResultActions upload(byte[] deck) throws Exception {
		return this.mockMvc.perform(multipart(DECK_URL, this.getPartyCodeInBase64()).file(DECK_PART, deck));
	}

	private ResultActions changeDeck(String body) throws Exception {
		return this.mockMvc.perform(put(DECK_URL, this.getPartyCodeInBase64()) //
				.contentType(MediaType.APPLICATION_JSON) //
				.content(body));
	}

	private String getPartyCodeInBase64() {
		byte[] code = this.party.getCode().text().getBytes(StandardCharsets.UTF_8);
		return Base64.getUrlEncoder().encodeToString(code);
	}

	private DeckUsecase createUsecase(MemoryPartyRepository partyRepository) {
		DeckStorage storage = new DeckStorage();
		storage.setFolder(this.folder);
		storage.setLimit(DataSize.ofMegabytes(1));
		DeckReader reader = new DeckReader();
		reader.setMaxSize(DataSize.ofMegabytes(1));

		DeckService service = new DeckService(new MemoryDeckRepository(), partyRepository, storage);
		service.setClock(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
		PartyOwnerService partyOwnerService = new PartyOwnerService(partyRepository, null);
		return new DeckUsecase(partyOwnerService, service, new DeckLoader(reader, storage));
	}
}
