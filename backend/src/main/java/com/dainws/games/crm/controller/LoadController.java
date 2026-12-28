package com.dainws.games.crm.controller;

import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import com.dainws.games.crm.usecase.LoadUsecase;
import com.dainws.games.crm.usecase.dto.response.ResourceManifestDto;

public interface LoadController {

	@GetMapping("/game/{gameCode}/resources")
	ResourceManifestDto getResources(@PathVariable("gameCode") String gameCodeBase64UrlSafe);

	/** CON-39 */
	@GetMapping(path = LoadUsecase.IMAGE_PATH, produces = "image/webp")
	Resource getImage(@PathVariable("gameCode") String gameCodeBase64UrlSafe, @PathVariable("cardCode") long cardCode);

	@PostMapping("/game/{gameCode}/ready")
	void readyToStart(@PathVariable("gameCode") String gameCodeBase64UrlSafe);
}
