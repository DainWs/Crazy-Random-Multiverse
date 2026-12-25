package com.dainws.games.crm.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.session.MapSession;
import org.springframework.session.MapSessionRepository;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.usecase.communication.SessionUserResolver;

class SessionConfigurationTest {

	private static final Duration SESSION_TIMEOUT = Duration.ofHours(24);

	@Test
	void testGivenConfiguredTimeout_whenCreateSession_thenSessionExpiresAfterIt() {
		SessionConfiguration configuration = new SessionConfiguration();
		configuration.timeout = SESSION_TIMEOUT;
		MapSessionRepository repository = configuration.sessionRepository();

		MapSession session = repository.createSession();

		assertThat(session.getMaxInactiveInterval()).isEqualTo(SESSION_TIMEOUT);
	}

	// USER-2
	@ParameterizedTest
	@CsvSource({ "4821, Jugador 4821", "42, Jugador 0042", "0, Jugador 0000", "9999, Jugador 9999" })
	void testGivenRandomNumber_whenCreateWebUser_thenNameIsJugadorWithFourDigits(int number, String expected) {
		User user = new SessionConfiguration().webUser(new MockHttpSession(), this.randomPicking(number));

		assertEquals(expected, user.getName());
	}

	// USER-2
	@Test
	void testGivenRandomGenerator_whenCreateWebUser_thenNumberIsDrawnBelowTenThousand() {
		User user = new SessionConfiguration().webUser(new MockHttpSession(), this.randomPicking(Integer.MAX_VALUE));

		assertEquals("Jugador 9999", user.getName());
	}

	@Test
	void testGivenSession_whenCreateWebUser_thenSessionKeepsTheUserCode() {
		MockHttpSession session = new MockHttpSession();

		User user = new SessionConfiguration().webUser(session, this.randomPicking(0));

		assertEquals(user.getCode().text(), session.getAttribute(SessionUserResolver.USER_CODE_ATTRIBUTE));
	}

	private RandomGenerator randomPicking(int value) {
		return new RandomGenerator() {
			@Override
			public long nextLong() {
				return value;
			}

			@Override
			public int nextInt(int bound) {
				return Math.min(value, bound - 1);
			}
		};
	}
}
