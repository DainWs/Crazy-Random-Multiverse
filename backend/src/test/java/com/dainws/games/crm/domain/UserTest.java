package com.dainws.games.crm.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.UserExceptionCode;

class UserTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private static final Duration GRACE_PERIOD = Duration.ofMinutes(5);
	private static final Duration SESSION_TIMEOUT = Duration.ofHours(24);
	private static final Instant AFTER_SESSION_TIMEOUT = NOW.plus(SESSION_TIMEOUT).plusSeconds(1);

	User user;

	@BeforeEach
	void beforeEach() {
		this.user = new User("user-1", "Name", UserPlatform.WEB);
	}

	@Test
	void testGivenNoSocket_whenIsConnected_thenIsFalse() {
		assertThat(this.user.isConnected()).isFalse();
	}

	@Test
	void testGivenTwoSockets_whenOneIsUnbound_thenUserIsStillConnected() {
		this.user.bindSocket("socket-1");
		this.user.bindSocket("socket-2");

		this.user.unbindSocket("socket-1", NOW);

		assertThat(this.user.isConnected()).isTrue();
	}

	@Test
	void testGivenTwoSockets_whenOneIsUnbound_thenTheOtherStaysBound() {
		this.user.bindSocket("socket-1");
		this.user.bindSocket("socket-2");

		this.user.unbindSocket("socket-1", NOW);

		assertThat(this.user.getSocketIds()).containsExactly("socket-2");
	}

	@Test
	void testGivenUserWithoutSocketLongerThanTheGracePeriod_whenCheck_thenIsTrue() {
		this.user.startWaitingForSocket(NOW);

		assertThat(this.user.hasBeenWithoutSocketLongerThan(GRACE_PERIOD, NOW.plus(GRACE_PERIOD).plusSeconds(1))).isTrue();
	}

	@Test
	void testGivenUserWithoutSocketForExactlyTheGracePeriod_whenCheck_thenIsFalse() {
		this.user.startWaitingForSocket(NOW);

		assertThat(this.user.hasBeenWithoutSocketLongerThan(GRACE_PERIOD, NOW.plus(GRACE_PERIOD))).isFalse();
	}

	@Test
	void testGivenUserWhoNeverStartedWaiting_whenCheck_thenIsFalse() {
		assertThat(this.user.hasBeenWithoutSocketLongerThan(GRACE_PERIOD, NOW.plus(GRACE_PERIOD).plusSeconds(1))).isFalse();
	}

	@Test
	void testGivenWaitingUser_whenBindSocket_thenGracePeriodIsCleared() {
		this.user.startWaitingForSocket(NOW);
		this.user.bindSocket("socket-1");
		this.user.unbindSocket("socket-1", NOW.plus(GRACE_PERIOD));

		assertThat(this.user.hasBeenWithoutSocketLongerThan(GRACE_PERIOD, NOW.plus(GRACE_PERIOD).plusSeconds(1))).isFalse();
	}

	// USER-4
	@Test
	void testGivenNameWithSurroundingSpaces_whenRename_thenNameIsStoredTrimmed() throws NotAllowedException {
		this.user.rename("  Gamer  ");

		assertEquals("Gamer", this.user.getName());
	}

	// USER-4
	@ParameterizedTest
	@ValueSource(strings = { "abc", "  abc ", "abcdefghijklmnopqrst" })
	void testGivenNameInRangeAfterTrim_whenRename_thenNameIsChanged(String name) throws NotAllowedException {
		this.user.rename(name);

		assertEquals(name.strip(), this.user.getName());
	}

	// USER-4
	@ParameterizedTest
	@ValueSource(strings = { "", "   ", "ab", "  ab  ", "abcdefghijklmnopqrstu" })
	void testGivenNameOutOfRangeAfterTrim_whenRename_thenCodeIsInvalidUsername(String name) {
		NotAllowedException exception = assertThrows(NotAllowedException.class, () -> this.user.rename(name));

		assertEquals(UserExceptionCode.INVALID_USERNAME, exception.getCode());
	}

	// USER-4
	@Test
	void testGivenNameOutOfRange_whenRename_thenNameIsKept() {
		assertThrows(NotAllowedException.class, () -> this.user.rename("ab"));

		assertEquals("Name", this.user.getName());
	}

	// USER-7
	@Test
	void testGivenNoRequestRegistered_whenCheckRequests_thenIsFalse() {
		assertFalse(this.user.hasBeenWithoutRequestsLongerThan(SESSION_TIMEOUT, AFTER_SESSION_TIMEOUT));
	}

	// USER-7
	@Test
	void testGivenLastRequestBeyondTheTimeout_whenCheckRequests_thenIsTrue() {
		this.user.registerRequest(NOW);

		assertTrue(this.user.hasBeenWithoutRequestsLongerThan(SESSION_TIMEOUT, AFTER_SESSION_TIMEOUT));
	}

	// USER-7
	@Test
	void testGivenLastRequestForExactlyTheTimeout_whenCheckRequests_thenIsFalse() {
		this.user.registerRequest(NOW);

		assertFalse(this.user.hasBeenWithoutRequestsLongerThan(SESSION_TIMEOUT, NOW.plus(SESSION_TIMEOUT)));
	}

	// USER-7
	@Test
	void testGivenNewRequest_whenCheckRequests_thenTimeoutCountsFromIt() {
		this.user.registerRequest(NOW);
		this.user.registerRequest(NOW.plus(SESSION_TIMEOUT));

		assertFalse(this.user.hasBeenWithoutRequestsLongerThan(SESSION_TIMEOUT, AFTER_SESSION_TIMEOUT));
	}

	@Test
	void testGivenRegisteredRequest_whenClone_thenCopyKeepsTheRequestTime() {
		this.user.registerRequest(NOW);

		User cloned = this.user.clone();

		assertTrue(cloned.hasBeenWithoutRequestsLongerThan(SESSION_TIMEOUT, AFTER_SESSION_TIMEOUT));
	}

	@Test
	void testGivenUserWithSocket_whenClone_thenCopyKeepsTheSocket() {
		this.user.bindSocket("socket-1");

		User cloned = this.user.clone();

		assertThat(cloned.getSocketIds()).containsExactly("socket-1");
	}

	@Test
	void testGivenUserWithSocket_whenCloneBindsAnother_thenOriginalIsNotAffected() {
		this.user.bindSocket("socket-1");
		User cloned = this.user.clone();

		cloned.bindSocket("socket-2");

		assertThat(this.user.getSocketIds()).containsExactly("socket-1");
	}
}
