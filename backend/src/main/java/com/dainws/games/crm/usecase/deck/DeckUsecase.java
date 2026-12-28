package com.dainws.games.crm.usecase.deck;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Component;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.PartyCode;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserClient;
import com.dainws.games.crm.domain.UserCode;
import com.dainws.games.crm.domain.core.dealer.DeckCode;
import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.usecase.PartyOwnerService;
import com.dainws.games.crm.usecase.deck.format.DeckContent;
import com.dainws.games.crm.usecase.deck.format.DeckReader;
import com.dainws.games.crm.usecase.exception.DeckException;

/** The deck that the owner of a party chooses for its games (UPLOAD-1 to UPLOAD-3). */
@Component
public class DeckUsecase {
	private final PartyOwnerService partyOwnerService;
	private final DeckService deckService;
	private final DeckStorage storage;
	private final Set<UserCode> uploadingUsers;
	private DeckReader reader;
	private UserClient userClient;

	public DeckUsecase(PartyOwnerService partyOwnerService, DeckService deckService, DeckStorage storage) {
		this.partyOwnerService = partyOwnerService;
		this.deckService = deckService;
		this.storage = storage;
		this.uploadingUsers = ConcurrentHashMap.newKeySet();
		this.userClient = UserClient.NONE;
	}

	/** The file is not received until it is opened, so a user who cannot upload a deck is rejected without it. */
	public UploadedDeck upload(User supposedOwner, PartyCode partyCode, InputStreamSource file)
			throws IOException, NotAllowedException {
		Party party = this.partyOwnerService.getPartyOwnedBy(partyCode, supposedOwner);
		party.ensureUnlocked();

		if (!this.uploadingUsers.add(supposedOwner.getCode())) {
			throw DeckException.uploadInProgress();
		}

		try {
			UploadedDeck deck = this.receive(file);
			this.giveToParty(deck, supposedOwner, partyCode);
			this.userClient.sendPartyInfo(party);
			return deck;
		} finally {
			this.uploadingUsers.remove(supposedOwner.getCode());
		}
	}

	private UploadedDeck receive(InputStreamSource file) throws IOException, NotAllowedException {
		DeckContent content = this.read(file);
		UploadedDeck deck = UploadedDeck.from(content.getName(), content.getCards());

		try (InputStream input = this.open(file)) {
			this.storage.store(deck, input);
		}

		return deck;
	}

	private DeckContent read(InputStreamSource file) throws IOException {
		try (InputStream input = this.open(file)) {
			return this.reader.read(input);
		}
	}

	private InputStream open(InputStreamSource file) throws IOException {
		return new BufferedInputStream(file.getInputStream());
	}

	/** While its deck was received, the party can have been locked or removed (UPLOAD-3) or have another owner (CON-35). */
	private void giveToParty(UploadedDeck deck, User supposedOwner, PartyCode partyCode) throws NotAllowedException {
		try {
			Party party = this.partyOwnerService.getPartyOwnedBy(partyCode, supposedOwner);
			this.deckService.giveNewDeck(party, deck);
		} catch (NotAllowedException | RuntimeException exception) {
			this.storage.remove(deck.getCode());
			throw exception;
		}
	}

	public void choose(User supposedOwner, PartyCode partyCode, DeckCode deckCode) throws NotAllowedException {
		Party party = this.partyOwnerService.getPartyOwnedBy(partyCode, supposedOwner);
		this.deckService.giveKeptDeck(party, deckCode);

		this.userClient.sendPartyInfo(party);
	}

	public void chooseServerDeck(User supposedOwner, PartyCode partyCode) throws NotAllowedException {
		Party party = this.partyOwnerService.getPartyOwnedBy(partyCode, supposedOwner);
		this.deckService.giveServerDeck(party);

		this.userClient.sendPartyInfo(party);
	}

	@Autowired
	public void setReader(DeckReader reader) {
		this.reader = reader;
	}

	@Autowired
	public void setUserClient(UserClient userClient) {
		this.userClient = userClient;
	}
}
