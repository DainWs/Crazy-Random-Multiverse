package com.dainws.games.crm.usecase.ai.prompt;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public class UserMessageDto {
	@JsonProperty("you")
	private String you;

	@JsonProperty("state")
	private StateDto state;

	@JsonProperty("hand")
	private List<CardDto> hand;

	@JsonProperty("menu")
	private MenuDto menu;

	public String getYou() {
		return this.you;
	}

	public void setYou(String you) {
		this.you = you;
	}

	public StateDto getState() {
		return this.state;
	}

	public void setState(StateDto state) {
		this.state = state;
	}

	public List<CardDto> getHand() {
		return this.hand;
	}

	public void setHand(List<CardDto> hand) {
		this.hand = hand;
	}

	public MenuDto getMenu() {
		return this.menu;
	}

	public void setMenu(MenuDto menu) {
		this.menu = menu;
	}
}
