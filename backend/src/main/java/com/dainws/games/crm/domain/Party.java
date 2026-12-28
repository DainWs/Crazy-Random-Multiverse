package com.dainws.games.crm.domain;

import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.GameMode;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.PartyExceptionCode;

public class Party {
	public static final int DEFAULT_MAX_USERS = 4;
	public static final int MIN_USERS = 2;
	public static final int MAX_USERS = 10;

	private PartyCode partyCode;
	private UserCode ownerCode;
	private GameCode currentGame;
	private GameMode gameMode;
	private Deck serverDeck;
	private UploadedDeck uploadedDeck;
	private int maxUsers;
	private Map<UserCode, User> users;
	private Set<UserCode> pendingRemoval;
	private boolean isAiAvailable;

	private Party(User partyOwner, GameMode gameMode, Deck serverDeck) {
		this.partyCode = new PartyCode();
		this.ownerCode = partyOwner.getCode();
		this.currentGame = GameCode.NONE;
		this.gameMode = gameMode;
		this.serverDeck = serverDeck;
		this.users = new LinkedHashMap<>();
		this.pendingRemoval = new HashSet<>();
		this.users.put(partyOwner.getCode(), partyOwner);
		this.maxUsers = DEFAULT_MAX_USERS;
	}
	
	// DECK-4
	private void ensureDeckHasLeader() throws NotAllowedException {
		if (this.serverDeck.drawLeader().isEmpty()) {
			throw new NotAllowedException(PartyExceptionCode.DECK_WITHOUT_LEADER);
		}
	}

	public synchronized boolean isCurrentGame(GameCode code) {
		if (this.currentGame == null) {
			return false;
		}

		return this.currentGame.equals(code);
	}

	public synchronized boolean isOwner(User user) {
		return this.isOwner(user.getCode());
	}
	
	public synchronized boolean isOwner(UserCode userCode) {
		return this.ownerCode.equals(userCode);
	}

	public synchronized void changeMode(GameMode gameMode) throws NotAllowedException {
		this.ensureUnlocked();

		this.gameMode = gameMode;
	}

	/** PARTY-9 */
	public synchronized void ensureCanStart() throws NotAllowedException {
		this.ensureUnlocked();

		if (this.users.size() < MIN_USERS) {
			throw new NotAllowedException(PartyExceptionCode.NOT_ENOUGH_PLAYERS);
		}
	}

	public synchronized void ensureUnlocked() throws NotAllowedException {
		if (this.isLocked()) {
			throw new NotAllowedException(PartyExceptionCode.LOCKED);
		}
	}

	public synchronized void add(User user) throws NotAllowedException {
		this.ensureUnlocked();

		if (this.users.size() >= this.maxUsers) {
			throw new NotAllowedException(PartyExceptionCode.IS_FULL);
		}

		this.users.put(user.getCode(), user);
	}

	/** AI-6: the server has a model, so AIs can be added. */
	public synchronized void allowAis() {
		this.isAiAvailable = true;
	}

	public synchronized boolean isAiAvailable() {
		return this.isAiAvailable;
	}

	/** AI-2, AI-3 */
	public synchronized void addAi() throws NotAllowedException {
		if (!this.isAiAvailable) {
			throw new NotAllowedException(PartyExceptionCode.AI_UNAVAILABLE);
		}

		String uuid = UUID.randomUUID().toString();

		User ai = new User(uuid, this.nextAiName(), UserPlatform.AI);

		this.add(ai);
	}

	private String nextAiName() {
		String aiNameFormat = "IA %d";

		int number = 1;
		while (this.hasAiNamed(String.format(aiNameFormat, number))) {
			number++;
		}

		return String.format(aiNameFormat, number);
	}

	private boolean hasAiNamed(String name) {
		return this.users.values().stream() //
				.anyMatch(user -> user.isAi() && user.getName().equals(name));
	}

	public synchronized void remove(User user) throws NotAllowedException {
		this.remove(user.getCode());
	}

	public synchronized void remove(UserCode userCode) throws NotAllowedException {
		this.ensureMember(userCode);
		this.ensureUnlocked();

		this.removeMember(userCode);
	}

	/** A spectator can leave while the party is locked. */
	public synchronized void removeSpectator(UserCode userCode) {
		this.removeMember(userCode);
	}

	public synchronized void removeWhenUnlocked(UserCode userCode) {
		if (this.isLocked()) {
			this.pendingRemoval.add(userCode);
		} else {
			this.removeMember(userCode);
		}
	}

	private void ensureMember(UserCode userCode) throws NotAllowedException {
		if (!this.has(userCode)) {
			throw new NotAllowedException(PartyExceptionCode.USER_NOT_IN_PARTY);
		}
	}

	// PARTY-7, AI-5: the ownership skips the AIs
	private void removeMember(UserCode userCode) {
		this.users.remove(userCode);

		if (this.ownerCode.equals(userCode) && !this.hasNoPerson()) {
			this.ownerCode = this.findLongestPerson().getCode();
		}
	}

	private User findLongestPerson() {
		return this.users.values().stream() //
				.filter(Predicate.not(User::isAi)) //
				.findFirst() //
				.orElseThrow();
	}

	public synchronized boolean has(User user) {
		return this.has(user.getCode());
	}
	
	public synchronized boolean has(UserCode userCode) {
		return this.users.containsKey(userCode);
	}

	public synchronized User getOwner() {
		return this.users.get(this.ownerCode);
	}

	public synchronized GameMode getGameMode() {
		return gameMode;
	}

	/** DECK-1, UPLOAD-1: the deck that its games are played with. */
	public synchronized Deck getDeck() {
		if (this.uploadedDeck == null) {
			return this.serverDeck;
		}

		return this.uploadedDeck;
	}

	public synchronized Optional<UploadedDeck> getUploadedDeck() {
		return Optional.ofNullable(this.uploadedDeck);
	}

	public synchronized boolean usesDeck(UploadedDeck deck) {
		return deck.equals(this.uploadedDeck);
	}

	/** UPLOAD-1, UPLOAD-2 */
	public synchronized void changeDeck(UploadedDeck deck, Instant now) throws NotAllowedException {
		this.ensureUnlocked();

		this.releaseDeck(now);
		this.uploadedDeck = deck;
	}

	/** UPLOAD-2 */
	public synchronized void useServerDeck(Instant now) throws NotAllowedException {
		this.ensureUnlocked();

		this.releaseDeck(now);
	}

	/** The uploaded deck is no longer of this party, which is what happens when the party is deleted (UPLOAD-6). */
	public synchronized void releaseDeck(Instant now) {
		if (this.uploadedDeck != null) {
			this.uploadedDeck.setUnusedSince(now);
		}

		this.uploadedDeck = null;
	}

	/** PARTY-8, AI-17: only AIs, or users deleted while the party is locked, are left. */
	public synchronized boolean hasNoPerson() {
		if (this.users.isEmpty()) {
			return true;
		}

		return this.users.values().stream() //
				.allMatch(user -> user.isAi() || this.pendingRemoval.contains(user.getCode()));
	}

	public synchronized boolean isLocked() {		
		return !this.currentGame.isNone();
	}

	public synchronized boolean isCode(PartyCode partyCode) {
		return this.partyCode.equals(partyCode);
	}

	public synchronized PartyCode getCode() {
		return partyCode;
	}

	public synchronized String getCodeValue() {
		return partyCode.text();
	}

	public synchronized User getUser(UserCode userCode) {
		return this.users.get(userCode);
	}

	public synchronized List<User> getUsers() {
		return List.copyOf(this.users.values());
	}

	public synchronized void setCurrentGame(GameCode gameCode) {
		this.currentGame = gameCode;

		if (!this.isLocked()) {
			this.pendingRemoval.forEach(this::removeMember);
			this.pendingRemoval.clear();
		}
	}

	public synchronized GameCode getCurrentGame() {
		return currentGame;
	}

	public synchronized int getMaxUsers() {
		return maxUsers;
	}

	/** PARTY-2, PARTY-3 */
	public synchronized void setMaxUsers(int maxUsers) throws NotAllowedException {
		this.ensureUnlocked();

		if (maxUsers < MIN_USERS || maxUsers > MAX_USERS || maxUsers < this.users.size()) {
			throw new NotAllowedException(PartyExceptionCode.MAX_USERS_OUT_OF_RANGE);
		}

		this.maxUsers = maxUsers;
	}

	public static Party createWithDeck(User partyOwner, GameMode gameMode, Deck deck) throws NotAllowedException {
		Party party = new Party(partyOwner, gameMode, deck);
		party.ensureDeckHasLeader();
		return party;
	}
}
