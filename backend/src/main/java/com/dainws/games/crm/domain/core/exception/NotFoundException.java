package com.dainws.games.crm.domain.core.exception;

public class NotFoundException extends GameRuntimeException {

	private static final long serialVersionUID = 1392950877789673225L;

	public NotFoundException(String whatNotFound) {
		super(new ExceptionCode(whatNotFound+".not_found"));
	}
	
	public static NotFoundException gameNotFound() {
		return new NotFoundException("game");
	}
	
	public static NotFoundException playerNotFound() {
		return new NotFoundException("player");
	}
	
	public static NotFoundException cardNotFound() {
		return new NotFoundException("card");
	}
	
	/** UPLOAD-7 */
	public static NotFoundException deckNotFound() {
		return new NotFoundException("deck");
	}

	public static NotFoundException zoneNotFound() {
		return new NotFoundException("zone");
	}

	public static NotFoundException partyNotFound() {
		return new NotFoundException("party");
	}

	public static NotFoundException userNotFound() {
		return new NotFoundException("user");
	}

	public static NotFoundException gameModeNotFound() {
		return new NotFoundException("game_mode");
	}
}
