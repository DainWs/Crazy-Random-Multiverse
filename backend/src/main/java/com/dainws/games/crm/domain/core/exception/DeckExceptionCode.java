package com.dainws.games.crm.domain.core.exception;

public class DeckExceptionCode extends ExceptionCode {

	public static final ExceptionCode INVALID = new DeckExceptionCode("invalid");
	public static final ExceptionCode TOO_LARGE = new DeckExceptionCode("too_large");

	public DeckExceptionCode(String value) {
		super("deck." + value);
	}

}
