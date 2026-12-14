package com.slayclan.notsent;

import java.util.List;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class PostingBlockTest
{
	private static final String NO_TOKEN = "clan token not set";

	@Test
	public void withEverySettingFineAndAMainGameWorldNothingBlocks()
	{
		assertEquals(PostingBlock.NONE, PostingBlock.of(List.of(), false));
	}

	@Test
	public void onASeasonalWorldWithEverySettingFineOnlyTheWorldTypeBlocks()
	{
		assertEquals(PostingBlock.WORLD_TYPE_ONLY, PostingBlock.of(List.of(PostingBlock.NOT_ON_A_MAIN_GAME_WORLD), false));
	}

	@Test
	public void aMissingClanTokenOnASeasonalWorldCountsAsTheMembersSetup()
	{
		assertEquals(PostingBlock.SETUP, PostingBlock.of(List.of(NO_TOKEN, PostingBlock.NOT_ON_A_MAIN_GAME_WORLD), false));
	}

	@Test
	public void beingOutsideTheClanOnASeasonalWorldCountsAsTheMembersSetup()
	{
		assertEquals(PostingBlock.SETUP, PostingBlock.of(List.of(PostingBlock.NOT_ON_A_MAIN_GAME_WORLD), true));
	}
}
