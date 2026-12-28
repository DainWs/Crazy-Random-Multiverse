package com.dainws.games.crm.usecase.ai.prompt;

import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.statistics.ArmorType;
import com.dainws.games.crm.domain.core.card.statistics.DamageType;
import com.dainws.games.crm.usecase.dto.CardCodeDto;
import com.dainws.games.crm.usecase.dto.PositionDto;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/** A card of the board, of the hand or an equipment: each one sends only the fields it has (AI-8). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CardDto {
	@JsonProperty("position")
	private PositionDto position;

	@JsonProperty("catalogCode")
	private CardCodeDto catalogCode;

	@JsonProperty("type")
	private CardType type;

	@JsonProperty("damage")
	private Number damage;

	@JsonProperty("damageType")
	private DamageType damageType;

	@JsonProperty("armor")
	private Number armor;

	@JsonProperty("armorType")
	private ArmorType armorType;

	@JsonProperty("health")
	private Number health;

	@JsonProperty("maxHealth")
	private Number maxHealth;

	@JsonProperty("attacks")
	private Integer attacks;

	@JsonProperty("protected")
	private Boolean protectedCard;

	public PositionDto getPosition() {
		return this.position;
	}

	public void setPosition(PositionDto position) {
		this.position = position;
	}

	public CardCodeDto getCatalogCode() {
		return this.catalogCode;
	}

	public void setCatalogCode(CardCodeDto catalogCode) {
		this.catalogCode = catalogCode;
	}

	public CardType getType() {
		return this.type;
	}

	public void setType(CardType type) {
		this.type = type;
	}

	public Number getDamage() {
		return this.damage;
	}

	public void setDamage(Number damage) {
		this.damage = damage;
	}

	public DamageType getDamageType() {
		return this.damageType;
	}

	public void setDamageType(DamageType damageType) {
		this.damageType = damageType;
	}

	public Number getArmor() {
		return this.armor;
	}

	public void setArmor(Number armor) {
		this.armor = armor;
	}

	public ArmorType getArmorType() {
		return this.armorType;
	}

	public void setArmorType(ArmorType armorType) {
		this.armorType = armorType;
	}

	public Number getHealth() {
		return this.health;
	}

	public void setHealth(Number health) {
		this.health = health;
	}

	public Number getMaxHealth() {
		return this.maxHealth;
	}

	public void setMaxHealth(Number maxHealth) {
		this.maxHealth = maxHealth;
	}

	public Integer getAttacks() {
		return this.attacks;
	}

	public void setAttacks(Integer attacks) {
		this.attacks = attacks;
	}

	public Boolean getProtectedCard() {
		return this.protectedCard;
	}

	public void setProtectedCard(Boolean protectedCard) {
		this.protectedCard = protectedCard;
	}
}
