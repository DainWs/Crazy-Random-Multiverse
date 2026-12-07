package com.dainws.games.crm.usecase.ai.prompt;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/** The kinds the menu offers; a kind with nothing to choose from is left out (AI-9). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MenuDto {
	@JsonProperty("place")
	private PlaceMenuDto place;

	@JsonProperty("move")
	private Map<String, List<String>> move;

	@JsonProperty("attack")
	private AttackMenuDto attack;

	@JsonProperty("equip")
	private EquipMenuDto equip;

	@JsonProperty("pass")
	private Boolean pass;

	public PlaceMenuDto getPlace() {
		return this.place;
	}

	public void setPlace(PlaceMenuDto place) {
		this.place = place;
	}

	public Map<String, List<String>> getMove() {
		return this.move;
	}

	public void setMove(Map<String, List<String>> move) {
		this.move = move;
	}

	public AttackMenuDto getAttack() {
		return this.attack;
	}

	public void setAttack(AttackMenuDto attack) {
		this.attack = attack;
	}

	public EquipMenuDto getEquip() {
		return this.equip;
	}

	public void setEquip(EquipMenuDto equip) {
		this.equip = equip;
	}

	public Boolean getPass() {
		return this.pass;
	}

	public void setPass(Boolean pass) {
		this.pass = pass;
	}
}
