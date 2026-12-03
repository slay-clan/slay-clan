package com.slayclan.notsent;

import java.util.List;

public enum PostingBlock
{
	NONE,
	/** Every setting is fine but the world is seasonal, Deadman or another world apart from the main game. */
	WORLD_TYPE_ONLY,
	/** The member's own setup or clan membership, which the chat already asks to fix at login. */
	SETUP;

	public static final String NOT_ON_A_MAIN_GAME_WORLD = "not on a main game world";

	/** @param settingBlockers what the plugin's settings and the world type block, as the posting log names them */
	public static PostingBlock of(List<String> settingBlockers, boolean clanSideBlocked)
	{
		if (setupBlocks(settingBlockers, clanSideBlocked))
		{
			return SETUP;
		}
		return settingBlockers.contains(NOT_ON_A_MAIN_GAME_WORLD) ? WORLD_TYPE_ONLY : NONE;
	}

	private static boolean setupBlocks(List<String> settingBlockers, boolean clanSideBlocked)
	{
		return clanSideBlocked || settingBlockers.stream().anyMatch(blocker -> !NOT_ON_A_MAIN_GAME_WORLD.equals(blocker));
	}
}
