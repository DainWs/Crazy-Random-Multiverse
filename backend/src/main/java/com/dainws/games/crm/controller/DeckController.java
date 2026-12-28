package com.dainws.games.crm.controller;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.usecase.dto.ChangeDeckRequest;
import com.dainws.games.crm.usecase.dto.response.UploadedDeckDto;

public interface DeckController {

	/** It takes the request and not the file, which would be received before knowing whether the user can upload it. */
	@PostMapping(path = "/party/{partyCode}/deck", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	UploadedDeckDto uploadDeck(
		@PathVariable("partyCode") String partyCodeBase64UrlSafe,
		MultipartHttpServletRequest request
	) throws IOException, NotAllowedException;

	@PutMapping("/party/{partyCode}/deck")
	void changeDeck(
		@PathVariable("partyCode") String partyCodeBase64UrlSafe,
		@RequestBody ChangeDeckRequest request
	) throws NotAllowedException;
}
