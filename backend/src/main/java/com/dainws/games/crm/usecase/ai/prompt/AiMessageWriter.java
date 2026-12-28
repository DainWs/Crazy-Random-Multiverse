package com.dainws.games.crm.usecase.ai.prompt;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.board.Zone;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.Combatant;
import com.dainws.games.crm.domain.core.card.Equipment;
import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;
import com.dainws.games.crm.domain.core.player.Hand;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.usecase.ai.AiMenu;
import com.dainws.games.crm.usecase.ai.AiNotation;
import com.dainws.games.crm.usecase.dto.CardCodeDto;
import com.dainws.games.crm.usecase.dto.PositionDto;

/** Writes the user message of AI-7: the code of the player, the state (AI-8), its hand and the menu (AI-9). */
public class AiMessageWriter {
	private final AiNotation notation;

	public AiMessageWriter(AiNotation notation) {
		this.notation = notation;
	}

	public UserMessageDto write(Game game, Player player, AiMenu menu) {
		UserMessageDto message = new UserMessageDto();
		message.setYou(player.getCode());
		message.setState(this.toStateDto(game));
		message.setHand(this.toHandDtos(player));
		message.setMenu(this.toMenuDto(menu));
		return message;
	}

	private StateDto toStateDto(Game game) {
		List<ZoneDto> zoneDtos = new ArrayList<>();
		for (Player owner : game.getAlivePlayers()) {
			zoneDtos.add(this.toZoneDto(game, owner));
		}

		StateDto state = new StateDto();
		state.setCode(game.getCode().text());
		state.setRound(game.getRoundNumber());
		state.setZones(zoneDtos);
		return state;
	}

	private ZoneDto toZoneDto(Game game, Player owner) {
		OwnerDto ownerDto = new OwnerDto();
		ownerDto.setCode(owner.getCode());
		ownerDto.setName(owner.getName());
		ownerDto.setAlive(owner.isAlive());

		Zone zone = game.getPlayerZone(owner);
		List<CardDto> cardDtos = new ArrayList<>();
		for (Coordinate coordinate : zone.getOccupiedCoordinates()) {
			cardDtos.add(this.toBoardCardDto(zone, coordinate));
		}

		ZoneDto zoneDto = new ZoneDto();
		zoneDto.setOwner(ownerDto);
		zoneDto.setCombatants(cardDtos);
		return zoneDto;
	}

	private CardDto toBoardCardDto(Zone zone, Coordinate coordinate) {
		PositionDto position = new PositionDto();
		position.setRow(coordinate.getRow());
		position.setColumn(coordinate.getColumn());

		CardDto cardDto = this.toCombatantDto(zone.getCombatant(coordinate));
		cardDto.setPosition(position);
		cardDto.setProtectedCard(zone.isProtectedAt(coordinate));
		return cardDto;
	}

	private List<CardDto> toHandDtos(Player player) {
		Hand hand = player.getHand();
		List<CardDto> cardDtos = new ArrayList<>();
		for (Combatant warrior : hand.getWarriors()) {
			cardDtos.add(this.toCombatantDto(warrior));
		}

		for (Equipment equipment : hand.getEquipment()) {
			cardDtos.add(this.toEquipmentDto(equipment));
		}

		return cardDtos;
	}

	private CardDto toCombatantDto(Combatant combatant) {
		CardDto cardDto = new CardDto();
		cardDto.setCatalogCode(this.toCatalogCodeDto(combatant.getCode()));
		cardDto.setType(combatant.getType());
		cardDto.setDamage(this.toNumber(combatant.getDamage().getValue()));
		cardDto.setDamageType(combatant.getDamage().getType());
		cardDto.setArmor(this.toNumber(combatant.getArmor().getValue()));
		cardDto.setArmorType(combatant.getArmor().getType());
		cardDto.setHealth(this.toNumber(combatant.getHealth().getValue()));
		cardDto.setMaxHealth(this.toNumber(combatant.getHealth().getMaxValue()));
		return cardDto;
	}

	private CardDto toEquipmentDto(Equipment equipment) {
		CardDto cardDto = new CardDto();
		cardDto.setCatalogCode(this.toCatalogCodeDto(equipment.getCode()));
		cardDto.setType(equipment.getType());
		cardDto.setDamage(this.toNumber(equipment.getDamageValue()));
		cardDto.setArmor(this.toNumber(equipment.getArmorValue()));
		cardDto.setHealth(this.toNumber(equipment.getHealthValue()));
		if (equipment.getExtraAttacksPerTurn() != 0) {
			cardDto.setAttacks(equipment.getExtraAttacksPerTurn());
		}

		return cardDto;
	}

	private CardCodeDto toCatalogCodeDto(CardCode cardCode) {
		CardCodeDto catalogCode = new CardCodeDto();
		catalogCode.setCode(cardCode.codeText());
		catalogCode.setType(cardCode.type());
		return catalogCode;
	}

	/** A whole value is written without decimals, as the model reads it better. */
	private Number toNumber(StatisticValue statisticValue) {
		double value = statisticValue.number();
		boolean isWhole = value == Math.rint(value);
		if (isWhole) {
			return (long) value;
		}

		return value;
	}

	private MenuDto toMenuDto(AiMenu menu) {
		MenuDto menuDto = new MenuDto();
		if (menu.hasPlace()) {
			menuDto.setPlace(this.toPlaceDto(menu));
		}

		if (menu.hasMove()) {
			menuDto.setMove(this.toMoveDto(menu));
		}

		if (menu.hasAttack()) {
			menuDto.setAttack(this.toAttackDto(menu));
		}

		if (menu.hasEquip()) {
			menuDto.setEquip(this.toEquipDto(menu));
		}

		menuDto.setPass(true);
		return menuDto;
	}

	private PlaceMenuDto toPlaceDto(AiMenu menu) {
		PlaceMenuDto placeDto = new PlaceMenuDto();
		placeDto.setCards(this.notation.encodeCards(menu.getPlaceCards()));
		placeDto.setSlots(this.notation.encodeSlots(menu.getPlaceSlots()));
		return placeDto;
	}

	private Map<String, List<String>> toMoveDto(AiMenu menu) {
		Map<String, List<String>> moveDto = new LinkedHashMap<>();
		for (Map.Entry<Coordinate, List<Coordinate>> move : menu.getMoves().entrySet()) {
			moveDto.put(this.notation.encodeSlot(move.getKey()), this.notation.encodeSlots(move.getValue()));
		}

		return moveDto;
	}

	private AttackMenuDto toAttackDto(AiMenu menu) {
		AttackMenuDto attackDto = new AttackMenuDto();
		attackDto.setAttackers(this.notation.encodeSlots(menu.getAttackers()));
		attackDto.setTargets(this.notation.encodeTargets(menu.getTargets()));
		return attackDto;
	}

	private EquipMenuDto toEquipDto(AiMenu menu) {
		EquipMenuDto equipDto = new EquipMenuDto();
		equipDto.setEquipment(this.notation.encodeCards(menu.getEquipment()));
		equipDto.setCards(this.notation.encodeSlots(menu.getEquipSlots()));
		return equipDto;
	}
}
