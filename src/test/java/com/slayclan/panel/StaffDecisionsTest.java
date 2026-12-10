package com.slayclan.panel;

import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class StaffDecisionsTest
{
	@Test
	public void anApprovedPostShowsThePointsItGave()
	{
		assertEquals(List.of(new StaffDecisions.Line("Clan Raid (Repeatable)", "+10", true)),
			StaffDecisions.of(decisions("[{\"kind\":\"task\",\"title\":\"Clan Raid (Repeatable)\",\"approved\":true,\"points\":10}]")));
	}

	@Test
	public void aShareOfASplitDropShowsItsPointsWithTheirDecimals()
	{
		assertEquals("+2.5", StaffDecisions.of(decisions("[{\"kind\":\"drop\",\"title\":\"Zenyte shard\",\"approved\":true,\"points\":2.5}]"))
			.get(0).getOutcome());
	}

	@Test
	public void aShareEndingInHalfAHundredthShowsRoundedUp()
	{
		assertEquals("+2.13", StaffDecisions.of(decisions("[{\"kind\":\"drop\",\"title\":\"Zenyte shard\",\"approved\":true,\"points\":2.125}]"))
			.get(0).getOutcome());
	}

	@Test
	public void anApprovedPostThatGaveNoPointsSaysApproved()
	{
		assertEquals("approved", StaffDecisions.of(decisions("[{\"kind\":\"pb\",\"title\":\"Zulrah 0:58\",\"approved\":true,\"points\":0}]"))
			.get(0).getOutcome());
	}

	@Test
	public void anApprovedDropThatGaveNoPointsStillShowsItsPointsLikeEveryOtherRow()
	{
		assertEquals("+0", StaffDecisions.of(decisions("[{\"kind\":\"drop\",\"title\":\"Cowhide\",\"approved\":true,\"points\":0}]"))
			.get(0).getOutcome());
	}

	@Test
	public void aRejectedPostSaysRejected()
	{
		assertEquals(List.of(new StaffDecisions.Line("New Pet New Boss (Social)", "rejected", false)),
			StaffDecisions.of(decisions("[{\"kind\":\"task\",\"title\":\"New Pet New Boss (Social)\",\"approved\":false,\"points\":0}]")));
	}

	@Test
	public void dropsAndPersonalBestsAreNamedLikeTheWaitingPosts()
	{
		List<StaffDecisions.Line> lines = StaffDecisions.of(decisions("[{\"kind\":\"drop\",\"title\":\"Dragon warhammer\",\"approved\":true,\"points\":15},"
			+ "{\"kind\":\"pb\",\"title\":\"Vardorvis 1:02\",\"approved\":true,\"points\":25}]"));

		assertEquals("Drop · Dragon warhammer", lines.get(0).getLabel());
		assertEquals("PB · Vardorvis 1:02", lines.get(1).getLabel());
	}

	@Test
	public void pointsStaffTookAwayShowAsAMinus()
	{
		assertEquals(List.of(new StaffDecisions.Line("Drop · Points Removal", "-50", false)),
			StaffDecisions.of(decisions("[{\"kind\":\"drop\",\"title\":\"Points Removal\",\"approved\":true,\"points\":-50}]")));
	}

	@Test
	public void aBotThatSendsNoDecisionsGivesNoListRatherThanAnEmptyOne()
	{
		assertNull(StaffDecisions.sentBy(PanelJson.member()));
	}

	@Test
	public void aBotThatSendsAnEmptyListGivesAnEmptyList()
	{
		assertEquals(List.of(), StaffDecisions.of(decisions("[]")));
	}

	private static List<MemberPanel.RecentDecision> decisions(String json)
	{
		return PanelJson.withRecentDecisions(json).getRecentDecisions();
	}
}
