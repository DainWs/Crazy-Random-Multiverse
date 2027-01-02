package com.dainws.games.crm.controller;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import com.dainws.games.crm.domain.core.exception.DeckExceptionCode;
import com.dainws.games.crm.domain.core.exception.ExceptionCode;
import com.dainws.games.crm.domain.core.exception.GameRuntimeException;
import com.dainws.games.crm.domain.core.exception.InvalidCodeException;
import com.dainws.games.crm.domain.core.exception.NotAllowedException;
import com.dainws.games.crm.usecase.deck.format.DeckProblem;
import com.dainws.games.crm.usecase.deck.format.DeckProblems;
import com.dainws.games.crm.usecase.deck.format.InvalidDeckException;
import com.dainws.games.crm.usecase.dto.response.DeckProblemDto;
import com.dainws.games.crm.usecase.dto.response.ExceptionCodeDto;
import com.dainws.games.crm.usecase.dto.response.InvalidDeckDto;
import com.dainws.games.crm.usecase.exception.UsecaseException;

@RestControllerAdvice
public class RestExceptionAdvice {

	private final Logger logger;

	public RestExceptionAdvice() {
		this.logger = LoggerFactory.getLogger(getClass());
	}

	@ExceptionHandler(UsecaseException.class)
	public ResponseEntity<ExceptionCodeDto> onUsecaseException(UsecaseException exception) {
		return this.badRequest(exception.getCode());
	}

	/** CON-40 */
	@ExceptionHandler(InvalidDeckException.class)
	public ResponseEntity<InvalidDeckDto> onInvalidDeck(InvalidDeckException exception) {
		this.logger.debug("Rejecting a deck with {} problems", exception.getProblems().getCount());

		DeckProblems problems = exception.getProblems();
		List<DeckProblemDto> problemDtos = new ArrayList<>();
		for (DeckProblem problem : problems.getList()) {
			DeckProblemDto dto = new DeckProblemDto();
			dto.setReason(problem.getReason().getKey());
			problem.getCardCode().ifPresent(dto::setCardCode);
			problem.getCardName().ifPresent(dto::setCardName);
			problemDtos.add(dto);
		}

		InvalidDeckDto dto = new InvalidDeckDto();
		dto.setKey(exception.getCodeValue());
		dto.setProblems(problemDtos);
		dto.setProblemCount(problems.getCount());
		return ResponseEntity.badRequest().body(dto);
	}

	/** FORMAT-2 */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ExceptionCodeDto> onTooLargeDeck(MaxUploadSizeExceededException exception) {
		return this.badRequest(DeckExceptionCode.TOO_LARGE);
	}

	@ExceptionHandler(GameRuntimeException.class)
	public ResponseEntity<ExceptionCodeDto> onGameRuntimeException(GameRuntimeException exception) {
		return this.badRequest(exception.getCode());
	}

	@ExceptionHandler(InvalidCodeException.class)
	public ResponseEntity<ExceptionCodeDto> onInvalidCode(InvalidCodeException exception) {
		this.logger.debug("Request carries an invalid code: {}", exception.getMessage());
		return ResponseEntity.badRequest() //
				.body(new ExceptionCodeDto("exception.request.malformed"));
	}

	@ExceptionHandler(NotAllowedException.class)
	public ResponseEntity<ExceptionCodeDto> onNotAllowedException(NotAllowedException exception) {
		return this.badRequest(exception.getCode());
	}

	@ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentNotValidException.class,
			MethodArgumentTypeMismatchException.class, MultipartException.class })
	public ResponseEntity<ExceptionCodeDto> onUnreadableRequest(Exception exception) {
		this.logger.debug("Request cannot be read: {}", exception.getMessage());
		return ResponseEntity.badRequest() //
				.body(new ExceptionCodeDto("exception.request.malformed"));
	}

	private ResponseEntity<ExceptionCodeDto> badRequest(ExceptionCode exceptionCode) {
		this.logger.debug("Rejecting request with {}", exceptionCode);
		return ResponseEntity.badRequest() //
				.body(new ExceptionCodeDto(exceptionCode.value()));
	}
}
