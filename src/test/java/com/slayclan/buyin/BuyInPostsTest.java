package com.slayclan.buyin;

import com.slayclan.activity.Account;
import com.slayclan.discord.PostKind;
import com.slayclan.discord.PostPayload;
import java.time.Instant;
import java.util.Map;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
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
	public void aPayoutNamesTheClanMemberWhoGotTheGpAndIsSentAsAPayoutOnTheBuyInPost()
	{
		BuyInChoice choice = new BuyInChoice(SWEATFEST, BuyInChoice.Kind.PAYOUT, "Sweatfest");
		UnansweredTrade paidOut = new UnansweredTrade(new BuyInTrade(CompletedTrade.givenTo("Muse", 135_000_000), false, new Account("Xalchs", 7L)), AT);

		PostPayload post = BuyInPosts.payload(paidOut, choice);

		assertEquals(Map.of("Member", "Muse", "Gp", "135000000", "Event", "100", "Kind", "payout"), post.getFields());
		assertEquals(PostKind.BUY_IN.getName(), post.getKind());
	}

	@Test
	public void aBuyInReachesTheBotAsABuyInPost()
	{
		assertEquals(PostKind.BUY_IN.getName(), post(BuyInChoice.Kind.BUY_IN).getKind());
	}

	private static PostPayload post(BuyInChoice.Kind kind)
	{
		BuyInChoice choice = new BuyInChoice(SWEATFEST, kind, "Sweatfest");
		return BuyInPosts.payload(tradeAt(AT), choice);
	}

	private static UnansweredTrade tradeAt(Instant at)
	{
		return new UnansweredTrade(new BuyInTrade(new CompletedTrade("Muse", 100_000_000), false, new Account("Xalchs", 7L)), at);
	}

	@Test
	public void aBuyInSaysWhenTheTradeWasMade()
	{
		assertEquals("2026-12-03T12:00:00Z", post(BuyInChoice.Kind.BUY_IN).getAt());
	}

	@Test
	public void aSecondAnswerToTheSameTradeIsRecognisedByTheBotAsTheSameBuyIn()
	{
		assertEquals(post(BuyInChoice.Kind.BUY_IN).getNonce(), post(BuyInChoice.Kind.PASSED_ON).getNonce());
	}

	@Test
	public void twoTradesOfTheSameAmountWithTheSameMemberAreTwoBuyIns()
	{
		BuyInChoice choice = new BuyInChoice(SWEATFEST, BuyInChoice.Kind.BUY_IN, "Sweatfest");

		assertNotEquals(post(BuyInChoice.Kind.BUY_IN).getNonce(), BuyInPosts.payload(tradeAt(AT.plusSeconds(30)), choice).getNonce());
	}

	@Test
	public void theIdOfABuyInIsSixteenHexCharactersLikeEveryPost()
	{
		assertEquals(true, post(BuyInChoice.Kind.BUY_IN).getNonce().matches("[0-9a-f]{16}"));
	}
}
