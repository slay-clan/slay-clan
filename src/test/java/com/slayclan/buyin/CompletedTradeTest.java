package com.slayclan.buyin;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class CompletedTradeTest
{
	@Test
	public void aTradeIsShownAsWhoGaveHowMuchInShortGp()
	{
		assertEquals("Muse gave you 100m", new CompletedTrade("Muse", 100_000_000).gaveYou());
	}
}
