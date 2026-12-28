package com.dainws.games.crm.usecase.dto;

/** Without a code the party goes back to the deck of the server (CON-35). */
public class ChangeDeckRequest {
	private String deckCode;

	public String getDeckCode() {
		return deckCode;
	}

	public void setDeckCode(String deckCode) {
		this.deckCode = deckCode;
	}
}
