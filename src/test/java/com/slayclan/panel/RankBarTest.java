package com.slayclan.panel;

import java.util.Optional;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RankBarTest
{
	private static final String NEXT_RANK = "\"nextRank\":{\"name\":\"Legend\",\"points\":10000,\"pointsToGo\":193}";

	@Test
	public void theBarRunsFromTheCurrentRanksPointsToTheNextRanks()
	{
		RankBar bar = RankBar.of(withCurrentRankPoints("7500")).orElseThrow();

		assertEquals("Legend", bar.getNextRank());
		assertEquals((9807 - 7500) / 2500.0, bar.getFraction(), 0.0001);
		assertEquals("7,500 to 10,000, 193 to go", labels(bar));
	}

	@Test
	public void anOlderBotThatDoesNotSayWhereTheCurrentRankStartsGetsABarFromZeroWithThePointsBesideIt()
	{
		RankBar bar = RankBar.of(PanelJson.member()).orElseThrow();

		assertEquals(0.9807, bar.getFraction(), 0.0001);
		assertEquals("9,807", bar.getFrom());
		assertEquals("10,000", bar.getNeed());
	}

	@Test
	public void aCurrentRankWithoutPointsStartsTheBarAtZero()
	{
		RankBar bar = RankBar.of(withCurrentRankPoints("0")).orElseThrow();

		assertEquals(0.9807, bar.getFraction(), 0.0001);
		assertEquals("0", bar.getFrom());
	}

	@Test
	public void aMemberWhosePointsFellBelowTheirRankSeesAnEmptyBar()
	{
		MemberPanel panel = PanelJson.panel(PanelJson.MEMBER.replace("\"total\":9807", "\"total\":7000")
			.replace(NEXT_RANK, NEXT_RANK.replace("}", ",\"currentRankPoints\":7500}")));

		assertEquals(0.0, RankBar.of(panel).orElseThrow().getFraction(), 0);
	}

	@Test
	public void aCurrentRankThatWouldStartAtOrAboveTheNextRankIsIgnored()
	{
		RankBar bar = RankBar.of(withCurrentRankPoints("10000")).orElseThrow();

		assertEquals(0.9807, bar.getFraction(), 0.0001);
		assertEquals("9,807", bar.getFrom());
	}

	@Test
	public void theBarIsFullButNeverOverfullWhenThePointsPassedTheNextRank()
	{
		MemberPanel panel = PanelJson.panel(PanelJson.MEMBER.replace("\"total\":9807", "\"total\":12000")
			.replace("\"pointsToGo\":193", "\"pointsToGo\":0"));

		assertEquals(1.0, RankBar.of(panel).orElseThrow().getFraction(), 0);
	}

	@Test
	public void aStaffRankOrTheHighestRankHasNoBar()
	{
		MemberPanel panel = PanelJson.panel(PanelJson.MEMBER.replace(NEXT_RANK, "\"nextRank\":null"));

		assertEquals(Optional.empty(), RankBar.of(panel));
	}

	@Test
	public void aNextRankWithoutPointsHasNoBar()
	{
		MemberPanel panel = PanelJson.panel(PanelJson.MEMBER.replace("\"points\":10000", "\"points\":0"));

		assertFalse(RankBar.of(panel).isPresent());
	}

	@Test
	public void aMemberWhoReachedTheNextRanksPointsSeesAFullBarAndNoPointsToGo()
	{
		MemberPanel panel = PanelJson.panel(PanelJson.MEMBER.replace("\"total\":9807", "\"total\":11240")
			.replace("\"pointsToGo\":193", "\"pointsToGo\":0,\"currentRankPoints\":7500"));

		RankBar bar = RankBar.of(panel).orElseThrow();

		assertTrue(bar.isReady());
		assertEquals(1.0, bar.getFraction(), 0);
		assertEquals("7,500 to 10,000,  to go", labels(bar));
	}

	@Test
	public void aMemberStillClimbingIsNotReady()
	{
		assertFalse(RankBar.of(PanelJson.member()).orElseThrow().isReady());
	}

	private static String labels(RankBar bar)
	{
		return bar.getFrom() + " to " + bar.getNeed() + ", " + bar.getPointsToGo() + " to go";
	}

	private static MemberPanel withCurrentRankPoints(String points)
	{
		return PanelJson.panel(PanelJson.MEMBER.replace(NEXT_RANK, NEXT_RANK.replace("}", ",\"currentRankPoints\":" + points + "}")));
	}
}
