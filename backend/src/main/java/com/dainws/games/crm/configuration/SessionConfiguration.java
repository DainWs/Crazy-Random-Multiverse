package com.dainws.games.crm.configuration;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.session.MapSessionRepository;
import org.springframework.session.config.annotation.web.http.EnableSpringHttpSession;
import org.springframework.web.context.annotation.SessionScope;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.usecase.communication.SessionUserResolver;

import jakarta.servlet.http.HttpSession;

@Configuration
@EnableSpringHttpSession
public class SessionConfiguration {
	private static final String DEFAULT_NAME_FORMAT = "Jugador %04d";
	private static final int DEFAULT_NAME_NUMBERS = 10_000;

	@Value("${spring.session.timeout}")
	Duration timeout;

	@Bean
	MapSessionRepository sessionRepository() {
		MapSessionRepository repository = new MapSessionRepository(new ConcurrentHashMap<>());
		repository.setDefaultMaxInactiveInterval(this.timeout);
		return repository;
	}

	@Bean
	@SessionScope
	User webUser(HttpSession session, RandomGenerator random) {
		String userCode = UUID.randomUUID().toString();
		String username = String.format(DEFAULT_NAME_FORMAT, random.nextInt(DEFAULT_NAME_NUMBERS));
		session.setAttribute(SessionUserResolver.USER_CODE_ATTRIBUTE, userCode);
		return new User(userCode, username, UserPlatform.WEB);
	}
}
