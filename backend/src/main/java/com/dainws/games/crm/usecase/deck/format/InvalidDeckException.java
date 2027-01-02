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
		DeckProblems problems = new DeckProblems();
		problems.addOfFile(DeckProblemReason.UNREADABLE);
		return new InvalidDeckException(problems);
	}

	public static InvalidDeckException unreadable(Throwable cause) {
		DeckProblems problems = new DeckProblems();
		problems.addOfFile(DeckProblemReason.UNREADABLE);
		return new InvalidDeckException(problems, cause);
	}

	public static InvalidDeckException unknownVersion() {
		DeckProblems problems = new DeckProblems();
		problems.addOfFile(DeckProblemReason.UNKNOWN_VERSION);
		return new InvalidDeckException(problems);
	}
}
