package com.dainws.games.crm.usecase.dto;

import java.util.List;

import com.dainws.games.crm.domain.core.dealer.UploadedDeck;
import com.dainws.games.crm.usecase.deck.format.DeckProblem;
import com.dainws.games.crm.usecase.deck.format.DeckProblems;
import com.dainws.games.crm.usecase.deck.format.InvalidDeckException;
import com.dainws.games.crm.usecase.dto.response.DeckProblemDto;
import com.dainws.games.crm.usecase.dto.response.InvalidDeckDto;
import com.dainws.games.crm.usecase.dto.response.PartyDeckDto;
import com.dainws.games.crm.usecase.dto.response.UploadedDeckDto;

public class DeckMapper {

	private DeckMapper() {
	}

	/** It carries the secret code, so it is only for the user who uploaded the deck (UPLOAD-5). */
	public static UploadedDeckDto toUploadedDeckDto(UploadedDeck deck) {
		UploadedDeckDto dto = new UploadedDeckDto();
		dto.setCode(deck.getCode().text());
		dto.setName(deck.getName());
		dto.setCardCount(deck.getCardCount());
		return dto;
	}

	public static PartyDeckDto toPartyDeckDto(UploadedDeck deck) {
		PartyDeckDto dto = new PartyDeckDto();
		dto.setName(deck.getName());
		dto.setCardCount(deck.getCardCount());
		return dto;
	}

	public static InvalidDeckDto toInvalidDeckDto(InvalidDeckException exception) {
		DeckProblems problems = exception.getProblems();
		List<DeckProblemDto> problemDtos = problems.getFirst().stream() //
				.map(DeckMapper::toDeckProblemDto) //
				.toList();

		InvalidDeckDto dto = new InvalidDeckDto();
		dto.setKey(exception.getCodeValue());
		dto.setProblems(problemDtos);
		dto.setProblemCount(problems.getCount());
		return dto;
	}

	private static DeckProblemDto toDeckProblemDto(DeckProblem problem) {
		DeckProblemDto dto = new DeckProblemDto();
		dto.setReason(problem.getReason().getKey());
		problem.getCardCode().ifPresent(dto::setCardCode);
		problem.getCardName().ifPresent(dto::setCardName);
		return dto;
	}
}
