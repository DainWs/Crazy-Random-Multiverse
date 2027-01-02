package com.dainws.games.crm.controller;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamSource;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import com.dainws.games.crm.domain.PartyCode;
import com.dainws.games.crm.domain.User;
import com.dainws.games.crm.domain.core.dealer.Deck;
import com.dainws.games.crm.domain.core.dealer.DeckCode;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.usecase.deck.DeckUsecase;
import com.dainws.games.crm.usecase.dto.ChangeDeckRequest;
import com.dainws.games.crm.usecase.dto.response.UploadedDeckDto;

@RestController
public class WebDeckController implements DeckController {

	private User userSession;
	private final DeckUsecase deckUsecase;

	public WebDeckController(DeckUsecase deckUsecase) {
		this.deckUsecase = deckUsecase;
	}

	@Override
	public UploadedDeckDto uploadDeck(String partyCodeBase64UrlSafe, MultipartHttpServletRequest request)
			throws IOException, NotAllowedException {
		PartyCode partyCode = PartyCode.fromBase64UrlSafe(partyCodeBase64UrlSafe);
		InputStreamSource source = () -> this.openDeck(request);

		Deck deck = this.deckUsecase.upload(this.userSession.clone(), partyCode, source);

		return this.toUploadedDeckDto(deck);
	}

	/** The first call is the one that receives the file. */
	private InputStream openDeck(MultipartHttpServletRequest request) throws IOException {
		String partName = "deck";

		MultipartFile file = request.getFile(partName);
		if (file == null) {
			throw new MultipartException("The request has no part named " + partName);
		}

		return file.getInputStream();
	}

	/** It carries the secret code, so it is only for the user who uploaded the deck (UPLOAD-5). */
	private UploadedDeckDto toUploadedDeckDto(Deck deck) {
		UploadedDeckDto dto = new UploadedDeckDto();
		dto.setCode(deck.getCode().text());
		dto.setName(deck.getName());
		dto.setCardCount(deck.getCardCount());
		return dto;
	}

	@Override
	public void changeDeck(String partyCodeBase64UrlSafe, ChangeDeckRequest request) throws NotAllowedException {
		PartyCode partyCode = PartyCode.fromBase64UrlSafe(partyCodeBase64UrlSafe);
		DeckCode deckCode = DeckCode.fromOptional(request.getDeckCode());

		this.deckUsecase.choose(this.userSession.clone(), partyCode, deckCode);
	}

	@Autowired
	public void setUserSession(User userSession) {
		this.userSession = userSession;
	}
}
