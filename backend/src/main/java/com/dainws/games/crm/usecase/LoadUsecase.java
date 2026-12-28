package com.dainws.games.crm.usecase;

import java.net.URI;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriTemplate;

import com.dainws.games.crm.domain.core.Game;
import com.dainws.games.crm.domain.core.GameCode;
import com.dainws.games.crm.domain.core.card.Card;
import com.dainws.games.crm.domain.core.dealer.Deck;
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

	/** The path of an image of an uploaded deck, which the manifest writes and LoadController answers (CON-39). */
	public static final String IMAGE_PATH = "/game/{gameCode}/resources/images/{cardCode}";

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

		Deck deck = game.getDeck();
		if (deck.isUploaded()) {
			this.addUploadedCards(manifest, game);
		} else {
			this.addServerCards(manifest, deck);
		}
		return manifest;
	}

	private void addServerCards(Manifest manifest, Deck deck) {
		for (Card card : deck.findAll()) {
			manifest.addCard(CardResource.from(card));
		}
	}

	// CON-39
	private void addUploadedCards(Manifest manifest, Game game) {
		UriTemplate imagePath = new UriTemplate(IMAGE_PATH);
		String gameCode = game.getCode().toBase64UrlSafe();

		for (Card card : game.getDeck().findAll()) {
			URI url = imagePath.expand(gameCode, card.getCode().codeText());
			manifest.addUploadedCard(CardResource.from(card), url.toString());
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
