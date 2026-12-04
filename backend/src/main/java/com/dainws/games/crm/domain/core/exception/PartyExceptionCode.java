package com.dainws.games.crm.domain.core.exception;

public class PartyExceptionCode extends ExceptionCode {

	public static final ExceptionCode LOCKED = new PartyExceptionCode("locked");
	public static final ExceptionCode IS_FULL = new PartyExceptionCode("is_full");
	public static final ExceptionCode DECK_WITHOUT_LEADER = new PartyExceptionCode("deck_without_leader");
	public static final ExceptionCode USER_NOT_IN_PARTY = new PartyExceptionCode("user_not_in_party");
	public static final ExceptionCode MAX_USERS_OUT_OF_RANGE = new PartyExceptionCode("max_users_out_of_range");
	public static final ExceptionCode NOT_ENOUGH_PLAYERS = new PartyExceptionCode("not_enough_players");
	public static final ExceptionCode CANNOT_KICK_OWNER = new PartyExceptionCode("cannot_kick_owner");
	public static final ExceptionCode AI_UNAVAILABLE = new PartyExceptionCode("ai_unavailable");

	public PartyExceptionCode(String value) {
		super("party." + value);
	}

}
