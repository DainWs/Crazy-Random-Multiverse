package com.dainws.games.crm.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.dainws.games.crm.usecase.dto.ActionDto;
import com.dainws.games.crm.usecase.dto.response.ExceptionCodeDto;

import jakarta.validation.Valid;

public interface PlayerController {

	@PostMapping(value = "/game/{gameCode}/action",
			consumes = MediaType.APPLICATION_JSON_VALUE
	)
	public ResponseEntity<ExceptionCodeDto> dispatchAction(
			@PathVariable("gameCode") String gameCodeBase64UrlSafe,
			@Valid @RequestBody ActionDto actionDto
	);

}
