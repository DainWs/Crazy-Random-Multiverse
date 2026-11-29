package com.dainws.games.crm.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.dainws.games.crm.domain.builder.PlayerBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameLifeCycle;
import com.dainws.games.crm.domain.core.GameLifeCycle.Status;
import com.dainws.games.crm.domain.core.GameStatusSetter;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.exception.PartyExceptionCode;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.domain.mode.GameModes;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.persistence.memory.MemoryUserRepository;
import com.dainws.games.crm.services.exception.UserException;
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
		this.userService = new UserService(this.userRepository, partyService);
		this.userService.setUserClient(this.userClient);
		this.userService.setSessionTimeout(SESSION_TIMEOUT);
		GameService gameService = new GameService(new GameLifeCycle(), this.gameRepository, List.of());
		gameService.setPartyRepository(this.partyRepository);
		this.userService.setGameService(gameService);
		this.userService.setDisconnectGracePeriod(GRACE_PERIOD);
		this.userService.setClock(this.clockAt(NOW));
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
		Party party = new Party(user, GameModes.CLASSIC);
		this.partyRepository.save(party);
		this.userService.setClock(this.clockAt(AFTER_GRACE_PERIOD));

		this.userService.deleteDisconnectedUsers();

		assertThat(this.partyRepository.has(party.getCode())).isFalse();
	}

	// ABSENT-3
	@Test
	void testGivenDisconnectedPlayerInGame_whenDeleteDisconnectedUsers_thenPlayerIsEliminated() {
		User user = this.saveUserWithoutSocketSince(NOW);
		Player player = new UserPlayer(user);
		this.createPartyGame(user, player, Status.IN_PROGRESS);
		this.userService.setClock(this.clockAt(AFTER_GRACE_PERIOD));

		this.userService.deleteDisconnectedUsers();

		assertThat(player.isAlive()).isFalse();
	}

	// ABSENT-3
	@Test
	void testGivenDisconnectedPlayerInGame_whenDeleteDisconnectedUsers_thenUserIsDeleted() {
		User user = this.saveUserWithoutSocketSince(NOW);
		this.createPartyGame(user, new UserPlayer(user), Status.IN_PROGRESS);
		this.userService.setClock(this.clockAt(AFTER_GRACE_PERIOD));

		this.userService.deleteDisconnectedUsers();

		assertThat(this.userRepository.has(user.getCode())).isFalse();
	}

	// ABSENT-3
	@Test
	void testGivenDisconnectedPlayerInGame_whenDeleteDisconnectedUsers_thenTheyStayInThePartyUntilItUnlocks() {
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
	void testGivenPlayerWithExpiredSession_whenDeleteDisconnectedUsers_thenPlayerIsEliminated() {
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
	@ParameterizedTest
	@EnumSource(value = Status.class, names = { "LOADING", "IN_PROGRESS" })
	void testGivenUserWithGame_whenRename_thenInGame(Status status) {
		User user = this.saveUser();
		this.createPartyGame(user, new UserPlayer(user), status);

		UserException exception = assertThrows(UserException.class, () -> this.userService.rename(user.getCode(), "Gamer"));

		assertEquals("exception.user.in_game", exception.getCodeValue());
	}

	// USER-3
	@Test
	void testGivenUserWithGame_whenRename_thenNameIsKept() {
		User user = this.saveUser();
		this.createPartyGame(user, new UserPlayer(user), Status.IN_PROGRESS);

		assertThrows(UserException.class, () -> this.userService.rename(user.getCode(), "Gamer"));

		assertEquals("Name", user.getName());
	}

	// USER-3
	@Test
	void testGivenSpectatorWhoLeftTheGame_whenRename_thenNameIsChanged() throws NotAllowedException {
		User user = this.saveUser();
		UserPlayer player = new UserPlayer(user);
		this.createPartyGame(user, player, Status.IN_PROGRESS);
		player.changeToSpectator();
		player.leave();

		this.userService.rename(user.getCode(), "Gamer");

		assertEquals("Gamer", user.getName());
	}

	// USER-3
	@Test
	void testGivenPartyWithoutGame_whenRename_thenNameIsChanged() throws NotAllowedException {
		User user = this.saveUser();
		this.partyRepository.save(new Party(user, GameModes.CLASSIC));

		this.userService.rename(user.getCode(), "Gamer");

		assertEquals("Gamer", user.getName());
	}

	// PARTY-10
	@Test
	void testGivenUserInParty_whenRename_thenEveryMemberReceivesTheParty() throws Exception {
		User owner = this.saveUser();
		User member = new User("user-2", "Other", UserPlatform.WEB);
		Party party = new Party(owner, GameModes.CLASSIC);
		party.add(member);
		this.userRepository.save(member);
		this.partyRepository.save(party);

		this.userService.rename(member.getCode(), "Gamer");

		assertEquals(Set.of(owner, member), Set.copyOf(this.userClient.getRecipients()));
	}

	// PARTY-10
	@Test
	void testGivenUserWithoutParty_whenRename_thenNothingIsSent() throws NotAllowedException {
		User user = this.saveUser();

		this.userService.rename(user.getCode(), "Gamer");

		assertTrue(this.userClient.getRecipients().isEmpty());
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

	private Party createPartyGame(User user, Player player, Status status) {
		Game game = new GameBuilder() //
				.withPlayers(player, new PlayerBuilder().build()) //
				.build();
		GameStatusSetter.setStatus(game, status);
		this.gameRepository.save(game);

		Party party = new Party(user, GameModes.CLASSIC);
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

	// PARTY-11
	@Test
	void testGivenOwnerWhoRenamesAfterCreatingTheParty_whenGetPartyOwner_thenPartyShowsTheNewName() throws NotAllowedException {
		User stored = this.saveUser();
		Party party = this.userService.createParty(stored.clone(), new CreatePartyRequest());

		this.userService.rename(stored.getCode(), "Gamer");

		assertEquals("Gamer", party.getOwner().getName());
	}

	// PARTY-10
	@Test
	void testGivenMemberWhoRenamesAfterJoining_whenGetPartyUsers_thenPartyShowsTheNewName() throws NotAllowedException {
		User owner = this.saveUser();
		Party party = this.userService.createParty(owner, new CreatePartyRequest());
		User member = new User("user-2", "Other", UserPlatform.WEB);
		this.userRepository.save(member);
		this.userService.joinParty(party.getCode(), member.clone());

		this.userService.rename(member.getCode(), "Gamer");

		assertEquals("Gamer", party.getUser(member.getCode()).getName());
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
