package com.dainws.games.crm.usecase;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.PartyCode;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserClient;
import com.dainws.games.crm.domain.UserCode;
import com.dainws.games.crm.domain.core.GameMode;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.repositories.UserRepository;
import com.dainws.games.crm.usecase.dto.CreatePartyRequest;
import com.dainws.games.crm.usecase.exception.UserException;

@Service
public class UserService {
	private UserRepository userRepository;
	private PartyService partyService;
	private GameService gameService;
	private UserClient userClient;
	private Deck deck;
	private Clock clock;

	@Value("${crm.user.disconnect-grace-period}")
	private Duration disconnectGracePeriod;

	@Value("${spring.session.timeout}")
	private Duration sessionTimeout;

	@Value("${crm.ai.enabled}")
	private boolean isAiEnabled;

	private final Logger logger;

	public UserService(UserRepository userRepository, PartyService partyService) {
		this.userRepository = userRepository;
		this.partyService = partyService;
		this.userClient = UserClient.NONE;
		this.clock = Clock.systemUTC();
		this.logger = LoggerFactory.getLogger(getClass());
	}
	
	public List<Party> getParties() {
		return this.partyService.getParties();
	}
	
	public Party createParty(User partyOwner, CreatePartyRequest request) throws NotAllowedException {
		GameMode gameMode = request.getGameMode().getDomainGameMode();

		User user = this.userRepository.find(partyOwner.getCode());
		Party party = Party.createWithDeck(user, gameMode, this.deck);
		party.setMaxUsers(request.getMaxUsers());
		if (this.isAiEnabled) {
			party.allowAis();
		}

		return this.partyService.createParty(party);
	}
	
	public Party joinParty(PartyCode partyCode, User user) {
		return this.partyService.joinParty(partyCode, this.userRepository.find(user.getCode()));
	}
	
	public Optional<Party> findPartyOf(User user) {
		return this.partyService.findPartyOf(user);
	}

	public boolean exists(UserCode code) {
		return this.userRepository.has(code);
	}

	public User get(UserCode code) {
		return this.userRepository.find(code);
	}
	
	public void create(User user) {
		Instant now = this.clock.instant();
		user.startWaitingForSocket(now);
		user.registerRequest(now);
		this.userRepository.save(user);
	}

	public void update(User user) {
		this.userRepository.save(user);
	}

	public void rename(UserCode code, String name) throws NotAllowedException {
		User user = this.userRepository.find(code);

		if (this.partyService.findPartyOf(user).isPresent()) {
			throw UserException.inParty();
		}

		user.rename(name);
		this.userRepository.save(user);
	}

	public void registerRequestOf(UserCode code) {
		try {
			Instant instant = this.clock.instant();

			this.userRepository.find(code).registerRequest(instant);
		} catch (NotFoundException e) {
			// Ignored on purpose: the user was deleted, so its session has nothing to renew
			this.logger.debug("User {} was deleted before its request was registered", code);
		}
	}

	public void deleteDisconnectedUsers() {
		Instant now = this.clock.instant();

		for (User user : this.userRepository.findAll()) {
			if (this.shouldDeleteForInactivity(user, now)) {
				this.deleteInactive(user);
			}
		}
	}
	
	private boolean shouldDeleteForInactivity(User user, Instant now) {
		return user.hasBeenWithoutSocketLongerThan(this.disconnectGracePeriod, now)
			|| user.hasBeenWithoutRequestsLongerThan(this.sessionTimeout, now);
	}

	private void deleteInactive(User user) {
		this.logger.info("Deleting user {} after the grace period without a socket or the expiry of its session",
				user.getCode());

		try {
			this.delete(user.getCode());
		} catch (RuntimeException e) {
			this.logger.error("User {} could not be deleted", user.getCode(), e);
		}
	}

	public void delete(UserCode userCode) {
		User user = this.userRepository.find(userCode);
		// AI-17: when it was the last person, the party and its game are removed first, so nothing is published
		this.partyService.leaveDeletedUser(user);
		this.gameService.eliminate(user);
		this.userRepository.delete(userCode);
		this.userClient.disconnect(user);
	}

	@Autowired
	public void setGameService(GameService gameService) {
		this.gameService = gameService;
	}

	@Autowired
	public void setClock(Clock clock) {
		this.clock = clock;
	}

	@Autowired
	public void setUserClient(UserClient userClient) {
		this.userClient = userClient;
	}

	@Autowired
	public void setDeck(Deck deck) {
		this.deck = deck;
	}

	public void setDisconnectGracePeriod(Duration disconnectGracePeriod) {
		this.disconnectGracePeriod = disconnectGracePeriod;
	}

	public void setSessionTimeout(Duration sessionTimeout) {
		this.sessionTimeout = sessionTimeout;
	}

	public void setAiEnabled(boolean isAiEnabled) {
		this.isAiEnabled = isAiEnabled;
	}
}
