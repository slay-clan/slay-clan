package com.slayclan.buyin;

import com.slayclan.discord.PostKind;
import com.slayclan.discord.PostPayload;
import java.time.Instant;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class BuyInPostsTest
{
	private static final BuyInEvent SWEATFEST = new BuyInEvent("100", "Sweatfest");
	private static final Instant AT = Instant.parse("2026-12-03T12:00:00Z");

	@Test
	public void aBuyInNamesTheClanMemberTheGpTheEventAndThatItIsTheirBuyIn()
	{
		PostPayload post = post(BuyInChoice.Kind.BUY_IN);

		assertEquals(Map.of("Member", "Muse", "Gp", "100000000", "Event", "100", "Kind", "buy-in"), post.getFields());
	}

	@Test
	public void buyInsPassedOnAreSentAsPassedOn()
	{
		assertEquals("passed-on", post(BuyInChoice.Kind.PASSED_ON).getFields().get("Kind"));
	}

	@Test
	public void aBuyInReachesTheBotAsABuyInPost()
	{
		assertEquals(PostKind.BUY_IN.getName(), post(BuyInChoice.Kind.BUY_IN).getKind());
	}

	private static PostPayload post(BuyInChoice.Kind kind)
	{
		BuyInChoice choice = new BuyInChoice(SWEATFEST, kind, "Sweatfest");
		return BuyInPosts.payload("Xalchs", new CompletedTrade("Muse", 100_000_000), choice, AT);
	}
}
