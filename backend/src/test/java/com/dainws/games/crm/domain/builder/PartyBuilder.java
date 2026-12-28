package com.dainws.games.crm.domain.builder;

import com.dainws.games.crm.domain.Party;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.core.GameMode;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.mode.GameModes;

public class PartyBuilder {
	private User owner;
	private GameMode gameMode;
	private Deck deck;

	public PartyBuilder() {
		this.owner = new User("owner", "Owner", UserPlatform.WEB);
		this.gameMode = GameModes.CLASSIC;
		this.deck = new UploadedDeckBuilder().withLeader(0).build();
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
		return new Party(this.owner, this.gameMode, this.deck);
	}
}
