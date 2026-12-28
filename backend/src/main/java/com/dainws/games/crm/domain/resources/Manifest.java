package com.dainws.games.crm.domain.resources;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Manifest {

	private final String urlPrefix;
	private final List<GameResource> fixed;
	private final List<GameResource> dynamic;

	public Manifest(String urlPrefix) {
		this.urlPrefix = Objects.requireNonNull(urlPrefix);
		this.fixed = new ArrayList<>();
		this.dynamic = new ArrayList<>();
	}

	public void addFixed(FixedResource resource) {
		String key = resource.getKey();
		ResourceType type = resource.getType();
		String url = this.urlPrefix + resource.getPath();

		this.fixed.add(new GameResource(key, type, url));
	}

	/** A card only has an image, which is not under the prefix of the fixed resources (CON-31, CON-39). */
	public void addCard(CardResource card, String url) {
		this.dynamic.add(new GameResource(card.getKey(), ResourceType.IMAGE, url));
	}

	public List<GameResource> getFixedResources() {
		return List.copyOf(this.fixed);
	}

	public List<GameResource> getDynamicResources() {
		return List.copyOf(this.dynamic);
	}
}
