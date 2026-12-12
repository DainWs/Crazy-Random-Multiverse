package com.dainws.games.crm.usecase.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.core.board.Coordinate;
import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.player.PlayerCode;

class AiNotationTest {

	AiNotation notation;

	@BeforeEach
	void beforeEach() {
		this.notation = new AiNotation();
	}

	// AI-9
	@Test
	void testGivenCoordinate_whenEncodeSlot_thenItIsRowDashColumn() {
		assertEquals("2-1", this.notation.encodeSlot(new Coordinate(2, 1)));
	}

	// AI-9
	@Test
	void testGivenCardOfAnotherPlayer_whenEncodeTarget_thenItIsPlayerAtSlot() {
		String target = this.notation.encodeTarget(PlayerCode.from("rival-1"), new Coordinate(1, 0));

		assertEquals("rival-1@1-0", target);
	}

	// AI-9
	@Test
	void testGivenTargetsOfTwoRivals_whenEncodeTargets_thenThereIsOneForEachCard() {
		Map<PlayerCode, List<Coordinate>> targets = new LinkedHashMap<>();
		targets.put(PlayerCode.from("rival-1"), List.of(new Coordinate(1, 0), new Coordinate(1, 1)));
		targets.put(PlayerCode.from("rival-2"), List.of(new Coordinate(0, 0)));

		List<String> encodedTargets = this.notation.encodeTargets(targets);

		assertEquals(List.of("rival-1@1-0", "rival-1@1-1", "rival-2@0-0"), encodedTargets);
	}

	// AI-9, CON-26
	@Test
	void testGivenCardCode_whenEncodeCard_thenItIsTypeColonCode() {
		assertEquals("WARRIOR:5", this.notation.encodeCard(new CardCode(5, CardType.WARRIOR)));
	}

	// AI-9
	@Test
	void testGivenEncodedSlot_whenDecodeSlot_thenItIsTheSameCoordinate() {
		Coordinate coordinate = new Coordinate(2, 1);

		assertEquals(coordinate, this.notation.decodeSlot(this.notation.encodeSlot(coordinate)));
	}

	// AI-9
	@Test
	void testGivenEncodedTarget_whenDecode_thenItIsTheSamePlayerAndCoordinate() {
		PlayerCode playerCode = PlayerCode.from("user-with-dashes-1");
		Coordinate coordinate = new Coordinate(1, 2);
		String target = this.notation.encodeTarget(playerCode, coordinate);

		assertEquals(playerCode, this.notation.decodeTargetPlayer(target));
		assertEquals(coordinate, this.notation.decodeTargetSlot(target));
	}

	// AI-9
	@Test
	void testGivenEncodedCard_whenDecodeCard_thenItIsTheSameCardCode() {
		CardCode cardCode = new CardCode(2, CardType.EQUIPMENT);

		assertEquals(cardCode, this.notation.decodeCard(this.notation.encodeCard(cardCode)));
	}
}
