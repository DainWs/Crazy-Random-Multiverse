package com.dainws.games.crm.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.core.GameLifeCycle;
import com.dainws.games.crm.domain.mode.GameFactory;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.persistence.memory.MemoryUserRepository;
import com.dainws.games.crm.usecase.GameService;
import com.dainws.games.crm.usecase.PartyService;
import com.dainws.games.crm.usecase.UserService;
import com.dainws.games.crm.usecase.communication.SessionUserResolver;

class SessionActivityFilterTest {

	private static final String USER_CODE = "user-1";
	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private static final Duration SESSION_TIMEOUT = Duration.ofHours(24);
	private static final Instant REQUEST_TIME = NOW.plus(SESSION_TIMEOUT).minusSeconds(1);
	private static final Instant AFTER_FIRST_TIMEOUT = NOW.plus(SESSION_TIMEOUT).plusSeconds(1);

	MemoryUserRepository userRepository;
	UserService userService;
	SessionActivityFilter filter;
	User user;

	@BeforeEach
	void beforeEach() {
		this.userRepository = new MemoryUserRepository();
		MemoryPartyRepository partyRepository = new MemoryPartyRepository();
		this.userService = new UserService(this.userRepository, new PartyService(partyRepository));
		MemoryGameRepository gameRepository = new MemoryGameRepository();
		GameService gameService = new GameService(new GameLifeCycle(), gameRepository, new GameFactory(gameRepository));
		gameService.setPartyRepository(partyRepository);
		this.userService.setGameService(gameService);
		this.userService.setSessionTimeout(SESSION_TIMEOUT);
		this.userService.setClock(Clock.fixed(NOW, ZoneOffset.UTC));
		this.user = new User(USER_CODE, "Name", UserPlatform.WEB);
		this.userService.create(this.user);
		this.filter = new SessionActivityFilter(this.userService);
	}

	// USER-7
	@Test
	void testGivenRequestOfRegisteredUser_whenFilter_thenSessionTimeoutCountsFromIt() throws Exception {
		this.userService.setClock(Clock.fixed(REQUEST_TIME, ZoneOffset.UTC));

		this.filter.doFilter(this.requestWithUserCode(USER_CODE), new MockHttpServletResponse(), new MockFilterChain());

		assertFalse(this.user.hasBeenWithoutRequestsLongerThan(SESSION_TIMEOUT, AFTER_FIRST_TIMEOUT));
	}

	// USER-7
	@Test
	void testGivenRequestWithoutSession_whenFilter_thenSessionTimeoutKeepsCountingFromTheLastRequest() throws Exception {
		this.userService.setClock(Clock.fixed(REQUEST_TIME, ZoneOffset.UTC));

		this.filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), new MockFilterChain());

		assertTrue(this.user.hasBeenWithoutRequestsLongerThan(SESSION_TIMEOUT, AFTER_FIRST_TIMEOUT));
	}

	@Test
	void testGivenRequestOfDeletedUser_whenFilter_thenRequestGoesOn() throws Exception {
		MockFilterChain chain = new MockFilterChain();
		MockHttpServletRequest request = this.requestWithUserCode("user-2");

		this.filter.doFilter(request, new MockHttpServletResponse(), chain);

		assertEquals(request, chain.getRequest());
	}

	private MockHttpServletRequest requestWithUserCode(String userCode) {
		MockHttpSession session = new MockHttpSession();
		session.setAttribute(SessionUserResolver.USER_CODE_ATTRIBUTE, userCode);

		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setSession(session);
		return request;
	}
}
