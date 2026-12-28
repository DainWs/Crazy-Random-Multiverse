package com.dainws.games.crm.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.dainws.games.crm.domain.builder.PartyBuilder;
import com.dainws.games.crm.domain.builder.UploadedDeckBuilder;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.PartyExceptionCode;
import com.dainws.games.crm.domain.mode.GameModes;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;

class PartyTest {

	private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

	private User owner;
	private User newcomer;
	private Party party;

	@BeforeEach
	void beforeEach() {
		this.owner = new User("user-1", "Owner", UserPlatform.WEB);
		this.newcomer = new User("user-2", "Newcomer", UserPlatform.WEB);
		this.party = new PartyBuilder() //
				.withOwner(this.owner) //
				.build();
		this.party.allowAis();
	}

	// DECK-4
	@Test
	void testGivenDeckWithoutLeader_whenCreateWithDeck_thenCodeIsDeckWithoutLeader() {
		Deck deckWithoutLeader = new MemoryCardRepository();

		NotAllowedException exception = assertThrows(NotAllowedException.class,
				() -> Party.createWithDeck(this.owner, GameModes.CLASSIC, deckWithoutLeader));

		assertEquals(PartyExceptionCode.DECK_WITHOUT_LEADER, exception.getCode());
	}

	// DECK-4
	@Test
	void testGivenDeckWithALeader_whenCreateWithDeck_thenThePartyHoldsTheDeck() throws NotAllowedException {
		MemoryCardRepository deckWithLeader = new MemoryCardRepository();
		deckWithLeader.set(new Leader(0));

		Party createdParty = Party.createWithDeck(this.owner, GameModes.CLASSIC, deckWithLeader);

		assertSame(deckWithLeader, createdParty.getDeck());
	}

	// UPLOAD-1
	@Test
	void testGivenUploadedDeck_whenChangeDeck_thenThePartyPlaysWithIt() throws NotAllowedException {
		UploadedDeck deck = new UploadedDeckBuilder().build();

		this.party.changeDeck(deck, NOW);

		assertSame(deck, this.party.getDeck());
	}

	// UPLOAD-2
	@Test
	void testGivenLockedParty_whenChangeDeck_thenCodeIsPartyLocked() {
		this.party.setCurrentGame(new GameCode());
		UploadedDeck deck = new UploadedDeckBuilder().build();

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.changeDeck(deck, NOW));

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// UPLOAD-2
	@Test
	void testGivenLockedParty_whenUseServerDeck_thenCodeIsPartyLocked() {
		this.party.setCurrentGame(new GameCode());

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.useServerDeck(NOW));

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// UPLOAD-2
	@Test
	void testGivenPartyWithUploadedDeck_whenUseServerDeck_thenItHasNoUploadedDeck() throws NotAllowedException {
		this.party.changeDeck(new UploadedDeckBuilder().build(), NOW);

		this.party.useServerDeck(NOW);

		assertTrue(this.party.getUploadedDeck().isEmpty());
	}

	// UPLOAD-2
	@Test
	void testGivenPartyWithUploadedDeck_whenItsOwnerLeaves_thenItKeepsItsDeck() throws NotAllowedException {
		UploadedDeck deck = new UploadedDeckBuilder().build();
		this.party.changeDeck(deck, NOW);
		this.party.add(this.newcomer);

		this.party.remove(this.owner);

		assertSame(deck, this.party.getDeck());
	}

	// UPLOAD-6
	@Test
	void testGivenPartyWithUploadedDeck_whenChangeDeck_thenThePreviousOneIsUnusedSinceThen() throws NotAllowedException {
		UploadedDeck previousDeck = new UploadedDeckBuilder().build();
		this.party.changeDeck(previousDeck, NOW.minusSeconds(60));

		this.party.changeDeck(new UploadedDeckBuilder().build(), NOW);

		assertEquals(NOW, previousDeck.getUnusedSince());
	}

	@Test
	void testGivenLockedParty_whenAdd_thenCodeIsPartyLocked() {
		this.party.setCurrentGame(new GameCode());

		NotAllowedException exception = catchThrowableOfType(() -> this.party.add(this.newcomer), NotAllowedException.class);

		assertThat(exception.getCode()).isEqualTo(PartyExceptionCode.LOCKED);
	}

	@Test
	void testGivenFullParty_whenAdd_thenCodeIsPartyIsFull() throws NotAllowedException {
		this.party.setMaxUsers(2);
		this.party.add(new User("user-3", "Third", UserPlatform.WEB));

		NotAllowedException exception = catchThrowableOfType(() -> this.party.add(this.newcomer), NotAllowedException.class);

		assertThat(exception.getCode()).isEqualTo(PartyExceptionCode.IS_FULL);
	}

	@Test
	void testGivenLockedParty_whenRemove_thenCodeIsPartyLocked() {
		this.party.setCurrentGame(new GameCode());

		NotAllowedException exception = catchThrowableOfType(() -> this.party.remove(this.owner), NotAllowedException.class);

		assertThat(exception.getCode()).isEqualTo(PartyExceptionCode.LOCKED);
	}

	// PARTY-2
	@Test
	void testGivenNewParty_whenGetMaxUsers_thenIsFour() {
		assertEquals(4, this.party.getMaxUsers());
	}

	// PARTY-2
	@ParameterizedTest
	@ValueSource(ints = { 2, 3, 10 })
	void testGivenCapacityInRange_whenSetMaxUsers_thenCapacityIsChanged(int maxUsers) throws NotAllowedException {
		this.party.setMaxUsers(maxUsers);

		assertEquals(maxUsers, this.party.getMaxUsers());
	}

	// PARTY-2
	@ParameterizedTest
	@ValueSource(ints = { -1, 0, 1, 11 })
	void testGivenCapacityOutOfRange_whenSetMaxUsers_thenCodeIsMaxUsersOutOfRange(int maxUsers) {
		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.setMaxUsers(maxUsers));

		assertEquals(PartyExceptionCode.MAX_USERS_OUT_OF_RANGE, exception.getCode());
	}

	// PARTY-2
	@Test
	void testGivenCapacityOutOfRange_whenSetMaxUsers_thenCapacityIsKept() {
		assertThrows(NotAllowedException.class, () -> this.party.setMaxUsers(11));

		assertEquals(4, this.party.getMaxUsers());
	}

	// PARTY-2
	@Test
	void testGivenFiveMembers_whenSetMaxUsersToFour_thenCodeIsMaxUsersOutOfRange() throws NotAllowedException {
		this.addMembers(4);

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.setMaxUsers(4));

		assertEquals(PartyExceptionCode.MAX_USERS_OUT_OF_RANGE, exception.getCode());
	}

	// PARTY-2
	@Test
	void testGivenThreeMembers_whenSetMaxUsersToThree_thenCapacityIsChanged() throws NotAllowedException {
		this.addMembers(2);

		this.party.setMaxUsers(3);

		assertEquals(3, this.party.getMaxUsers());
	}

	// PARTY-3
	@Test
	void testGivenLockedParty_whenSetMaxUsers_thenCodeIsPartyLocked() {
		this.party.setCurrentGame(new GameCode());

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.setMaxUsers(6));

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// PARTY-3
	@Test
	void testGivenLockedParty_whenChangeMode_thenCodeIsPartyLocked() {
		this.party.setCurrentGame(new GameCode());

		NotAllowedException exception = assertThrows(NotAllowedException.class,
				() -> this.party.changeMode(GameModes.CLASSIC));

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// PARTY-9
	@Test
	void testGivenPartyWithOnlyItsOwner_whenEnsureCanStart_thenCodeIsNotEnoughPlayers() {
		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.ensureCanStart());

		assertEquals(PartyExceptionCode.NOT_ENOUGH_PLAYERS, exception.getCode());
	}

	// PARTY-9
	@Test
	void testGivenPartyOfTwo_whenEnsureCanStart_thenIsAllowed() throws NotAllowedException {
		this.party.add(this.newcomer);

		assertDoesNotThrow(() -> this.party.ensureCanStart());
	}

	// PARTY-9
	@Test
	void testGivenLockedParty_whenEnsureCanStart_thenCodeIsPartyLocked() throws NotAllowedException {
		this.party.add(this.newcomer);
		this.party.setCurrentGame(new GameCode());

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.ensureCanStart());

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// PARTY-6
	@Test
	void testGivenUserWhoIsNotMember_whenRemove_thenCodeIsUserNotInParty() {
		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.remove(this.newcomer));

		assertEquals(PartyExceptionCode.USER_NOT_IN_PARTY, exception.getCode());
	}

	// PARTY-6
	@Test
	void testGivenLockedPartyAndUserWhoIsNotMember_whenRemove_thenCodeIsUserNotInParty() {
		this.party.setCurrentGame(new GameCode());

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.remove(this.newcomer));

		assertEquals(PartyExceptionCode.USER_NOT_IN_PARTY, exception.getCode());
	}

	// CON-38
	@Test
	void testGivenMembersWhoJoinedInOrder_whenGetUsers_thenOwnerIsFirstAndTheOthersKeepTheirOrder()
			throws NotAllowedException {
		List<User> joined = this.addMembers(6);

		List<User> expected = new ArrayList<>();
		expected.add(this.owner);
		expected.addAll(joined);
		assertEquals(expected, this.party.getUsers());
	}

	// PARTY-7
	@Test
	void testGivenOwnerAndTwoMembers_whenOwnerLeaves_thenTheOneWhoJoinedFirstIsOwner() throws NotAllowedException {
		List<User> joined = this.addMembers(2);

		this.party.remove(this.owner);

		assertTrue(this.party.isOwner(joined.get(0)));
	}

	// PARTY-7
	@Test
	void testGivenOwnerAndTwoMembers_whenOwnerLeaves_thenThePartyStillExists() throws NotAllowedException {
		this.addMembers(2);

		this.party.remove(this.owner);

		assertFalse(this.party.hasNoPerson());
	}

	// AI-1
	@Test
	void testGivenParty_whenAddAi_thenTheNewMemberIsAnAi() throws NotAllowedException {
		User ai = this.addAi();

		assertTrue(this.party.getUser(ai.getCode()).isAi());
	}

	// AI-3
	@Test
	void testGivenPartyWithoutAis_whenAddAi_thenItsNameIsIa1() throws NotAllowedException {
		User ai = this.addAi();

		assertEquals("IA 1", ai.getName());
	}

	// AI-3
	@Test
	void testGivenPartyWithIa1_whenAddAi_thenItsNameIsIa2() throws NotAllowedException {
		this.party.addAi();

		User ai = this.addAi();

		assertEquals("IA 2", ai.getName());
	}

	// AI-3
	@Test
	void testGivenIa1RemovedAndIa2Left_whenAddAi_thenItsNameIsIa1() throws NotAllowedException {
		User firstAi = this.addAi();
		this.party.addAi();
		this.party.remove(firstAi);

		User ai = this.addAi();

		assertEquals("IA 1", ai.getName());
	}

	// AI-3
	@Test
	void testGivenUserNamedIa1_whenAddAi_thenItsNameIsIa1() throws NotAllowedException {
		this.party.add(new User("user-3", "IA 1", UserPlatform.WEB));

		User ai = this.addAi();

		assertEquals("IA 1", ai.getName());
	}

	// AI-2, AI-6
	@Test
	void testGivenPartyThatDoesNotAllowAis_whenAddAi_thenCodeIsAiUnavailable() {
		Party partyWithoutAis = new PartyBuilder() //
				.withOwner(this.owner) //
				.build();

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> partyWithoutAis.addAi());

		assertEquals(PartyExceptionCode.AI_UNAVAILABLE, exception.getCode());
	}

	// AI-2, AI-6
	@Test
	void testGivenNewParty_whenIsAiAvailable_thenIsFalse() {
		Party partyWithoutAis = new PartyBuilder() //
				.withOwner(this.owner) //
				.build();

		assertFalse(partyWithoutAis.isAiAvailable());
	}

	// AI-2
	@Test
	void testGivenLockedParty_whenAddAi_thenCodeIsPartyLocked() {
		this.party.setCurrentGame(new GameCode());

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.addAi());

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// AI-2
	@Test
	void testGivenFullParty_whenAddAi_thenCodeIsPartyIsFull() throws NotAllowedException {
		this.party.setMaxUsers(2);
		this.party.add(this.newcomer);

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.party.addAi());

		assertEquals(PartyExceptionCode.IS_FULL, exception.getCode());
	}

	// AI-2, PARTY-9
	@Test
	void testGivenOwnerAndAnAi_whenEnsureCanStart_thenIsAllowed() throws NotAllowedException {
		this.party.addAi();

		assertDoesNotThrow(() -> this.party.ensureCanStart());
	}

	// AI-5, PARTY-7
	@Test
	void testGivenAiThatJoinedBeforeAUser_whenOwnerLeaves_thenTheUserIsOwner() throws NotAllowedException {
		this.party.addAi();
		this.party.add(this.newcomer);

		this.party.remove(this.owner);

		assertTrue(this.party.isOwner(this.newcomer));
	}

	// AI-5, PARTY-8
	@Test
	void testGivenOwnerAndTwoAis_whenOwnerLeaves_thenThePartyHasNoPerson() throws NotAllowedException {
		this.party.addAi();
		this.party.addAi();

		this.party.remove(this.owner);

		assertTrue(this.party.hasNoPerson());
	}

	// AI-17
	@Test
	void testGivenLockedPartyWithAnAi_whenItsOnlyPersonIsDeleted_thenThePartyHasNoPerson() throws NotAllowedException {
		this.party.addAi();
		this.party.setCurrentGame(new GameCode());

		this.party.removeWhenUnlocked(this.owner.getCode());

		assertTrue(this.party.hasNoPerson());
	}

	// AI-17, PARTY-7
	@Test
	void testGivenLockedPartyWithTwoPersons_whenOneIsDeleted_thenThePartyStillHasAPerson() throws NotAllowedException {
		this.party.add(this.newcomer);
		this.party.setCurrentGame(new GameCode());

		this.party.removeWhenUnlocked(this.newcomer.getCode());

		assertFalse(this.party.hasNoPerson());
	}

	// PARTY-7
	@Test
	void testGivenNewOwner_whenLeaves_thenTheNextOneWhoJoinedIsOwner() throws NotAllowedException {
		List<User> joined = this.addMembers(2);
		this.party.remove(this.owner);

		this.party.remove(joined.get(0));

		assertTrue(this.party.isOwner(joined.get(1)));
	}

	@Test
	void testGivenMember_whenGetUser_thenReturnsThatUser() throws NotAllowedException {
		this.party.add(this.newcomer);

		assertThat(this.party.getUser(this.newcomer.getCode())).isSameAs(this.newcomer);
	}

	// SPEC-3
	@Test
	void testGivenLockedParty_whenRemoveSpectator_thenMemberIsRemoved() throws NotAllowedException {
		this.party.add(this.newcomer);
		this.party.setCurrentGame(new GameCode());

		this.party.removeSpectator(this.newcomer.getCode());

		assertThat(this.party.has(this.newcomer)).isFalse();
	}

	// SPEC-3, PARTY-7
	@Test
	void testGivenLockedParty_whenOwnerRemovedAsSpectator_thenTheOtherMemberIsOwner() throws NotAllowedException {
		this.party.add(this.newcomer);
		this.party.setCurrentGame(new GameCode());

		this.party.removeSpectator(this.owner.getCode());

		assertThat(this.party.isOwner(this.newcomer)).isTrue();
	}

	// ABSENT-3
	@Test
	void testGivenLockedParty_whenRemoveWhenUnlocked_thenMemberStaysUntilUnlocked() throws NotAllowedException {
		this.party.add(this.newcomer);
		this.party.setCurrentGame(new GameCode());

		this.party.removeWhenUnlocked(this.newcomer.getCode());

		assertThat(this.party.has(this.newcomer)).isTrue();
	}

	// ABSENT-3
	@Test
	void testGivenMemberPendingRemoval_whenPartyUnlocks_thenMemberIsRemoved() throws NotAllowedException {
		this.party.add(this.newcomer);
		this.party.setCurrentGame(new GameCode());
		this.party.removeWhenUnlocked(this.newcomer.getCode());

		this.party.setCurrentGame(GameCode.NONE);

		assertThat(this.party.has(this.newcomer)).isFalse();
	}

	// PARTY-7
	@Test
	void testGivenOwnerPendingRemoval_whenPartyUnlocks_thenOwnershipPasses() throws NotAllowedException {
		this.party.add(this.newcomer);
		this.party.setCurrentGame(new GameCode());
		this.party.removeWhenUnlocked(this.owner.getCode());

		this.party.setCurrentGame(GameCode.NONE);

		assertThat(this.party.getOwner()).isSameAs(this.newcomer);
	}

	@Test
	void testGivenUnlockedParty_whenRemoveWhenUnlocked_thenMemberIsRemovedAtOnce() throws NotAllowedException {
		this.party.add(this.newcomer);

		this.party.removeWhenUnlocked(this.newcomer.getCode());

		assertThat(this.party.has(this.newcomer)).isFalse();
	}

	private List<User> addMembers(int count) throws NotAllowedException {
		this.party.setMaxUsers(10);
		List<User> members = new ArrayList<>();
		for (int index = 0; index < count; index++) {
			User member = new User("member-" + index, "Member", UserPlatform.WEB);
			this.party.add(member);
			members.add(member);
		}

		return members;
	}

	private User addAi() throws NotAllowedException {
		this.party.addAi();
		List<User> members = this.party.getUsers();
		return members.get(members.size() - 1);
	}
}
