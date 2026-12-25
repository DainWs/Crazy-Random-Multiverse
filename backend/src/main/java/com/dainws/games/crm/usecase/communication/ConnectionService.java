package com.dainws.games.crm.usecase.communication;

import java.time.Clock;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserCode;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.usecase.GameService;
import com.dainws.games.crm.usecase.UserService;

/** Binds the sockets to the users of their sessions, and finds what those users have. */
@Service
@ConditionalOnProperty(value = "crm.communication.socket-io.enabled", havingValue = "true", matchIfMissing = true)
public class ConnectionService {
	private final SessionUserResolver sessionUserResolver;
	private final UserService userService;
	private final GameService gameService;
	private Clock clock;

	public ConnectionService(SessionUserResolver sessionUserResolver, UserService userService, GameService gameService) {
		this.sessionUserResolver = sessionUserResolver;
		this.userService = userService;
		this.gameService = gameService;
		this.clock = Clock.systemUTC();
	}

	/** Returns the user the socket is bound to, or empty when the session has no registered user. */
	public Optional<User> bind(String socketId, String cookieHeader) {
		Optional<User> optionalUser = this.findUserOf(cookieHeader);
		if (optionalUser.isPresent()) {
			User user = optionalUser.get();
			user.bindSocket(socketId);
			this.userService.update(user);
		}

		return optionalUser;
	}

	public void unbind(String socketId, String cookieHeader) {
		Optional<User> optionalUser = this.findUserOf(cookieHeader);
		if (optionalUser.isPresent()) {
			User user = optionalUser.get();
			user.unbindSocket(socketId, this.clock.instant());
			this.userService.update(user);
		}
	}

	private Optional<User> findUserOf(String cookieHeader) {
		Optional<UserCode> optionalCode = this.sessionUserResolver.resolve(cookieHeader);
		if (optionalCode.isEmpty()) {
			return Optional.empty();
		}

		UserCode userCode = optionalCode.get();
		if (this.userService.exists(userCode)) {
			return Optional.of(this.userService.get(userCode));
		}

		return Optional.empty();
	}

	public Optional<Game> findActiveGameOf(User user) {
		return this.gameService.findActiveGameOf(user);
	}

	public boolean exists(Game game) {
		return this.gameService.exists(game.getCode());
	}

	public Optional<Party> findPartyOf(User user) {
		return this.userService.findPartyOf(user);
	}

	@Autowired
	public void setClock(Clock clock) {
		this.clock = clock;
	}
}
