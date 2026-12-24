package com.dainws.games.crm.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.UserPlatform;
import com.dainws.games.crm.domain.builder.GameBuilder;
import com.dainws.games.crm.domain.builder.PlayerBuilder;
import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.action.ActionContextTemplate;
import com.dainws.games.crm.domain.core.action.ActionType;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.persistence.memory.MemoryGameRepository;
import com.dainws.games.crm.persistence.memory.RemovedOnFindGameRepository;
import com.dainws.games.crm.usecase.exception.AccessDeniedException;

class PlayerUsecaseTest {

	private static final String USER_CODE = "user-1";
	private static final String OTHER_USER_CODE = "user-2";
	private static final String UNKNOWN_PLAYER_CODE = "unknown";

	private MemoryGameRepository gameRepository = new MemoryGameRepository();

	@Test
	void testGivenEquipAction_whenPerformAction_thenEquipIsPerformed() {
		RecordingPlayerActionFacade facade = new RecordingPlayerActionFacade();
		GameCode gameCode = this.registerGame();
		ActionContextTemplate contextTemplate = this.createTemplate(ActionType.EQUIP_ACTION, gameCode, USER_CODE);
		contextTemplate.setTargetPlayerCode(PlayerCode.from(USER_CODE));
		PlayerUsecase playerUsecase = new PlayerUsecase(facade, this.gameRepository);

		playerUsecase.performAction(this.createUser(USER_CODE), contextTemplate);

		assertThat(facade.getPerformedActions())
				.containsExactly(ActionType.EQUIP_ACTION);
	}

	@Test
	void testGivenSurrenderAction_whenPerformAction_thenSurrenderIsPerformed() {
		RecordingPlayerActionFacade facade = new RecordingPlayerActionFacade();
		GameCode gameCode = this.registerGame();
		ActionContextTemplate contextTemplate = this.createTemplate(ActionType.SURRENDER_ACTION, gameCode, USER_CODE);
		PlayerUsecase playerUsecase = new PlayerUsecase(facade, this.gameRepository);

		playerUsecase.performAction(this.createUser(USER_CODE), contextTemplate);

		assertThat(facade.getPerformedActions())
				.containsExactly(ActionType.SURRENDER_ACTION);
	}

	@Test
	void testGivenSourcePlayerOfAnotherUser_whenPerformAction_thenAccessIsDenied() {
		RecordingPlayerActionFacade facade = new RecordingPlayerActionFacade();
		ThrowingCallable performAction = this.performActionOfAnotherUser(facade);

		assertThatThrownBy(performAction)
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void testGivenSourcePlayerOfAnotherUser_whenPerformAction_thenNothingIsPerformed() {
		RecordingPlayerActionFacade facade = new RecordingPlayerActionFacade();
		ThrowingCallable performAction = this.performActionOfAnotherUser(facade);

		catchThrowable(performAction);

		assertThat(facade.getPerformedActions()).isEmpty();
	}

	// CON-16, CON-18
	@Test
	void testGivenEquipActionOnAPlayerOutsideTheGame_whenPerformAction_thenPlayerIsNotFound() {
		RecordingPlayerActionFacade facade = new RecordingPlayerActionFacade();
		Executable performAction = this.performEquipOnPlayerOutsideTheGame(facade);

		NotFoundException exception = assertThrows(NotFoundException.class, performAction);

		assertEquals("exception.player.not_found", exception.getCode().value());
	}

	@Test
	void testGivenEquipActionOnAPlayerOutsideTheGame_whenPerformAction_thenNothingIsPerformed() {
		RecordingPlayerActionFacade facade = new RecordingPlayerActionFacade();
		Executable performAction = this.performEquipOnPlayerOutsideTheGame(facade);

		assertThrows(NotFoundException.class, performAction);

		assertTrue(facade.getPerformedActions().isEmpty());
	}

	// docs/constitution.md, section 9: one writer at a time per game
	@Test
	void testGivenAction_whenPerformAction_thenItRunsWithTheGameLocked() {
		GameCode gameCode = this.registerGame();
		LockObservingFacade facade = new LockObservingFacade();
		PlayerUsecase playerUsecase = new PlayerUsecase(facade, this.gameRepository);
		ActionContextTemplate contextTemplate = this.createTemplate(ActionType.PASS_TURN, gameCode, USER_CODE);

		playerUsecase.performAction(this.createUser(USER_CODE), contextTemplate);

		assertEquals(List.of(true), facade.getLockedWhilePerforming());
	}

	// AI-17
	@Test
	void testGivenGameRemovedBeforeItsLock_whenPerformAction_thenThrowsNotFound() {
		this.gameRepository = new RemovedOnFindGameRepository();
		GameCode gameCode = this.registerGame();
		PlayerUsecase playerUsecase = new PlayerUsecase(new RecordingPlayerActionFacade(), this.gameRepository);
		ActionContextTemplate contextTemplate = this.createTemplate(ActionType.PASS_TURN, gameCode, USER_CODE);
		User user = this.createUser(USER_CODE);

		assertThrows(NotFoundException.class, () -> playerUsecase.performAction(user, contextTemplate));
	}

	@Test
	void testGivenUserOutsideTheGame_whenPerformAction_thenAccessIsDeniedWithWrongGameKey() {
		RecordingPlayerActionFacade facade = new RecordingPlayerActionFacade();
		ThrowingCallable performAction = this.performActionOfOutsider(facade);

		assertThatThrownBy(performAction)
				.isInstanceOfSatisfying(AccessDeniedException.class,
						exception -> assertThat(exception.getCode().value()).isEqualTo("exception.access_denied.wrong_game"));
	}

	@Test
	void testGivenUserOutsideTheGame_whenPerformAction_thenNothingIsPerformed() {
		RecordingPlayerActionFacade facade = new RecordingPlayerActionFacade();
		ThrowingCallable performAction = this.performActionOfOutsider(facade);

		catchThrowable(performAction);

		assertThat(facade.getPerformedActions()).isEmpty();
	}

	private GameCode registerGame() {
		Game game = new GameBuilder().withPlayers(new PlayerBuilder().withCode(USER_CODE).build()).build();
		this.gameRepository.save(game);
		return game.getCode();
	}

	private ThrowingCallable performActionOfOutsider(RecordingPlayerActionFacade facade) {
		Game game = new GameBuilder().withPlayers(new PlayerBuilder().withCode(OTHER_USER_CODE).build()).build();
		this.gameRepository.save(game);
		ActionContextTemplate contextTemplate = this.createTemplate(ActionType.PASS_TURN, game.getCode(), USER_CODE);
		PlayerUsecase playerUsecase = new PlayerUsecase(facade, this.gameRepository);
		User user = this.createUser(USER_CODE);
		return () -> playerUsecase.performAction(user, contextTemplate);
	}

	private Executable performEquipOnPlayerOutsideTheGame(RecordingPlayerActionFacade facade) {
		GameCode gameCode = this.registerGame();
		ActionContextTemplate contextTemplate = this.createTemplate(ActionType.EQUIP_ACTION, gameCode, USER_CODE);
		contextTemplate.setTargetPlayerCode(PlayerCode.from(UNKNOWN_PLAYER_CODE));
		PlayerUsecase playerUsecase = new PlayerUsecase(facade, this.gameRepository);
		User user = this.createUser(USER_CODE);
		return () -> playerUsecase.performAction(user, contextTemplate);
	}

	private ThrowingCallable performActionOfAnotherUser(RecordingPlayerActionFacade facade) {
		GameCode gameCode = this.registerGame();
		ActionContextTemplate contextTemplate = this.createTemplate(ActionType.PASS_TURN, gameCode, USER_CODE);
		User otherUser = this.createUser(OTHER_USER_CODE);
		PlayerUsecase playerUsecase = new PlayerUsecase(facade, this.gameRepository);
		return () -> playerUsecase.performAction(otherUser, contextTemplate);
	}

	private ActionContextTemplate createTemplate(ActionType type, GameCode gameCode, String sourcePlayerCode) {
		ActionContextTemplate contextTemplate = new ActionContextTemplate();
		contextTemplate.setType(type);
		contextTemplate.setGameCode(gameCode);
		contextTemplate.setSourcePlayerCode(PlayerCode.from(sourcePlayerCode));
		return contextTemplate;
	}

	private User createUser(String code) {
		return new User(code, "name", UserPlatform.WEB);
	}
}
