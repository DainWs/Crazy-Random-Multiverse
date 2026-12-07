package com.dainws.games.crm.usecase.ai.prompt;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public class StateDto {
	@JsonProperty("code")
	private String code;

	@JsonProperty("round")
	private int round;

	@JsonProperty("zones")
	private List<ZoneDto> zones;

	public String getCode() {
		return this.code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public int getRound() {
		return this.round;
	}

	public void setRound(int round) {
		this.round = round;
	}

	public List<ZoneDto> getZones() {
		return this.zones;
	}

	public void setZones(List<ZoneDto> zones) {
		this.zones = zones;
	}
}
