package com.dainws.games.crm.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.core.dealer.MemoryDeckPopulator;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.persistence.memory.MemoryUserRepository;
import com.dainws.games.crm.usecase.PartyService;
import com.dainws.games.crm.usecase.UserService;

class WebUserControllerTest {

	private static final String USER_CODE = "user-1";
	private static final String PARTY_BODY = "{\"gameMode\":\"CLASSIC\",\"maxUsers\":4}";
	private static final String USER_URL = "/user";
	private static final String ACCOUNT_BODY = "{\"username\":\"Gamer\"}";
	private static final String ACCOUNT_BODY_WITH_ANOTHER_ID = "{\"id\":\"user-2\",\"username\":\"Gamer\"}";

	private MemoryUserRepository userRepository;
	private MemoryPartyRepository partyRepository;
	private UserService userService;
	private User sessionUser;
	private MockMvc mockMvc;

	@BeforeEach
	void beforeEach() {
		this.userRepository = new MemoryUserRepository();
		this.sessionUser = new User(USER_CODE, "Name", UserPlatform.WEB);

		this.partyRepository = new MemoryPartyRepository();
		PartyService partyService = new PartyService(this.partyRepository);
		this.userService = new UserService(this.userRepository, partyService);
		this.userService.setAiEnabled(false);
		this.userService.setDeck(new MemoryDeckPopulator().populate());
		WebUserController controller = new WebUserController(this.userService);
		controller.setUserSession(this.sessionUser);
		this.mockMvc = MockMvcBuilders.standaloneSetup(controller) //
				.setControllerAdvice(new RestExceptionAdvice()) //
				.build();
	}

	@Test
	void testGivenSessionWithoutUser_whenRegister_thenUserIsCreated() throws Exception {
		this.mockMvc.perform(post("/register"));

		assertThat(this.userRepository.has(this.sessionUser.getCode())).isTrue();
	}

	@Test
	void testGivenSessionWithoutUser_whenRegister_thenResponseCarriesThePublicId() throws Exception {
		this.mockMvc.perform(post("/register")) //
				.andExpect(jsonPath("$.id").value(USER_CODE));
	}

	// CON-38
	@Test
	void testGivenSessionWithoutUser_whenRegister_thenResponseSaysItIsNotAnAi() throws Exception {
		this.mockMvc.perform(post("/register")) //
				.andExpect(jsonPath("$.ai").value(false));
	}

	// AI-6, CON-38
	@Test
	void testGivenServerWithoutAis_whenCreateParty_thenAiIsNotAvailable() throws Exception {
		this.registerStoredUser();

		this.mockMvc.perform(this.createPartyRequest()) //
				.andExpect(jsonPath("$.aiAvailable").value(false));
	}

	// AI-6, CON-38
	@Test
	void testGivenServerWithAis_whenCreateParty_thenAiIsAvailable() throws Exception {
		this.userService.setAiEnabled(true);
		this.registerStoredUser();

		this.mockMvc.perform(this.createPartyRequest()) //
				.andExpect(jsonPath("$.aiAvailable").value(true));
	}

	@Test
	void testGivenRegisteredUserWithAnotherName_whenRegister_thenResponseKeepsTheirName() throws Exception {
		this.userRepository.save(new User(USER_CODE, "Renamed", UserPlatform.WEB));

		this.mockMvc.perform(post("/register")) //
				.andExpect(jsonPath("$.username").value("Renamed"));
	}

	@Test
	void testGivenRegisteredUser_whenGetAccount_thenResponseCarriesTheirName() throws Exception {
		this.userRepository.save(this.sessionUser);

		this.mockMvc.perform(get("/user")) //
				.andExpect(jsonPath("$.username").value("Name"));
	}

	@Test
	void testGivenSessionWhoseUserWasDeleted_whenGetAccount_thenBodyCarriesTheUserNotFoundKey() throws Exception {
		this.mockMvc.perform(get("/user")) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.user.not_found"));
	}

	// USER-4
	@Test
	void testGivenRegisteredUser_whenSetAccount_thenStoredUserIsRenamed() throws Exception {
		User stored = this.registerStoredUser();

		this.mockMvc.perform(put(USER_URL).contentType(MediaType.APPLICATION_JSON).content(ACCOUNT_BODY));

		assertEquals("Gamer", stored.getName());
	}

	// USER-3
	@Test
	void testGivenUserInParty_whenSetAccount_thenBodyCarriesTheInPartyKey() throws Exception {
		User stored = this.registerStoredUser();
		Party party = new PartyBuilder() //
				.withOwner(stored) //
				.build();
		this.partyRepository.save(party);

		this.mockMvc.perform(put(USER_URL).contentType(MediaType.APPLICATION_JSON).content(ACCOUNT_BODY)) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.user.in_party"));
	}

	// CON-35
	@Test
	void testGivenRegisteredUserWithSocket_whenSetAccount_thenStoredUserKeepsTheSocket() throws Exception {
		User stored = this.registerStoredUser();
		stored.bindSocket("socket-1");

		this.mockMvc.perform(put(USER_URL).contentType(MediaType.APPLICATION_JSON).content(ACCOUNT_BODY));

		assertEquals(Set.of("socket-1"), this.userRepository.find(this.sessionUser.getCode()).getSocketIds());
	}

	// CON-35
	@Test
	void testGivenBodyWithAnotherId_whenSetAccount_thenSessionUserIsRenamed() throws Exception {
		User stored = this.registerStoredUser();

		this.mockMvc.perform(put(USER_URL).contentType(MediaType.APPLICATION_JSON).content(ACCOUNT_BODY_WITH_ANOTHER_ID));

		assertEquals("Gamer", stored.getName());
	}

	// CON-35
	@Test
	void testGivenBodyWithAnotherId_whenSetAccount_thenNoUserIsCreatedForThatId() throws Exception {
		this.registerStoredUser();

		this.mockMvc.perform(put(USER_URL).contentType(MediaType.APPLICATION_JSON).content(ACCOUNT_BODY_WITH_ANOTHER_ID));

		assertEquals(1, this.userRepository.findAll().size());
	}

	// USER-4
	@Test
	void testGivenTooShortName_whenSetAccount_thenBodyCarriesTheInvalidUsernameKey() throws Exception {
		this.registerStoredUser();

		this.mockMvc.perform(put(USER_URL).contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"ab\"}")) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.user.invalid_username"));
	}

	// CON-37
	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"id\":\"user-1\"}", "{\"username\":null}" })
	void testGivenBodyWithoutUsername_whenSetAccount_thenBodyCarriesTheMalformedKey(String body) throws Exception {
		this.registerStoredUser();

		this.mockMvc.perform(put(USER_URL).contentType(MediaType.APPLICATION_JSON).content(body)) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.request.malformed"));
	}

	// CON-37
	@Test
	void testGivenBodyWithoutUsername_whenSetAccount_thenNameIsKept() throws Exception {
		User stored = this.registerStoredUser();

		this.mockMvc.perform(put(USER_URL).contentType(MediaType.APPLICATION_JSON).content("{}"));

		assertEquals("Name", stored.getName());
	}

	@Test
	void testGivenSessionWhoseUserWasDeleted_whenSetAccount_thenBodyCarriesTheUserNotFoundKey() throws Exception {
		this.mockMvc.perform(put(USER_URL).contentType(MediaType.APPLICATION_JSON).content(ACCOUNT_BODY)) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.user.not_found"));
	}

	// DECK-4, CON-18
	@Test
	void testGivenServerDeckWithoutLeader_whenCreateParty_thenBodyCarriesTheDeckWithoutLeaderKey() throws Exception {
		this.registerStoredUser();
		this.userService.setDeck(new MemoryCardRepository());

		this.mockMvc.perform(this.createPartyRequest()) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.party.deck_without_leader"));
	}

	@Test
	void testGivenLoginRequest_whenPerform_thenEndpointDoesNotExist() throws Exception {
		this.mockMvc.perform(post("/login").content("Gamer")) //
				.andExpect(status().isNotFound());
	}

	private User registerStoredUser() {
		User stored = new User(USER_CODE, "Name", UserPlatform.WEB);
		this.userRepository.save(stored);
		return stored;
	}

	private MockHttpServletRequestBuilder createPartyRequest() {
		return post("/party") //
				.contentType(MediaType.APPLICATION_JSON) //
				.content(PARTY_BODY);
	}
}
