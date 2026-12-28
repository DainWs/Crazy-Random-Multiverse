package com.dainws.games.crm.usecase.dto.response;

import java.util.List;

import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.WarriorRarity;
import com.dainws.games.crm.domain.core.card.statistics.ArmorType;
import com.dainws.games.crm.domain.core.card.statistics.DamageType;
import com.dainws.games.crm.usecase.dto.CardCodeDto;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CardDto {
	@NotNull
	@JsonProperty("catalogCode")
	private CardCodeDto catalogCode;

	@JsonProperty("name")
	private String nameKey;

	@JsonProperty("description")
	private String descriptionKey;

	@JsonProperty("texts")
	private CardTextsDto texts;

	@NotBlank
	@JsonProperty("type")
	private CardType type;

	@JsonProperty("rarity")
	private WarriorRarity rarity;

	@JsonProperty("damage")
	private Double damage;

	@JsonProperty("damageType")
	private DamageType damageType;

	@JsonProperty("armor")
	private Double armor;

	@JsonProperty("armorType")
	private ArmorType armorType;

	@JsonProperty("health")
	private Double health;

	@JsonProperty("maxHealth")
	private Double maxHealth;

	@JsonProperty("attacks")
	private Integer attacks;

	@JsonProperty("attacksLeft")
	private Integer attacksLeft;

	@JsonProperty("equipment")
	private List<CardDto> equipment;

	@JsonProperty("protected")
	private boolean protectedCard;

	@JsonProperty("attackAvailable")
	private boolean attackAvailable;

	@JsonProperty("targetable")
	private boolean targetable;

	public CardCodeDto getCatalogCode() {
		return catalogCode;
	}

	public void setCatalogCode(CardCodeDto catalogCode) {
		this.catalogCode = catalogCode;
	}

	public String getNameKey() {
		return nameKey;
	}

	public void setNameKey(String nameKey) {
		this.nameKey = nameKey;
	}

	public String getDescriptionKey() {
		return descriptionKey;
	}

	public void setDescriptionKey(String descriptionKey) {
		this.descriptionKey = descriptionKey;
	}

	public CardTextsDto getTexts() {
		return texts;
	}

	public void setTexts(CardTextsDto texts) {
		this.texts = texts;
	}

	public CardType getType() {
		return type;
	}

	public void setType(CardType type) {
		this.type = type;
	}

	public WarriorRarity getRarity() {
		return rarity;
	}

	public void setRarity(WarriorRarity rarity) {
		this.rarity = rarity;
	}

	public Double getDamage() {
		return damage;
	}

	public void setDamage(Double damage) {
		this.damage = damage;
	}

	public DamageType getDamageType() {
		return damageType;
	}

	public void setDamageType(DamageType damageType) {
		this.damageType = damageType;
	}

	public Double getArmor() {
		return armor;
	}

	public void setArmor(Double armor) {
		this.armor = armor;
	}

	public ArmorType getArmorType() {
		return armorType;
	}

	public void setArmorType(ArmorType armorType) {
		this.armorType = armorType;
	}

	public Double getHealth() {
		return health;
	}

	public void setHealth(Double health) {
		this.health = health;
	}

	public Double getMaxHealth() {
		return maxHealth;
	}

	public void setMaxHealth(Double maxHealth) {
		this.maxHealth = maxHealth;
	}

	public Integer getAttacks() {
		return attacks;
	}

	public void setAttacks(Integer attacks) {
		this.attacks = attacks;
	}

	public Integer getAttacksLeft() {
		return attacksLeft;
	}

	public void setAttacksLeft(Integer attacksLeft) {
		this.attacksLeft = attacksLeft;
	}

	public List<CardDto> getEquipment() {
		return equipment;
	}

	public void setEquipment(List<CardDto> equipment) {
		this.equipment = equipment;
	}

	public boolean isProtectedCard() {
		return protectedCard;
	}

	public void setProtectedCard(boolean protectedCard) {
		this.protectedCard = protectedCard;
	}

	public boolean isAttackAvailable() {
		return attackAvailable;
	}

	public void setAttackAvailable(boolean attackAvailable) {
		this.attackAvailable = attackAvailable;
	}

	public boolean isTargetable() {
		return targetable;
	}

	public void setTargetable(boolean targetable) {
		this.targetable = targetable;
	}
}
