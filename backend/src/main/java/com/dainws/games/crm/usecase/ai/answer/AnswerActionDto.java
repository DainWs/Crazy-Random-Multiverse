package com.dainws.games.crm.usecase.ai.answer;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/** The action the model chose: its kind and, for each kind, the fields of its branch of the schema (AI-10). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AnswerActionDto {
	@JsonProperty("kind")
	private String kind;

	@JsonProperty("card")
	private String card;

	@JsonProperty("slot")
	private String slot;

	@JsonProperty("attacker")
	private String attacker;

	@JsonProperty("target")
	private String target;

	@JsonProperty("equipment")
	private String equipment;

	public String getKind() {
		return this.kind;
	}

	public void setKind(String kind) {
		this.kind = kind;
	}

	public String getCard() {
		return this.card;
	}

	public void setCard(String card) {
		this.card = card;
	}

	public String getSlot() {
		return this.slot;
	}

	public void setSlot(String slot) {
		this.slot = slot;
	}

	public String getAttacker() {
		return this.attacker;
	}

	public void setAttacker(String attacker) {
		this.attacker = attacker;
	}

	public String getTarget() {
		return this.target;
	}

	public void setTarget(String target) {
		this.target = target;
	}

	public String getEquipment() {
		return this.equipment;
	}

	public void setEquipment(String equipment) {
		this.equipment = equipment;
	}
}
