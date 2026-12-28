package com.dainws.games.crm.domain.core.exception;

public class DeckExceptionCode extends ExceptionCode {

	public static final ExceptionCode INVALID = new DeckExceptionCode("invalid");
	public static final ExceptionCode TOO_LARGE = new DeckExceptionCode("too_large");
	public static final ExceptionCode UPLOAD_IN_PROGRESS = new DeckExceptionCode("upload_in_progress");
	public static final ExceptionCode STORAGE_FULL = new DeckExceptionCode("storage_full");

	public DeckExceptionCode(String value) {
		super("deck." + value);
	}

}
