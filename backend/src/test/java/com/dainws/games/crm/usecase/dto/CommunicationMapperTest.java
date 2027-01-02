package com.dainws.games.crm.usecase.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.dainws.games.crm.domain.builder.CardBuilder;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.action.ActionOutcome;
import com.dainws.games.crm.domain.core.board.ZoneWithLeader;
import com.dainws.games.crm.domain.core.card.CombatResult;
import com.dainws.games.crm.domain.core.card.Warrior;
import com.dainws.games.crm.domain.core.card.statistics.StatisticValue;
import com.dainws.games.crm.domain.core.event.Event;
import com.dainws.games.crm.domain.core.event.EventCode;
import com.dainws.games.crm.domain.core.event.EventDetails;
import com.dainws.games.crm.domain.core.player.Player;
import com.dainws.games.crm.usecase.dto.response.EventDetailsDto;
import com.dainws.games.crm.usecase.dto.response.EventDto;

class CommunicationMapperTest {

	private static final int SEQUENCE = 7;
	private static final int PLAYERS = 2;
	private static final double ARMOR_DAMAGE = 3;
	private static final double HEALTH_DAMAGE = 4;

	CommunicationMapper mapper;

	@BeforeEach
	void beforeEach() {
		this.mapper = new CommunicationMapper();
	}

	@Test
	void testGivenEventWithSequence_whenMapToDto_thenDtoHasTheSameSequence() {
		Game game = this.createGame();
		Player receiver = game.getPlayers().get(0);
		Event event = new Event(EventCode.TURN_CHANGE, game);
		event.setSequence(SEQUENCE);

		EventDto eventDto = this.mapper.mapToDto(event, receiver);

		assertThat(eventDto.getSequence()).isEqualTo(SEQUENCE);
	}

	@Test
	void testGivenGameSyncEvent_whenMapToDto_thenDetailsHaveTheHandOfTheReceiver() {
		Game game = this.createGame();
		Player receiver = game.getPlayers().get(0);
		Warrior cardInHand = CardBuilder.buildCommonWarrior();
		receiver.getHand().addCard(cardInHand);
		Event event = new Event(EventCode.GAME_SYNC, game);

		EventDto eventDto = this.mapper.mapToDto(event, receiver);

		assertThat(this.handCodesOf(eventDto))
				.contains(cardInHand.getCode().codeText());
	}

	@Test
	void testGivenGameSyncEvent_whenMapToDto_thenHandDoesNotContainCardsOfOtherPlayers() {
		Game game = this.createGame();
		Player receiver = game.getPlayers().get(0);
		Player other = game.getPlayers().get(1);
		Warrior cardOfOther = CardBuilder.buildCommonWarrior();
		other.getHand().addCard(cardOfOther);
		Event event = new Event(EventCode.GAME_SYNC, game);

		EventDto eventDto = this.mapper.mapToDto(event, receiver);

		assertThat(this.handCodesOf(eventDto))
				.doesNotContain(cardOfOther.getCode().codeText());
	}

	@Test
	void testGivenAttackEvent_whenMapToDto_thenDetailsHaveTheDamage() {
		Game game = this.createGame();
		Player receiver = game.getPlayers().get(0);
		EventDetails details = new EventDetails(game);
		CombatResult result = this.combatResult(ARMOR_DAMAGE, HEALTH_DAMAGE, false);
		details.setActionOutcome(ActionOutcome.from(result));
		Event event = new Event(EventCode.PLAYER_ATTACK_CARD, details);

		EventDetailsDto detailsDto = this.mapper.mapToDto(event, receiver).getDetails();

		assertThat(List.of(detailsDto.getArmorDamage(), detailsDto.getHealthDamage()))
				.containsExactly(ARMOR_DAMAGE, HEALTH_DAMAGE);
	}

	// CON-21, EQUIP-5
	@ParameterizedTest
	@ValueSource(booleans = { true, false })
	void testGivenEventWithOutcome_whenMapToDto_thenDetailsSayWhetherTheTargetDied(boolean isTargetDead) {
		Game game = this.createGame();
		EventDetails details = new EventDetails(game);
		CombatResult result = this.combatResult(0, 0, isTargetDead);
		details.setActionOutcome(ActionOutcome.from(result));
		Event event = new Event(EventCode.PLAYER_EQUIP_CARD, details);

		EventDetailsDto detailsDto = this.mapper.mapToDto(event, game.getPlayers().get(0)).getDetails();

		assertThat(detailsDto.getTargetDead()).isEqualTo(isTargetDead);
	}

	@Test
	void testGivenCardDealtToTheReceiver_whenMapToDto_thenDetailsHaveTheCard() {
		Game game = this.createGame();
		Player receiver = game.getPlayers().get(0);
		Event event = this.createReceiveCardEvent(game, receiver);

		EventDetailsDto detailsDto = this.mapper.mapToDto(event, receiver).getDetails();

		assertThat(detailsDto.getTargetCard()).isNotNull();
	}

	@Test
	void testGivenCardDealtToAnotherPlayer_whenMapToDto_thenDetailsHaveNoCard() {
		Game game = this.createGame();
		Player receiver = game.getPlayers().get(0);
		Player dealtPlayer = game.getPlayers().get(1);
		Event event = this.createReceiveCardEvent(game, dealtPlayer);

		EventDetailsDto detailsDto = this.mapper.mapToDto(event, receiver).getDetails();

		assertThat(detailsDto.getTargetCard()).isNull();
	}

	@Test
	void testGivenCardDealtToAnotherPlayer_whenMapToDto_thenDetailsStillNameTheDealtPlayer() {
		Game game = this.createGame();
		Player receiver = game.getPlayers().get(0);
		Player dealtPlayer = game.getPlayers().get(1);
		Event event = this.createReceiveCardEvent(game, dealtPlayer);

		EventDetailsDto detailsDto = this.mapper.mapToDto(event, receiver).getDetails();

		assertThat(detailsDto.getTargetPlayer().getCode()).isEqualTo(dealtPlayer.getCode());
	}

	@Test
	void testGivenEventThatIsNotAnAttack_whenMapToDto_thenDetailsHaveNoOutcome() {
		Game game = this.createGame();
		Player receiver = game.getPlayers().get(0);
		Event event = new Event(EventCode.TURN_CHANGE, game);

		EventDetailsDto detailsDto = this.mapper.mapToDto(event, receiver).getDetails();

		assertThat(detailsDto.getTargetDead()).isNull();
	}

	@Test
	void testGivenEventThatIsNotGameSync_whenMapToDto_thenDetailsHaveNoHand() {
		Game game = this.createGame();
		Player receiver = game.getPlayers().get(0);
		Event event = new Event(EventCode.TURN_CHANGE, game);

		EventDto eventDto = this.mapper.mapToDto(event, receiver);

		assertThat(eventDto.getDetails().getHand()).isNull();
	}

	private Event createReceiveCardEvent(Game game, Player dealtPlayer) {
		EventDetails details = new EventDetails(game);
		details.setTargetPlayer(dealtPlayer);
		details.setTargetCard(CardBuilder.buildCommonWarrior());
		return new Event(EventCode.PLAYER_RECEIVE_CARD, details);
	}

	private Game createGame() {
		return new GameBuilder() //
				.withZoneFactory(ZoneWithLeader::new) //
				.withNRandomPlayers(PLAYERS) //
				.build();
	}

	private List<String> handCodesOf(EventDto eventDto) {
		return eventDto.getDetails().getHand().stream() //
				.map(card -> card.getCatalogCode().getCode()) //
				.toList();
	}
	
	private CombatResult combatResult(double armorDamage, double healthDamage, boolean isDead) {
		StatisticValue armor = StatisticValue.from(armorDamage);
		StatisticValue health = StatisticValue.from(healthDamage);
		return new CombatResult(armor, health, isDead);
	}
}
