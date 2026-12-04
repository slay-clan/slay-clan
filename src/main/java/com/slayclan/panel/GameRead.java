package com.slayclan.panel;

import lombok.Value;

/** What one look at the game gave: who is logged in and how far their account is. */
@Value
class GameRead
{
	private static final long NO_ACCOUNT = -1;
	static final GameRead WITHOUT_A_PLAYER = new GameRead(null, NO_ACCOUNT, GameProgress.UNKNOWN);

	/** Null when the game had no named player yet, as right after login. */
	String playerName;
	long accountHash;
	GameProgress progress;

	boolean isOfANamedPlayer()
	{
		return playerName != null;
	}
}
