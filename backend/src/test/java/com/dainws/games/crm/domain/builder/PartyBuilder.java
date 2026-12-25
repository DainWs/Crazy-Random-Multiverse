package com.dainws.games.crm.domain.builder;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.core.GameMode;
import com.dainws.games.crm.domain.core.card.Leader;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.domain.mode.GameModes;
import com.dainws.games.crm.persistence.memory.MemoryCardRepository;

public class PartyBuilder {
	private User owner;
	private GameMode gameMode;
	private Deck deck;

	public PartyBuilder() {
		this.owner = new User("owner", "Owner", UserPlatform.WEB);
		this.gameMode = GameModes.CLASSIC;
		this.deck = this.createDeckWithLeader();
	}

	private Deck createDeckWithLeader() {
		MemoryCardRepository deckWithLeader = new MemoryCardRepository();
		deckWithLeader.set(new Leader(0));
		return deckWithLeader;
	}

	public PartyBuilder withOwner(User owner) {
		this.owner = owner;
		return this;
	}

	public PartyBuilder withGameMode(GameMode gameMode) {
		this.gameMode = gameMode;
		return this;
	}

	public PartyBuilder withDeck(Deck deck) {
		this.deck = deck;
		return this;
	}

	public Party build() {
		try {
			return Party.createWithDeck(this.owner, this.gameMode, this.deck);
		} catch (NotAllowedException e) {
			throw new IllegalStateException("The party of the test cannot be created", e);
		}
	}
}
