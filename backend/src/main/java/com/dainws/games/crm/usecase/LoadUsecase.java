package com.dainws.games.crm.usecase;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.exception.NotFoundException;
import com.dainws.games.crm.domain.core.player.PlayerCode;
import com.dainws.games.crm.domain.repositories.GameRepository;
import com.dainws.games.crm.domain.resources.CardResource;
import com.dainws.games.crm.domain.resources.FixedResource;
import com.dainws.games.crm.domain.resources.Manifest;
import com.dainws.games.crm.usecase.deck.DeckStorage;
import com.dainws.games.crm.usecase.exception.AccessDeniedException;

@Component
public class LoadUsecase {

	@Value("${crm.resources.url-prefix}")
	private String resourcesUrlPrefix;

	private GameRepository gameRepository;
	private DeckStorage deckStorage;

	public LoadUsecase(GameRepository gameRepository, DeckStorage deckStorage) {
		this.gameRepository = gameRepository;
		this.deckStorage = deckStorage;
	}

	public Manifest getManifest(GameCode gameCode, PlayerCode playerCode) {
		Game game = this.findGameFollowedBy(playerCode, gameCode);

		Manifest manifest = new Manifest(this.resourcesUrlPrefix);
		for (FixedResource fixedResource : FixedResource.values()) {
			manifest.addFixed(fixedResource);
		}
		if (game.getDeck().isUploaded()) {
			this.addUploadedCards(manifest, game);
		} else {
			this.addServerCards(manifest, game);
		}
		return manifest;
	}

	private void addServerCards(Manifest manifest, Game game) {
		for (Card card : game.getDeck().findAll()) {
			manifest.addCard(CardResource.from(card));
		}
	}

	// CON-39
	private void addUploadedCards(Manifest manifest, Game game) {
		String imageUrlFormat = "/game/%s/resources/images/%s";
		String gameCode = game.getCode().toBase64UrlSafe();

		for (Card card : game.getDeck().findAll()) {
			String url = imageUrlFormat.formatted(gameCode, card.getCode().codeText());
			manifest.addUploadedCard(CardResource.from(card), url);
		}
	}

	/** CON-39: an image of the uploaded deck of a game, which is only for its players (UPLOAD-8). */
	public Path getImage(GameCode gameCode, PlayerCode playerCode, long cardCode) {
		Game game = this.findGameFollowedBy(playerCode, gameCode);

		return this.deckStorage.findImage(game.getDeck().getCode(), cardCode) //
				.orElseThrow(NotFoundException::cardNotFound);
	}

	private Game findGameFollowedBy(PlayerCode playerCode, GameCode gameCode) {
		Game game = this.gameRepository.find(gameCode);
		if (!game.isFollowedBy(playerCode)) {
			throw AccessDeniedException.wrongGame();
		}

		return game;
	}

	public void setResourcesUrlPrefix(String resourcesUrlPrefix) {
		this.resourcesUrlPrefix = resourcesUrlPrefix;
	}
}
