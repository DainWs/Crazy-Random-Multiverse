package com.dainws.games.crm.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.controller.dto.response.GameModeDto;
import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.PartyCode;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.RecordingUserClient;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.GameLifeCycle;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.PartyExceptionCode;
import com.dainws.games.crm.domain.mode.GameModes;
import com.dainws.games.crm.domain.mode.classic.ClassicGameModeFactory;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.persistence.memory.MemoryPartyRepository;
import com.dainws.games.crm.services.exception.PartyException;
import com.dainws.games.crm.usecase.dto.UpdatePartyRequest;

class PartyOwnerServiceTest {

	private static final int NEW_MAX_PLAYERS = 2;

	private MemoryPartyRepository repository;
	private PartyOwnerService service;
	private User owner;
	private Party party;

	@BeforeEach
	void setUp() {
		this.repository = new MemoryPartyRepository();
		this.service = new PartyOwnerService(this.repository, null);
		this.owner = new User("user-1", "Name", UserPlatform.WEB);
		this.party = new Party(this.owner, GameModes.CLASSIC, new MemoryCardRepository());
		this.repository.save(this.party);
	}

	@Test
	void testGivenOwner_whenUpdateParty_thenMaxPlayersIsChanged() throws NotAllowedException {
		this.service.updateParty(this.owner, this.party.getCode(), this.updateRequest());

		assertThat(this.repository.find(this.party.getCode()).getMaxUsers()).isEqualTo(NEW_MAX_PLAYERS);
	}

	// PARTY-2
	@Test
	void testGivenCapacityBelowTheMembers_whenUpdateParty_thenCodeIsMaxUsersOutOfRange() throws NotAllowedException {
		this.addMember();
		this.addMember("user-4");
		UpdatePartyRequest request = this.updateRequest();
		request.setMaxUsers(2);

		NotAllowedException exception = assertThrows(NotAllowedException.class,
				() -> this.service.updateParty(this.owner, this.party.getCode(), request));

		assertEquals(PartyExceptionCode.MAX_USERS_OUT_OF_RANGE, exception.getCode());
	}

	// PARTY-2
	@Test
	void testGivenCapacityBelowTheMembers_whenUpdateParty_thenCapacityIsKept() throws NotAllowedException {
		this.addMember();
		this.addMember("user-4");
		UpdatePartyRequest request = this.updateRequest();
		request.setMaxUsers(2);

		assertThrows(NotAllowedException.class, () -> this.service.updateParty(this.owner, this.party.getCode(), request));

		assertEquals(Party.DEFAULT_MAX_USERS, this.party.getMaxUsers());
	}

	// PARTY-3
	@Test
	void testGivenLockedParty_whenUpdateParty_thenCodeIsPartyLocked() {
		this.party.setCurrentGame(new GameCode());

		NotAllowedException exception = assertThrows(NotAllowedException.class,
				() -> this.service.updateParty(this.owner, this.party.getCode(), this.updateRequest()));

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// PARTY-3
	@Test
	void testGivenLockedParty_whenUpdateParty_thenMembersReceiveNothing() {
		RecordingUserClient userClient = this.useRecordingUserClient();
		this.party.setCurrentGame(new GameCode());

		assertThrows(NotAllowedException.class, () -> this.service.updateParty(this.owner, this.party.getCode(), this.updateRequest()));

		assertTrue(userClient.getRecipients().isEmpty());
	}

	// PARTY-9
	@Test
	void testGivenPartyWithOnlyItsOwner_whenStartPartyGame_thenCodeIsNotEnoughPlayers() {
		PartyException exception = assertThrows(PartyException.class,
				() -> this.service.startPartyGame(this.owner, this.party.getCode()));

		assertEquals(PartyExceptionCode.NOT_ENOUGH_PLAYERS, exception.getCode());
	}

	// PARTY-9
	@Test
	void testGivenLockedParty_whenStartPartyGame_thenCodeIsPartyLocked() throws NotAllowedException {
		this.addMember();
		this.party.setCurrentGame(new GameCode());

		PartyException exception = assertThrows(PartyException.class,
				() -> this.service.startPartyGame(this.owner, this.party.getCode()));

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// PARTY-6
	@Test
	void testGivenOwner_whenKickThemselves_thenCodeIsCannotKickOwner() {
		PartyException exception = assertThrows(PartyException.class,
				() -> this.service.kickUserFromParty(this.owner, this.party.getCode(), this.owner.getCode()));

		assertEquals(PartyExceptionCode.CANNOT_KICK_OWNER, exception.getCode());
	}

	// PARTY-6
	@Test
	void testGivenUserWhoIsNotMember_whenKickUser_thenCodeIsUserNotInParty() {
		User stranger = new User("user-5", "Stranger", UserPlatform.WEB);

		PartyException exception = assertThrows(PartyException.class,
				() -> this.service.kickUserFromParty(this.owner, this.party.getCode(), stranger.getCode()));

		assertEquals(PartyExceptionCode.USER_NOT_IN_PARTY, exception.getCode());
	}

	// PARTY-6
	@Test
	void testGivenLockedParty_whenKickMember_thenCodeIsPartyLocked() throws NotAllowedException {
		User member = this.addMember();
		this.party.setCurrentGame(new GameCode());

		PartyException exception = assertThrows(PartyException.class,
				() -> this.service.kickUserFromParty(this.owner, this.party.getCode(), member.getCode()));

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	@Test
	void testGivenUserWhoIsNotOwner_whenUpdateParty_thenFails() {
		User other = new User("user-2", "Other", UserPlatform.WEB);

		assertThrows(PartyException.class, () -> this.service.updateParty(other, this.party.getCode(), this.updateRequest()));
	}

	@Test
	void testGivenMember_whenKickUser_thenKickedUserReceivesPartyInfo() throws NotAllowedException {
		User member = this.addMember();
		RecordingUserClient userClient = this.useRecordingUserClient();

		this.service.kickUserFromParty(this.owner, this.party.getCode(), member.getCode());

		assertThat(userClient.getRecipients()).contains(member);
	}

	@Test
	void testGivenMember_whenKickUser_thenKickedUserNoLongerAppearsInTheSentParty() throws NotAllowedException {
		User member = this.addMember();
		RecordingUserClient userClient = this.useRecordingUserClient();

		this.service.kickUserFromParty(this.owner, this.party.getCode(), member.getCode());

		assertThat(userClient.getSentParties()).noneMatch(sent -> sent.has(member));
	}

	@Test
	void testGivenMember_whenKickUser_thenRemainingMembersReceivePartyInfo() throws NotAllowedException {
		User member = this.addMember();
		RecordingUserClient userClient = this.useRecordingUserClient();

		this.service.kickUserFromParty(this.owner, this.party.getCode(), member.getCode());

		assertThat(userClient.getRecipients()).contains(this.owner);
	}

	@Test
	void testGivenDeckWithoutLeader_whenStartPartyGame_thenItIsRejectedBecauseOfTheDeck() throws NotAllowedException {
		this.addMember();
		PartyOwnerService serviceWithEmptyDeck = this.createServiceWithEmptyDeck();

		assertThatThrownBy(() -> serviceWithEmptyDeck.startPartyGame(this.owner, this.party.getCode())) //
				.isInstanceOfSatisfying(PartyException.class, //
						exception -> assertThat(exception.getCode()).isEqualTo(PartyExceptionCode.DECK_WITHOUT_LEADER));
	}

	@Test
	void testGivenDeckWithoutLeader_whenStartPartyGame_thenThePartyStaysUnlocked() throws NotAllowedException {
		this.addMember();
		PartyOwnerService serviceWithEmptyDeck = this.createServiceWithEmptyDeck();

		assertThrows(PartyException.class, () -> serviceWithEmptyDeck.startPartyGame(this.owner, this.party.getCode()));

		assertThat(this.party.isLocked()).isFalse();
	}

	// AI-2
	@Test
	void testGivenPartyThatAllowsAis_whenAddAi_thenThePartyHasAnAiMember() throws NotAllowedException {
		this.party.allowAis();

		this.service.addAi(this.owner, this.party.getCode());

		assertTrue(this.repository.find(this.party.getCode()).getUsers().get(1).isAi());
	}

	// AI-2, AI-6
	@Test
	void testGivenPartyWithoutAis_whenAddAi_thenCodeIsAiUnavailable() {
		PartyCode partyCode = this.party.getCode();

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.service.addAi(this.owner, partyCode));

		assertEquals(PartyExceptionCode.AI_UNAVAILABLE, exception.getCode());
	}

	// AI-2
	@Test
	void testGivenLockedParty_whenAddAi_thenCodeIsPartyLocked() {
		this.party.allowAis();
		this.party.setCurrentGame(new GameCode());
		PartyCode partyCode = this.party.getCode();

		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.service.addAi(this.owner, partyCode));

		assertEquals(PartyExceptionCode.LOCKED, exception.getCode());
	}

	// AI-2
	@Test
	void testGivenUserWhoIsNotOwner_whenAddAi_thenFails() {
		User other = new User("user-2", "Other", UserPlatform.WEB);

		assertThrows(PartyException.class, () -> this.service.addAi(other, this.party.getCode()));
	}

	// AI-2, PARTY-10
	@Test
	void testGivenOwner_whenAddAi_thenTheOwnerReceivesThePartyWithTheAi() throws NotAllowedException {
		this.party.allowAis();
		RecordingUserClient userClient = this.useRecordingUserClient();

		this.service.addAi(this.owner, this.party.getCode());

		assertEquals(2, userClient.getSentParties().get(0).getUsers().size());
	}

	// AI-4
	@Test
	void testGivenAi_whenKickUser_thenTheAiIsNoLongerAMember() throws NotAllowedException {
		User ai = this.addAi();

		this.service.kickUserFromParty(this.owner, this.party.getCode(), ai.getCode());

		assertFalse(this.party.has(ai));
	}

	private User addAi() throws NotAllowedException {
		this.party.allowAis();
		this.service.addAi(this.owner, this.party.getCode());
		return this.party.getUsers().get(1);
	}

	private PartyOwnerService createServiceWithEmptyDeck() {
		ClassicGameModeFactory modeFactory = new ClassicGameModeFactory(new MemoryCardRepository());
		GameService gameService = new GameService(new GameLifeCycle(), new MemoryGameRepository(), List.of(modeFactory));
		return new PartyOwnerService(this.repository, gameService);
	}

	private User addMember() throws NotAllowedException {
		return this.addMember("user-3");
	}

	private User addMember(String code) throws NotAllowedException {
		User member = new User(code, "Member", UserPlatform.WEB);
		this.party.add(member);
		this.repository.save(this.party);
		return member;
	}

	private RecordingUserClient useRecordingUserClient() {
		RecordingUserClient userClient = new RecordingUserClient();
		this.service.setUserClient(userClient);
		return userClient;
	}

	private UpdatePartyRequest updateRequest() {
		UpdatePartyRequest request = new UpdatePartyRequest();
		request.setGameMode(GameModeDto.CLASSIC);
		request.setMaxUsers(NEW_MAX_PLAYERS);
		return request;
	}
}
