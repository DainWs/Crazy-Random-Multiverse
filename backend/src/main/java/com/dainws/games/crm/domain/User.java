package com.dainws.games.crm.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.UserExceptionCode;

public class User {
	public static final int MIN_NAME_LENGTH = 3;
	public static final int MAX_NAME_LENGTH = 20;

	private String name;
	private Locale locale;
	private final Set<String> socketIds;
	private Instant withoutSocketSince;
	private Instant lastRequestAt;
	private UserCode userCode;
	private UserPlatform platform;

	public User(String code, String name, UserPlatform platform) {
		this.name = name;
		this.locale = Locale.getDefault();
		this.socketIds = new HashSet<>();
		this.userCode = UserCode.from(code);
		this.platform = platform;
	}

	public boolean isCode(UserCode code) {
		return this.userCode.equals(code);
	}

	public boolean isPlayingFrom(UserPlatform platform) {
		return this.platform.equals(platform);
	}

	public boolean isAi() {
		return this.isPlayingFrom(UserPlatform.AI);
	}

	public boolean isLocale(Locale locale) {
		return this.locale.equals(locale);
	}

	public UserPlatform getPlatform() {
		return platform;
	}

	public synchronized void bindSocket(String socketId) {
		this.socketIds.add(socketId);
		this.withoutSocketSince = null;
	}

	public synchronized void unbindSocket(String socketId, Instant now) {
		this.socketIds.remove(socketId);
		this.startWaitingForSocket(now);
	}

	public synchronized void startWaitingForSocket(Instant now) {
		if (this.socketIds.isEmpty() && this.withoutSocketSince == null) {
			this.withoutSocketSince = now;
		}
	}

	public synchronized void registerRequest(Instant now) {
		this.lastRequestAt = now;
	}

	public synchronized boolean hasBeenWithoutRequestsLongerThan(Duration timeout, Instant now) {
		if (this.lastRequestAt == null) {
			return false;
		}

		return Duration.between(this.lastRequestAt, now).compareTo(timeout) > 0;
	}

	public synchronized boolean isConnected() {
		return !this.socketIds.isEmpty();
	}

	public synchronized boolean hasBeenWithoutSocketLongerThan(Duration gracePeriod, Instant now) {
		if (this.withoutSocketSince == null) {
			return false;
		}

		return Duration.between(this.withoutSocketSince, now).compareTo(gracePeriod) > 0;
	}

	public synchronized Set<String> getSocketIds() {
		return Set.copyOf(this.socketIds);
	}

	public UserCode getCode() {
		return userCode;
	}

	/** USER-4: the name is stored without its surrounding spaces. */
	public synchronized void rename(String newName) throws NotAllowedException {
		String trimmedName = newName.strip();

		if (trimmedName.length() < MIN_NAME_LENGTH || trimmedName.length() > MAX_NAME_LENGTH) {
			throw new NotAllowedException(UserExceptionCode.INVALID_USERNAME);
		}

		this.name = trimmedName;
	}

	public void setLocale(Locale locale) {
		this.locale = locale;
	}

	public Locale getLocale() {
		return locale;
	}

	public synchronized String getName() {
		return name;
	}

	public User clone() {
		User cloned = new User(this.userCode.text(), this.getName(), this.platform);
		cloned.setLocale(this.locale);
		synchronized (this) {
			cloned.socketIds.addAll(this.socketIds);
			cloned.withoutSocketSince = this.withoutSocketSince;
			cloned.lastRequestAt = this.lastRequestAt;
		}
		return cloned;
	}

	@Override
	public boolean equals(Object obj) {
		if (obj == null || this.getClass() != obj.getClass()) {
			return false;
		}

		User that = (User) obj;
		return this.userCode.equals(that.userCode);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.userCode);
	}
}
