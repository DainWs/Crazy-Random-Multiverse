package com.dainws.games.crm.usecase.exception;

import com.dainws.games.crm.domain.core.exception.DeckExceptionCode;
import com.dainws.games.crm.domain.core.exception.ExceptionCode;

public class DeckException extends UsecaseException {

	private static final long serialVersionUID = 2718310442967105523L;

	public DeckException(ExceptionCode code) {
		super(code);
	}

	public static DeckException tooLarge() {
		return new DeckException(DeckExceptionCode.TOO_LARGE);
	}

	public static DeckException uploadInProgress() {
		return new DeckException(DeckExceptionCode.UPLOAD_IN_PROGRESS);
	}

	public static DeckException storageFull() {
		return new DeckException(DeckExceptionCode.STORAGE_FULL);
	}
}
