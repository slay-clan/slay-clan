package com.slayclan.buyin;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class CompletedTradeTest
{
	@Test
	public void aTradeIsShownAsWhoGaveHowMuchInShortGp()
	{
		assertEquals("Muse gave you 100m", new CompletedTrade("Muse", 100_000_000).summary());
	}

	@Test
	public void gpTheMemberGaveAwayIsShownAsWhoGotHowMuchInShortGp()
	{
		assertEquals("You gave Muse 100m", CompletedTrade.givenTo("Muse", 100_000_000).summary());
	}

	@Test
	public void aTradeThatTheShortFormWouldCutShortIsShownInFullGp()
	{
		assertEquals("Muse gave you 79,388,500", new CompletedTrade("Muse", 79_388_500).summary());
		assertEquals("You gave Muse 79,388,500", CompletedTrade.givenTo("Muse", 79_388_500).summary());
	}
}
