package com.dainws.games.crm.domain.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.dainws.games.crm.domain.core.card.CardCode;
import com.dainws.games.crm.domain.core.card.CardType;
import com.dainws.games.crm.domain.core.card.WarriorRarity;

class ManifestTest {

	private static final String URL_PREFIX = "/resources/";

	Manifest manifest;

	@BeforeEach
	void beforeEach() {
		this.manifest = new Manifest(URL_PREFIX);
	}

	@Test
	void testGivenFixedResource_whenAddFixed_thenItIsAnImageWithUrlRelativeToTheServer() {
		this.manifest.addFixed(FixedResource.ICON_HEALTH);

		assertEquals(List.of(new GameResource("icon.health", ResourceType.IMAGE, "/resources/icons/health.png")),
				this.manifest.getFixedResources());
	}

	@Test
	void testGivenFixedResource_whenAddFixed_thenDynamicStaysEmpty() {
		this.manifest.addFixed(FixedResource.ICON_HEALTH);

		assertTrue(this.manifest.getDynamicResources().isEmpty());
	}

	// CON-31, CON-39
	@Test
	void testGivenWarrior_whenAddCard_thenDynamicOnlyListsItsImage() {
		CardResource warrior = new CardResource(new CardCode(4, CardType.WARRIOR));
		warrior.setRarity(WarriorRarity.RARE);

		this.manifest.addCard(warrior, "/game/code/resources/images/4");

		assertEquals(List.of(new GameResource("warrior.rare.4", ResourceType.IMAGE, "/game/code/resources/images/4")),
				this.manifest.getDynamicResources());
	}

	@Test
	void testGivenManifest_whenAddAfterReadingFixed_thenTheReadListDoesNotChange() {
		List<GameResource> fixed = this.manifest.getFixedResources();

		this.manifest.addFixed(FixedResource.ICON_HEALTH);

		assertFalse(fixed.contains(new GameResource("icon.health", ResourceType.IMAGE, "/resources/icons/health.png")));
	}

	@Test
	void testGivenManifest_whenModifyTheReadDynamic_thenThrowUnsupported() {
		List<GameResource> dynamic = this.manifest.getDynamicResources();
		GameResource resource = new GameResource("key", ResourceType.IMAGE, "url");

		assertThrows(UnsupportedOperationException.class, () -> dynamic.add(resource));
	}
}
