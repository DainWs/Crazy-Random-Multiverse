package com.dainws.games.crm.domain.core.exception;

public class UserExceptionCode extends ExceptionCode {

	public static final ExceptionCode INVALID_USERNAME = new UserExceptionCode("invalid_username");

	public UserExceptionCode(String value) {
		super("user." + value);
	}

}
