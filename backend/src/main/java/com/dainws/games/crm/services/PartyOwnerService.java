package com.dainws.games.crm.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.PartyCode;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserClient;
import com.dainws.games.crm.domain.UserCode;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.repositories.PartyRepository;
import com.dainws.games.crm.services.exception.PartyException;
import com.dainws.games.crm.usecase.dto.UpdatePartyRequest;

@Service
public class PartyOwnerService {
	private UserClient userClient;
	private GameService gameService;
	private PartyRepository repository;

	public PartyOwnerService(PartyRepository repository, GameService gameService) {
		this.userClient = UserClient.NONE;
		this.repository = repository;
		this.gameService = gameService;
	}

	public void updateParty(User supposedOwner, PartyCode partyCode, UpdatePartyRequest request)
			throws PartyException, NotAllowedException {

		Party party = this.getPartyOwnedBy(partyCode, supposedOwner);
		party.setMaxUsers(request.getMaxUsers());
		party.changeMode(request.getGameMode().getDomainGameMode());

		this.repository.save(party);
		this.userClient.sendPartyInfo(party);
	}

	public void kickUserFromParty(User supposedOwner, PartyCode partyCode, UserCode userToKick) throws PartyException {
		try {
			Party party = this.getPartyOwnedBy(partyCode, supposedOwner);
			if (party.isOwner(userToKick)) {
				throw PartyException.cannotKickOwner();
			}

			User kickedUser = party.getUser(userToKick);
			party.remove(userToKick);

			this.repository.save(party);
			this.userClient.sendPartyInfo(party);
			this.userClient.sendPartyInfo(kickedUser, party);
		} catch (NotAllowedException e) {
			throw new PartyException(e.getCode(), e);
		}
	}

	/** AI-2 */
	public void addAi(User supposedOwner, PartyCode partyCode) throws PartyException, NotAllowedException {
		Party party = this.getPartyOwnedBy(partyCode, supposedOwner);
		party.addAi();

		this.repository.save(party);
		this.userClient.sendPartyInfo(party);
	}

	public void startPartyGame(User supposedOwner, PartyCode partyCode) throws PartyException {
		Party party = this.getPartyOwnedBy(partyCode, supposedOwner);

		try {
			party.ensureCanStart();
			this.gameService.loadPartyGame(party);
		} catch (NotAllowedException e) {
			throw new PartyException(e.getCode(), e);
		}

		this.repository.save(party);
	}

	private Party getPartyOwnedBy(PartyCode partyCode, User supposedOwner) throws PartyException {
		if (!this.repository.has(partyCode)) {
			throw PartyException.partyNotFound();
		}

		Party party = this.repository.find(partyCode);
		if (!party.isOwner(supposedOwner)) {
			throw PartyException.userIsNotPartyOwner();
		}

		return party;
	}

	@Autowired
	public void setUserClient(UserClient userClient) {
		this.userClient = userClient;
	}
}
