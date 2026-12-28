package com.dainws.games.crm.usecase.deck.format;

import com.dainws.games.crm.domain.core.exception.DeckExceptionCode;
import com.dainws.games.crm.usecase.exception.UsecaseException;

/** The file does not follow the format (UPLOAD-3, CON-40). */
public class InvalidDeckException extends UsecaseException {

	private static final long serialVersionUID = 5904416637262815071L;

	private final transient DeckProblems problems;

	public InvalidDeckException(DeckProblems problems) {
		super(DeckExceptionCode.INVALID);
		this.problems = problems;
	}

	private InvalidDeckException(DeckProblems problems, Throwable cause) {
		super(DeckExceptionCode.INVALID, cause);
		this.problems = problems;
	}

	public DeckProblems getProblems() {
		return this.problems;
	}

	public static InvalidDeckException unreadable() {
		return new InvalidDeckException(DeckProblems.ofOnly(DeckProblemReason.UNREADABLE));
	}

	public static InvalidDeckException unreadable(Throwable cause) {
		return new InvalidDeckException(DeckProblems.ofOnly(DeckProblemReason.UNREADABLE), cause);
	}

	public static InvalidDeckException unknownVersion() {
		return new InvalidDeckException(DeckProblems.ofOnly(DeckProblemReason.UNKNOWN_VERSION));
	}
}
