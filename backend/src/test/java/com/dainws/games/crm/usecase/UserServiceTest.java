package com.dainws.games.crm.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.RecordingUserClient;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.GameLifeCycle;
import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.GameStatusSetter;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.MemoryDeckPopulator;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.exception.PartyExceptionCode;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.mode.GameFactory;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.persistence.memory.MemoryUserRepository;
import com.dainws.games.crm.usecase.exception.UserException;
import com.dainws.games.crm.usecase.dto.CreatePartyRequest;

class UserServiceTest {

	private static final int MAX_PLAYERS = 3;
	private static final String TWENTY_CHARACTERS = "abcdefghijklmnopqrst";
	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private static final Duration GRACE_PERIOD = Duration.ofMinutes(5);
	private static final Instant WITHIN_GRACE_PERIOD = NOW.plus(GRACE_PERIOD).minusSeconds(1);
	private static final Instant AFTER_GRACE_PERIOD = NOW.plus(GRACE_PERIOD).plusSeconds(1);
	private static final Duration SESSION_TIMEOUT = Duration.ofHours(24);
	private static final Instant WITHIN_SESSION_TIMEOUT = NOW.plus(SESSION_TIMEOUT).minusSeconds(1);
	private static final Instant AFTER_SESSION_TIMEOUT = NOW.plus(SESSION_TIMEOUT).plusSeconds(1);

	MemoryUserRepository userRepository;
	MemoryPartyRepository partyRepository;
	MemoryGameRepository gameRepository;
	RecordingUserClient userClient;
	UserService userService;

	@BeforeEach
	void beforeEach() {
		this.userRepository = new MemoryUserRepository();
		this.partyRepository = new MemoryPartyRepository();
		this.gameRepository = new MemoryGameRepository();
		PartyService partyService = new PartyService(this.partyRepository);
		this.userClient = new RecordingUserClient();
		partyService.setUserClient(this.userClient);
		partyService.setPartyEventService(
				new PartyEventService(this.partyRepository, this.gameRepository, new ManualTaskScheduler()));
		this.userService = new UserService(this.userRepository, partyService);
		this.userService.setUserClient(this.userClient);
		this.userService.setSessionTimeout(SESSION_TIMEOUT);
		GameService gameService = new GameService(new GameLifeCycle(), this.gameRepository, new GameFactory(this.gameRepository));
		gameService.setPartyRepository(this.partyRepository);
		this.userService.setGameService(gameService);
		this.userService.setDisconnectGracePeriod(GRACE_PERIOD);
		this.userService.setClock(this.clockAt(NOW));
		this.userService.setAiEnabled(false);
		this.userService.setDeck(new MemoryDeckPopulator().populate());
	}

	@Test
	void testGivenRegisteredUser_whenExists_thenIsTrue() {
		User user = new User("user-1", "Name", UserPlatform.WEB);
		this.userRepository.save(user);

		assertThat(this.userService.exists(user.getCode())).isTrue();
	}

	@Test
	void testGivenUserWithoutSocketBeyondTheGracePeriod_whenDeleteDisconnectedUsers_thenUserIsDeleted() {
		User user = this.saveUserWithoutSocketSince(NOW);
		this.userService.setClock(this.clockAt(AFTER_GRACE_PERIOD));

		this.userService.deleteDisconnectedUsers();

		assertThat(this.userRepository.has(user.getCode())).isFalse();
	}

	@Test
	void testGivenUserWithoutSocketWithinTheGracePeriod_whenDeleteDisconnectedUsers_thenUserIsKept() {
		User user = this.saveUserWithoutSocketSince(NOW);
		this.userService.setClock(this.clockAt(WITHIN_GRACE_PERIOD));

		this.userService.deleteDisconnectedUsers();

		assertThat(this.userRepository.has(user.getCode())).isTrue();
	}

	@Test
	void testGivenUserWithSocket_whenDeleteDisconnectedUsers_thenUserIsKept() {
		User user = this.saveUserWithoutSocketSince(NOW);
		user.bindSocket("socket-1");
		this.userService.setClock(this.clockAt(AFTER_GRACE_PERIOD));

		this.userService.deleteDisconnectedUsers();

		assertThat(this.userRepository.has(user.getCode())).isTrue();
	}

	@Test
	void testGivenNewUser_whenCreate_thenGracePeriodStartsNow() {
		User user = new User("user-1", "Name", UserPlatform.WEB);

		this.userService.create(user);

		assertThat(user.hasBeenWithoutSocketLongerThan(GRACE_PERIOD, AFTER_GRACE_PERIOD)).isTrue();
	}

	@Test
	void testGivenDisconnectedUserInParty_whenDeleteDisconnectedUsers_thenUserLeavesTheParty() {
		User user = this.saveUserWithoutSocketSince(NOW);
		Party party = new PartyBuilder() //
				.withOwner(user) //
				.build();
		this.partyRepository.save(party);
		this.userService.setClock(this.clockAt(AFTER_GRACE_PERIOD));

		this.userService.deleteDisconnectedUsers();

		assertThat(this.partyRepository.has(party.getCode())).isFalse();
	}

	// ABSENT-3
	@Test
	void testGivenDisconnectedPlayerInGame_whenDeleteDisconnectedUsers_thenPlayerIsEliminated() throws NotAllowedException {
		User user = this.saveUserWithoutSocketSince(NOW);
		Player player = new UserPlayer(user);
		this.createPartyGame(user, player, Status.IN_PROGRESS);
		this.userService.setClock(this.clockAt(AFTER_GRACE_PERIOD));

		this.userService.deleteDisconnectedUsers();

		assertThat(player.isAlive()).isFalse();
	}

	// ABSENT-3
	@Test
	void testGivenDisconnectedPlayerInGame_whenDeleteDisconnectedUsers_thenUserIsDeleted() throws NotAllowedException {
		User user = this.saveUserWithoutSocketSince(NOW);
		this.createPartyGame(user, new UserPlayer(user), Status.IN_PROGRESS);
		this.userService.setClock(this.clockAt(AFTER_GRACE_PERIOD));

		this.userService.deleteDisconnectedUsers();

		assertThat(this.userRepository.has(user.getCode())).isFalse();
	}

	// ABSENT-3
	@Test
	void testGivenDisconnectedPlayerInGame_whenDeleteDisconnectedUsers_thenTheyStayInThePartyUntilItUnlocks() throws NotAllowedException {
		User user = this.saveUserWithoutSocketSince(NOW);
		Party party = this.createPartyGame(user, new UserPlayer(user), Status.IN_PROGRESS);
		this.userService.setClock(this.clockAt(AFTER_GRACE_PERIOD));

		this.userService.deleteDisconnectedUsers();

		assertThat(this.partyRepository.find(party.getCode()).has(user)).isTrue();
	}

	// USER-7
	@Test
	void testGivenConnectedUserWithoutRequestsBeyondTheSessionTimeout_whenDeleteDisconnectedUsers_thenUserIsDeleted() {
		User user = this.createConnectedUser();
		this.userService.setClock(this.clockAt(AFTER_SESSION_TIMEOUT));

		this.userService.deleteDisconnectedUsers();

		assertFalse(this.userRepository.has(user.getCode()));
	}

	// USER-7
	@Test
	void testGivenConnectedUserWithinTheSessionTimeout_whenDeleteDisconnectedUsers_thenUserIsKept() {
		User user = this.createConnectedUser();
		this.userService.setClock(this.clockAt(WITHIN_SESSION_TIMEOUT));

		this.userService.deleteDisconnectedUsers();

		assertTrue(this.userRepository.has(user.getCode()));
	}

	// USER-7
	@Test
	void testGivenConnectedUserWhoRequestedAgain_whenDeleteDisconnectedUsers_thenUserIsKept() {
		User user = this.createConnectedUser();
		this.userService.setClock(this.clockAt(WITHIN_SESSION_TIMEOUT));
		this.userService.registerRequestOf(user.getCode());
		this.userService.setClock(this.clockAt(AFTER_SESSION_TIMEOUT));

		this.userService.deleteDisconnectedUsers();

		assertTrue(this.userRepository.has(user.getCode()));
	}

	// USER-7
	@Test
	void testGivenExpiredSession_whenDeleteDisconnectedUsers_thenTheirSocketsAreClosed() {
		User user = this.createConnectedUser();
		this.userService.setClock(this.clockAt(AFTER_SESSION_TIMEOUT));

		this.userService.deleteDisconnectedUsers();

		assertEquals(List.of(user), this.userClient.getDisconnected());
	}

	// USER-7, ABSENT-3
	@Test
	void testGivenPlayerWithExpiredSession_whenDeleteDisconnectedUsers_thenPlayerIsEliminated() throws NotAllowedException {
		User user = this.createConnectedUser();
		Player player = new UserPlayer(user);
		this.createPartyGame(user, player, Status.IN_PROGRESS);
		this.userService.setClock(this.clockAt(AFTER_SESSION_TIMEOUT));

		this.userService.deleteDisconnectedUsers();

		assertFalse(player.isAlive());
	}

	@Test
	void testGivenUnknownUser_whenRegisterRequestOf_thenNothingHappens() {
		assertDoesNotThrow(() -> this.userService.registerRequestOf(new User("user-1", "Name", UserPlatform.WEB).getCode()));
	}

	@Test
	void testGivenNewUser_whenCreate_thenSessionTimeoutStartsNow() {
		User user = new User("user-1", "Name", UserPlatform.WEB);

		this.userService.create(user);

		assertTrue(user.hasBeenWithoutRequestsLongerThan(SESSION_TIMEOUT, AFTER_SESSION_TIMEOUT));
	}

	// USER-4
	@Test
	void testGivenNameWithSurroundingSpaces_whenRename_thenNameIsStoredTrimmed() throws NotAllowedException {
		User user = this.saveUser();

		this.userService.rename(user.getCode(), "  Gamer  ");

		assertEquals("Gamer", this.userRepository.find(user.getCode()).getName());
	}

	// USER-4
	@Test
	void testGivenNameOfThreeCharactersAfterTrim_whenRename_thenNameIsChanged() throws NotAllowedException {
		User user = this.saveUser();

		this.userService.rename(user.getCode(), "  abc ");

		assertEquals("abc", user.getName());
	}

	// USER-4
	@Test
	void testGivenNameOfTwentyCharacters_whenRename_thenNameIsChanged() throws NotAllowedException {
		User user = this.saveUser();

		this.userService.rename(user.getCode(), TWENTY_CHARACTERS);

		assertEquals(TWENTY_CHARACTERS, user.getName());
	}

	// USER-4
	@ParameterizedTest
	@ValueSource(strings = { "", "   ", "ab", "  ab  ", TWENTY_CHARACTERS + "x" })
	void testGivenNameOutOfRange_whenRename_thenInvalidUsername(String name) {
		User user = this.saveUser();

		NotAllowedException exception = assertThrows(NotAllowedException.class,
				() -> this.userService.rename(user.getCode(), name));

		assertEquals("exception.user.invalid_username", exception.getCodeValue());
	}

	// USER-4
	@Test
	void testGivenNameOutOfRange_whenRename_thenNameIsKept() {
		User user = this.saveUser();

		assertThrows(NotAllowedException.class, () -> this.userService.rename(user.getCode(), "ab"));

		assertEquals("Name", user.getName());
	}

	@Test
	void testGivenUnknownUser_whenRename_thenUserNotFound() {
		NotFoundException exception = assertThrows(NotFoundException.class,
				() -> this.userService.rename(new User("user-1", "Name", UserPlatform.WEB).getCode(), "Gamer"));

		assertEquals("exception.user.not_found", exception.getCode().value());
	}

	// USER-3
	@Test
	void testGivenUserInParty_whenRename_thenInParty() {
		User user = this.saveUser();
		Party party = new PartyBuilder() //
				.withOwner(user) //
				.build();
		this.partyRepository.save(party);

		UserException exception = assertThrows(UserException.class, () -> this.userService.rename(user.getCode(), "Gamer"));

		assertEquals("exception.user.in_party", exception.getCodeValue());
	}

	// USER-3
	@ParameterizedTest
	@EnumSource(value = Status.class, names = { "LOADING", "IN_PROGRESS" })
	void testGivenUserWithGame_whenRename_thenInParty(Status status) throws NotAllowedException {
		User user = this.saveUser();
		this.createPartyGame(user, new UserPlayer(user), status);

		UserException exception = assertThrows(UserException.class, () -> this.userService.rename(user.getCode(), "Gamer"));

		assertEquals("exception.user.in_party", exception.getCodeValue());
	}

	// USER-3
	@Test
	void testGivenUserInParty_whenRename_thenNameIsKept() {
		User user = this.saveUser();
		Party party = new PartyBuilder() //
				.withOwner(user) //
				.build();
		this.partyRepository.save(party);

		assertThrows(UserException.class, () -> this.userService.rename(user.getCode(), "Gamer"));

		assertEquals("Name", user.getName());
	}

	// USER-3
	@Test
	void testGivenUserInParty_whenRename_thenNothingIsSent() {
		User user = this.saveUser();
		Party party = new PartyBuilder() //
				.withOwner(user) //
				.build();
		this.partyRepository.save(party);

		assertThrows(UserException.class, () -> this.userService.rename(user.getCode(), "Gamer"));

		assertTrue(this.userClient.getRecipients().isEmpty());
	}

	// USER-3
	@Test
	void testGivenUserWhoLeftTheirParty_whenRename_thenNameIsChanged() throws NotAllowedException {
		User user = this.saveUser();
		Party party = new PartyBuilder() //
				.withOwner(user) //
				.build();
		party.add(new User("user-2", "Other", UserPlatform.WEB));
		party.remove(user);
		this.partyRepository.save(party);

		this.userService.rename(user.getCode(), "Gamer");

		assertEquals("Gamer", user.getName());
	}

	// AI-17
	@Test
	void testGivenLastPersonOfAGameWithAnAi_whenDelete_thenThePartyIsRemoved() throws NotAllowedException {
		User user = this.saveUser();
		Party party = this.createPartyGameWithAnAi(user, new UserPlayer(user));

		this.userService.delete(user.getCode());

		assertFalse(this.partyRepository.has(party.getCode()));
	}

	// AI-17
	@Test
	void testGivenLastPersonOfAGameWithAnAi_whenDelete_thenTheGameIsRemoved() throws NotAllowedException {
		User user = this.saveUser();
		Party party = this.createPartyGameWithAnAi(user, new UserPlayer(user));
		GameCode gameCode = party.getCurrentGame();

		this.userService.delete(user.getCode());

		assertFalse(this.gameRepository.exists(gameCode));
	}

	// AI-17: the game is removed without publishing the elimination
	@Test
	void testGivenLastPersonOfAGameWithAnAi_whenDelete_thenTheirPlayerIsNotEliminated() throws NotAllowedException {
		User user = this.saveUser();
		Player player = new UserPlayer(user);
		this.createPartyGameWithAnAi(user, player);

		this.userService.delete(user.getCode());

		assertTrue(player.isAlive());
	}

	private User createConnectedUser() {
		User user = new User("user-1", "Name", UserPlatform.WEB);
		this.userService.create(user);
		user.bindSocket("socket-1");
		return user;
	}

	private User saveUser() {
		User user = new User("user-1", "Name", UserPlatform.WEB);
		this.userRepository.save(user);
		return user;
	}

	private Party createPartyGameWithAnAi(User user, Player player) throws NotAllowedException {
		Party party = new PartyBuilder() //
				.withOwner(user) //
				.build();
		party.allowAis();
		party.addAi();
		User ai = party.getUsers().get(1);

		Game game = new GameBuilder() //
				.withPlayers(player, new UserPlayer(ai)) //
				.build();
		this.gameRepository.save(game);
		party.setCurrentGame(game.getCode());
		this.partyRepository.save(party);
		return party;
	}

	private Party createPartyGame(User user, Player player, Status status) throws NotAllowedException {
		User other = new User("user-2", "Other", UserPlatform.WEB);
		Game game = new GameBuilder() //
				.withPlayers(player, new UserPlayer(other)) //
				.build();
		GameStatusSetter.setStatus(game, status);
		this.gameRepository.save(game);

		Party party = new PartyBuilder() //
				.withOwner(user) //
				.build();
		party.add(other);
		party.setCurrentGame(game.getCode());
		this.partyRepository.save(party);
		return party;
	}

	@Test
	void testGivenUnknownUser_whenExists_thenIsFalse() {
		User user = new User("user-1", "Name", UserPlatform.WEB);

		assertThat(this.userService.exists(user.getCode())).isFalse();
	}

	@Test
	void testGivenCreatePartyRequest_whenCreateParty_thenPartyHasTheRequestedMaxPlayers() throws NotAllowedException {
		User owner = this.saveUser();
		CreatePartyRequest request = new CreatePartyRequest();
		request.setMaxUsers(MAX_PLAYERS);

		Party party = this.userService.createParty(owner, request);

		assertThat(party.getMaxUsers()).isEqualTo(MAX_PLAYERS);
	}

	@Test
	void testGivenSessionCopyOfTheOwner_whenCreateParty_thenPartyHoldsTheStoredUser() throws NotAllowedException {
		User stored = this.saveUser();

		Party party = this.userService.createParty(stored.clone(), new CreatePartyRequest());

		assertSame(stored, party.getOwner());
	}

	// DECK-1
	@Test
	void testGivenServerDeck_whenCreateParty_thenThePartyHoldsTheServerDeck() throws NotAllowedException {
		Deck serverDeck = new MemoryDeckPopulator().populate();
		this.userService.setDeck(serverDeck);
		User owner = this.saveUser();

		Party party = this.userService.createParty(owner, new CreatePartyRequest());

		assertSame(serverDeck, party.getDeck());
	}

	// DECK-4
	@Test
	void testGivenServerDeckWithoutLeader_whenCreateParty_thenThePartyIsNotStored() {
		this.userService.setDeck(new MemoryCardRepository());
		User owner = this.saveUser();

		assertThrows(NotAllowedException.class, () -> this.userService.createParty(owner, new CreatePartyRequest()));

		assertThat(this.userService.getParties()).isEmpty();
	}

	// AI-6
	@Test
	void testGivenServerWithoutAis_whenCreateParty_thenThePartyDoesNotAllowAis() throws NotAllowedException {
		User owner = this.saveUser();

		Party party = this.userService.createParty(owner, new CreatePartyRequest());

		assertFalse(party.isAiAvailable());
	}

	// AI-6
	@Test
	void testGivenServerWithAis_whenCreateParty_thenThePartyAllowsAis() throws NotAllowedException {
		this.userService.setAiEnabled(true);
		User owner = this.saveUser();

		Party party = this.userService.createParty(owner, new CreatePartyRequest());

		assertTrue(party.isAiAvailable());
	}

	// PARTY-2
	@Test
	void testGivenCreatePartyRequestWithoutMaxUsers_whenCreateParty_thenPartyHasTheDefaultCapacity() throws NotAllowedException {
		User owner = this.saveUser();

		Party party = this.userService.createParty(owner, new CreatePartyRequest());

		assertEquals(4, party.getMaxUsers());
	}

	// PARTY-2
	@ParameterizedTest
	@ValueSource(ints = { 0, 1, 11 })
	void testGivenCapacityOutOfRange_whenCreateParty_thenCodeIsMaxUsersOutOfRange(int maxUsers) {
		User owner = this.saveUser();
		CreatePartyRequest request = new CreatePartyRequest();
		request.setMaxUsers(maxUsers);

		NotAllowedException exception = assertThrows(NotAllowedException.class,
				() -> this.userService.createParty(owner, request));

		assertEquals(PartyExceptionCode.MAX_USERS_OUT_OF_RANGE, exception.getCode());
	}

	// PARTY-2
	@Test
	void testGivenCapacityOutOfRange_whenCreateParty_thenNoPartyIsCreated() {
		User owner = this.saveUser();
		CreatePartyRequest request = new CreatePartyRequest();
		request.setMaxUsers(1);

		assertThrows(NotAllowedException.class, () -> this.userService.createParty(owner, request));

		assertTrue(this.partyRepository.findAll().isEmpty());
	}

	private User saveUserWithoutSocketSince(Instant since) {
		User user = new User("user-1", "Name", UserPlatform.WEB);
		user.startWaitingForSocket(since);
		this.userRepository.save(user);
		return user;
	}

	private Clock clockAt(Instant instant) {
		return Clock.fixed(instant, ZoneOffset.UTC);
	}
}
