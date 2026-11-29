package com.dainws.games.crm.services.exception;

import com.dainws.games.crm.domain.core.exception.ExceptionCode;

public class UserException extends UsecaseException {

	private static final long serialVersionUID = 7114903852266071538L;

	public UserException(String messageId) {
		this(new ExceptionCode("user." + messageId));
	}

	public UserException(ExceptionCode code) {
		super(code);
	}

	public static UserException inParty() {
		return new UserException("in_party");
	}
}
