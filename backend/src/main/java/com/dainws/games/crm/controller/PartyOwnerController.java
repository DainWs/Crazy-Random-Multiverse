package com.dainws.games.crm.controller;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.usecase.dto.UpdatePartyRequest;

import jakarta.validation.Valid;

public interface PartyOwnerController {

	@PutMapping("/party/{partyCode}")
	void updateParty(
		@PathVariable("partyCode") String partyCodeBase64UrlSafe,
		@Valid @RequestBody UpdatePartyRequest request
	) throws NotAllowedException;

	@PostMapping("/party/{partyCode}/kick/{userCode}")
	void kickoutUser(
		@PathVariable("partyCode") String partyCodeBase64UrlSafe,
		@PathVariable("userCode") String userCodeBase64UrlSafe
	);

	@PostMapping("/party/{partyCode}/ai")
	void addAi(@PathVariable("partyCode") String partyCodeBase64UrlSafe) throws NotAllowedException;

	@PostMapping("/party/{partyCode}/start")
	void startPartyGame(@PathVariable("partyCode") String partyCodeBase64UrlSafe);
}
