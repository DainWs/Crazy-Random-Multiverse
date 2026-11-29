package com.dainws.games.crm.domain;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.GameMode;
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
	private int maxUsers;
	private Map<UserCode, User> users;
	private Set<UserCode> pendingRemoval;

	public Party(User partyOwner, GameMode gameMode) {
		this(new PartyCode(), partyOwner, gameMode);
	}

	public Party(PartyCode code, User partyOwner, GameMode gameMode) {
		this.partyCode = code;
		this.ownerCode = partyOwner.getCode();
		this.currentGame = GameCode.NONE;
		this.gameMode = gameMode;
		this.users = new LinkedHashMap<>();
		this.pendingRemoval = new HashSet<>();
		this.users.put(partyOwner.getCode(), partyOwner);
		this.maxUsers = DEFAULT_MAX_USERS;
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

	private void ensureUnlocked() throws NotAllowedException {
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

	private void removeMember(UserCode userCode) {
		this.users.remove(userCode);

		if (this.ownerCode.equals(userCode) && this.users.size() > 0) {
			this.ownerCode = this.users.entrySet().iterator().next().getKey();
		}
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

	public synchronized boolean isEmpty() {
		return this.users.isEmpty();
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

}
