package com.dainws.games.crm.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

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
import com.dainws.games.crm.domain.mode.GameModes;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.services.PartyOwnerService;

class WebPartyOwnerControllerTest {

	private static final int NEW_MAX_USERS = 3;
	private static final String BODY = "{\"gameMode\":\"CLASSIC\",\"maxUsers\":%d}".formatted(NEW_MAX_USERS);
	private static final String ADD_AI_URL = "/party/{partyCode}/ai";

	private MemoryPartyRepository repository;
	private User owner;
	private Party party;
	private MockMvc mockMvc;

	@BeforeEach
	void beforeEach() {
		this.repository = new MemoryPartyRepository();
		this.owner =new User("user-1", "Owner", UserPlatform.WEB);
		this.party = new Party(this.owner, GameModes.CLASSIC, new MemoryCardRepository());
		this.repository.save(this.party);
		this.mockMvc = this.createMockMvcOf(this.owner);
	}

	@Test
	void testGivenPartyCodeInThePath_whenUpdateParty_thenThatPartyHasTheNewCapacity() throws Exception {
		this.mockMvc.perform(this.updateRequest());

		assertThat(this.repository.find(this.party.getCode()).getMaxUsers()).isEqualTo(NEW_MAX_USERS);
	}

	@Test
	void testGivenUserWhoIsNotTheOwner_whenUpdateParty_thenResponseIsBadRequest() throws Exception {
		MockMvc mockMvcOfOther = this.createMockMvcOf(new User("user-2", "Other", UserPlatform.WEB));

		mockMvcOfOther.perform(this.updateRequest()) //
				.andExpect(status().isBadRequest());
	}

	@Test
	void testGivenUserWhoIsNotTheOwner_whenUpdateParty_thenBodyCarriesTheNotOwnerKey() throws Exception {
		MockMvc mockMvcOfOther = this.createMockMvcOf(new User("user-2", "Other", UserPlatform.WEB));

		mockMvcOfOther.perform(this.updateRequest()) //
				.andExpect(jsonPath("$.key").value("exception.party.user_is_not_party_owner"));
	}

	private MockMvc createMockMvcOf(User user) {
		PartyOwnerService service = new PartyOwnerService(this.repository, null);
		WebPartyOwnerController controller = new WebPartyOwnerController(service);
		controller.setUserSession(user);
		return MockMvcBuilders.standaloneSetup(controller) //
				.setControllerAdvice(new RestExceptionAdvice()) //
				.build();
	}

	// CON-37
	@ParameterizedTest
	@ValueSource(strings = { "{\"maxUsers\":3}", "{\"gameMode\":\"CLASSIC\"}", "{}" })
	void testGivenBodyWithoutARequiredField_whenUpdateParty_thenBodyCarriesTheMalformedKey(String body) throws Exception {
		this.mockMvc.perform(this.updateRequestWith(body)) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.request.malformed"));
	}

	// CON-37
	@Test
	void testGivenBodyWithoutARequiredField_whenUpdateParty_thenThePartyIsNotChanged() throws Exception {
		this.mockMvc.perform(this.updateRequestWith("{\"gameMode\":\"CLASSIC\"}"));

		assertThat(this.repository.find(this.party.getCode()).getMaxUsers()).isEqualTo(Party.DEFAULT_MAX_USERS);
	}

	// PARTY-2
	@Test
	void testGivenCapacityOutOfRange_whenUpdateParty_thenBodyCarriesTheOutOfRangeKey() throws Exception {
		this.mockMvc.perform(this.updateRequestWith("{\"gameMode\":\"CLASSIC\",\"maxUsers\":11}")) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.party.max_users_out_of_range"));
	}

	// AI-2, CON-35
	@Test
	void testGivenPartyCodeInThePath_whenAddAi_thenThatPartyHasTwoMembers() throws Exception {
		this.party.allowAis();

		this.mockMvc.perform(post(ADD_AI_URL, this.encodedPartyCode()));

		assertThat(this.repository.find(this.party.getCode()).getUsers()).hasSize(2);
	}

	// AI-2, AI-6, CON-36
	@Test
	void testGivenPartyWithoutAis_whenAddAi_thenBodyCarriesTheAiUnavailableKey() throws Exception {
		this.mockMvc.perform(post(ADD_AI_URL, this.encodedPartyCode())) //
				.andExpect(status().isBadRequest()) //
				.andExpect(jsonPath("$.key").value("exception.party.ai_unavailable"));
	}

	private MockHttpServletRequestBuilder updateRequest() {
		return this.updateRequestWith(BODY);
	}

	private MockHttpServletRequestBuilder updateRequestWith(String body) {
		return put("/party/{partyCode}", this.encodedPartyCode()) //
				.contentType(MediaType.APPLICATION_JSON) //
				.content(body);
	}

	private String encodedPartyCode() {
		byte[] bytes = this.party.getCode().text().getBytes(StandardCharsets.UTF_8);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}
}
