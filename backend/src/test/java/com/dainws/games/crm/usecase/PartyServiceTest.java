package com.dainws.games.crm.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.RecordingUserClient;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.UserPlayer;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.PartyExceptionCode;
import com.dainws.games.crm.persistence.memory.DeckArrivingPartyRepository;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.usecase.exception.PartyException;

class PartyServiceTest {

	RecordingUserClient userClient;
	MemoryPartyRepository partyRepository;
	MemoryGameRepository gameRepository;

	@Test
	void testGivenUserWithoutParty_whenLeaveDeletedUser_thenDoesNotFail() {
		PartyService partyService = new PartyService(new MemoryPartyRepository());
		User user = new User("user-1", "Name", UserPlatform.WEB);

		assertDoesNotThrow(() -> partyService.leaveDeletedUser(user));
	}

	@Test
	void testGivenUserWithoutParty_whenCreateParty_thenPartyIsSaved() {
		MemoryPartyRepository repository = new MemoryPartyRepository();
		PartyService partyService = new PartyService(repository);
		Party party = this.createPartyOwnedBy("user-1");

		partyService.createParty(party);

		assertThat(repository.has(party.getCode())).isTrue();
	}

	@Test
	void testGivenUserAlreadyInParty_whenCreateParty_thenFails() {
		PartyService partyService = new PartyService(new MemoryPartyRepository());
		partyService.createParty(this.createPartyOwnedBy("user-1"));
		Party another = this.createPartyOwnedBy("user-1");

		assertThrows(PartyException.class, () -> partyService.createParty(another));
	}

	@Test
	void testGivenPartyWithOwner_whenUserJoinsParty_thenEveryMemberReceivesThePartyInfo() {
		PartyService partyService = new PartyService(new MemoryPartyRepository());
		RecordingUserClient userClient = new RecordingUserClient();
		partyService.setUserClient(userClient);
		Party party = this.createPartyOwnedBy("owner");
		partyService.createParty(party);
		User joiner = new User("joiner", "Name", UserPlatform.WEB);

		partyService.joinParty(party.getCode(), joiner);

		assertThat(userClient.getRecipients()).containsExactlyInAnyOrder(party.getOwner(), joiner);
	}

	// UPLOAD-6
	@Test
	void testGivenPartyWithUploadedDeck_whenTheLastPersonLeaves_thenTheDeckIsUnusedSinceThen() throws NotAllowedException {
		Instant now = Instant.parse("2026-01-01T10:00:00Z");
		PartyService partyService = new PartyService(new MemoryPartyRepository());
		partyService.setClock(Clock.fixed(now, ZoneOffset.UTC));
		UploadedDeck deck = new UploadedDeckBuilder().build();
		Party party = this.createPartyOwnedBy("owner");
		party.changeDeck(deck, Instant.EPOCH);
		partyService.createParty(party);

		partyService.leaveParty(party.getCode(), party.getOwner());

		assertEquals(now, deck.getUnusedSince());
	}

	// UPLOAD-3
	@Test
	@Timeout(10)
	void testGivenDeckThatArrivesWhileThePartyIsRemoved_whenTheLastPersonLeaves_thenItIsRejected() throws Exception {
		try (RivalThread rival = new RivalThread()) {
			PartyService partyService = new PartyService(new DeckArrivingPartyRepository(rival));
			partyService.setClock(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
			Party party = this.createPartyOwnedBy("owner");
			partyService.createParty(party);

			partyService.leaveParty(party.getCode(), party.getOwner());
			ExecutionException rejection = assertThrows(ExecutionException.class, rival::finish);

			assertInstanceOf(PartyException.class, rejection.getCause());
		}
	}

	// SPEC-3
	@Test
	void testGivenSpectatorInLockedParty_whenLeaveParty_thenIsNoLongerMember() {
		LockedGame locked = this.lockPartyOfTwo();
		locked.spectator().die();

		locked.service().leaveParty(locked.party().getCode(), locked.leaver());

		assertThat(locked.party().has(locked.leaver())).isFalse();
	}

	// SPEC-3
	@Test
	void testGivenSpectatorInLockedParty_whenLeaveParty_thenStopsReceivingTheGameEvents() {
		LockedGame locked = this.lockPartyOfTwo();
		locked.spectator().die();

		locked.service().leaveParty(locked.party().getCode(), locked.leaver());

		assertThat(locked.spectator().hasLeft()).isTrue();
	}

	// SPEC-3, PARTY-6
	@Test
	void testGivenPlayerWhoIsNotSpectatorInLockedParty_whenLeaveParty_thenCodeIsPartyLocked() {
		LockedGame locked = this.lockPartyOfTwo();

		PartyException exception = assertThrows(PartyException.class,
				() -> locked.service().leaveParty(locked.party().getCode(), locked.leaver()));

		assertThat(exception.getCode()).isEqualTo(PartyExceptionCode.LOCKED);
	}

	// SPEC-3
	@Test
	void testGivenSpectatorInLockedParty_whenLeaveParty_thenTheRemainingMembersReceiveThePartyInfo() {
		LockedGame locked = this.lockPartyOfTwo();
		locked.spectator().die();

		locked.service().leaveParty(locked.party().getCode(), locked.leaver());

		assertThat(locked.userClient().getRecipients()).containsExactly(locked.party().getOwner());
	}

	// PARTY-6
	@Test
	void testGivenUserWhoIsNotMember_whenLeaveParty_thenCodeIsUserNotInParty() {
		PartyService partyService = this.createService();
		Party party = this.createPartyOwnedBy("owner");
		partyService.createParty(party);
		User stranger = new User("stranger", "Name", UserPlatform.WEB);

		PartyException exception = assertThrows(PartyException.class, () -> partyService.leaveParty(party.getCode(), stranger));

		assertEquals(PartyExceptionCode.USER_NOT_IN_PARTY, exception.getCode());
	}

	// PARTY-6
	@Test
	void testGivenUserWhoIsNotMember_whenLeaveParty_thenTheMembersReceiveNothing() {
		PartyService partyService = this.createService();
		Party party = this.createPartyOwnedBy("owner");
		partyService.createParty(party);
		User stranger = new User("stranger", "Name", UserPlatform.WEB);

		assertThrows(PartyException.class, () -> partyService.leaveParty(party.getCode(), stranger));

		assertTrue(this.userClient.getRecipients().isEmpty());
	}

	// PARTY-7
	@Test
	void testGivenOwnerAndTwoMembers_whenOwnerLeaves_thenTheOneWhoJoinedFirstIsOwner() {
		PartyService partyService = this.createService();
		Party party = this.createPartyOwnedBy("owner");
		partyService.createParty(party);
		User first = new User("first", "Name", UserPlatform.WEB);
		User second = new User("second", "Name", UserPlatform.WEB);
		partyService.joinParty(party.getCode(), first);
		partyService.joinParty(party.getCode(), second);

		partyService.leaveParty(party.getCode(), party.getOwner());

		assertTrue(party.isOwner(first));
	}

	// AI-5, PARTY-8
	@Test
	void testGivenOwnerAndTwoAis_whenOwnerLeaves_thenThePartyIsRemoved() throws NotAllowedException {
		MemoryPartyRepository repository = new MemoryPartyRepository();
		PartyService partyService = new PartyService(repository);
		Party party = this.createPartyOwnedBy("owner");
		party.allowAis();
		party.addAi();
		party.addAi();
		partyService.createParty(party);

		partyService.leaveParty(party.getCode(), party.getOwner());

		assertFalse(repository.has(party.getCode()));
	}

	// PARTY-4
	@Test
	void testGivenLockedAndUnlockedParties_whenGetParties_thenOnlyTheUnlockedOneIsListed() {
		PartyService partyService = this.createService();
		Party unlocked = this.createPartyOwnedBy("owner-1");
		Party locked = this.createPartyOwnedBy("owner-2");
		locked.setCurrentGame(new GameCode());
		partyService.createParty(unlocked);
		partyService.createParty(locked);

		assertEquals(List.of(unlocked), partyService.getParties());
	}

	// PARTY-4
	@Test
	void testGivenFullParty_whenGetParties_thenItIsListed() throws NotAllowedException {
		PartyService partyService = this.createService();
		Party full = this.createPartyOwnedBy("owner");
		full.setMaxUsers(2);
		full.add(new User("member", "Name", UserPlatform.WEB));
		partyService.createParty(full);

		assertEquals(List.of(full), partyService.getParties());
	}

	// AI-17
	@Test
	void testGivenLastPersonAsSpectatorWithAnAi_whenLeaveParty_thenThePartyIsRemoved() throws NotAllowedException {
		LockedGame locked = this.lockPartyOfAPersonAndAnAi();
		locked.spectator().die();

		locked.service().leaveParty(locked.party().getCode(), locked.leaver());

		assertFalse(this.partyRepository.has(locked.party().getCode()));
	}

	// AI-17
	@Test
	void testGivenLastPersonAsSpectatorWithAnAi_whenLeaveParty_thenTheGameIsRemoved() throws NotAllowedException {
		LockedGame locked = this.lockPartyOfAPersonAndAnAi();
		GameCode gameCode = locked.party().getCurrentGame();
		locked.spectator().die();

		locked.service().leaveParty(locked.party().getCode(), locked.leaver());

		assertFalse(this.gameRepository.exists(gameCode));
	}

	// AI-17
	@Test
	void testGivenLastPersonAsSpectatorWithAnAi_whenLeaveParty_thenNothingIsSent() throws NotAllowedException {
		LockedGame locked = this.lockPartyOfAPersonAndAnAi();
		locked.spectator().die();

		locked.service().leaveParty(locked.party().getCode(), locked.leaver());

		assertTrue(locked.userClient().getRecipients().isEmpty());
	}

	private PartyService createService() {
		PartyService partyService = new PartyService(new MemoryPartyRepository());
		this.userClient = new RecordingUserClient();
		partyService.setUserClient(this.userClient);
		return partyService;
	}

	private LockedGame lockPartyOfAPersonAndAnAi() throws NotAllowedException {
		this.partyRepository = new MemoryPartyRepository();
		this.gameRepository = new MemoryGameRepository();
		PartyService partyService = new PartyService(this.partyRepository);
		partyService.setGameRepository(this.gameRepository);
		partyService.setPartyEventService(
				new PartyEventService(this.partyRepository, this.gameRepository, new ManualTaskScheduler()));
		RecordingUserClient userClient = new RecordingUserClient();
		partyService.setUserClient(userClient);

		Party party = this.createPartyOwnedBy("owner");
		party.allowAis();
		party.addAi();
		User ai = party.getUsers().get(1);
		partyService.createParty(party);

		UserPlayer spectator = new UserPlayer(party.getOwner());
		Game game = new GameBuilder().withPlayers(spectator, new UserPlayer(ai)).build();
		this.gameRepository.save(game);
		party.setCurrentGame(game.getCode());

		return new LockedGame(partyService, party, party.getOwner(), spectator, userClient);
	}

	private LockedGame lockPartyOfTwo() {
		MemoryPartyRepository partyRepository = new MemoryPartyRepository();
		MemoryGameRepository gameRepository = new MemoryGameRepository();
		PartyService partyService = new PartyService(partyRepository);
		partyService.setGameRepository(gameRepository);
		partyService.setUserClient(new RecordingUserClient());

		Party party = this.createPartyOwnedBy("owner");
		User leaver = new User("leaver", "Name", UserPlatform.WEB);
		partyService.createParty(party);
		partyService.joinParty(party.getCode(), leaver);
		RecordingUserClient userClient = new RecordingUserClient();
		partyService.setUserClient(userClient);

		UserPlayer ownerPlayer = new UserPlayer(party.getOwner());
		UserPlayer spectator = new UserPlayer(leaver);
		Game game = new GameBuilder().withPlayers(ownerPlayer, spectator).build();
		gameRepository.save(game);
		party.setCurrentGame(game.getCode());

		return new LockedGame(partyService, party, leaver, spectator, userClient);
	}

	private Party createPartyOwnedBy(String userCode) {
		return new PartyBuilder() //
				.withOwner(new User(userCode, "Name", UserPlatform.WEB)) //
				.build();
	}
}
