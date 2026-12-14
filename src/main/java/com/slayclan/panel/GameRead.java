package com.slayclan.panel;

import lombok.Value;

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

	/** False also on worlds such as Leagues, whose progress is not the main game's. */
	boolean carriesMainGameProgress()
	{
		return isOfANamedPlayer() && !GameProgress.UNKNOWN.equals(progress);
	}
}
