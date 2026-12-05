package com.slayclan.panel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BiggestDropViewTest
{
	private static final String WHOLE_DROP = "{\"item\":\"Dragon warhammer\",\"value\":45000000,\"share\":45000000,\"date\":\"2026-11-28\"}";
	private static final String SPLIT_DROP = "{\"item\":\"Twisted bow\",\"value\":1100000000,\"share\":275000000,\"date\":\"2026-11-28\"}";
	private static final String RAID_DROP = "{\"item\":\"Tumeken's shadow\",\"value\":1500000000,\"share\":500000000,\"date\":\"2026-11-18\",\"source\":\"Tombs of Amascut\"}";

	@Test
	public void aDropTheMemberKeptWholeShowsItsItemItsValueAndItsDate()
	{
		BiggestDropView view = BiggestDropView.of(PanelJson.withBiggestDrop(WHOLE_DROP));

		assertEquals("Dragon warhammer", view.getItem());
		assertEquals("45m", view.getValue());
		assertEquals("28 Nov", view.getDate());
	}

	@Test
	public void aSplitDropShowsTheWholeValueAndTheMembersOwnShare()
	{
		assertEquals("1.1b, your share 275m", BiggestDropView.of(PanelJson.withBiggestDrop(SPLIT_DROP)).getValue());
	}

	@Test
	public void theShareIsLeftOutWhenItEqualsTheWholeValue()
	{
		assertFalse(BiggestDropView.of(PanelJson.withBiggestDrop(WHOLE_DROP)).getValue().contains("share"));
	}

	@Test
	public void aDropFromABossOrActivityNamesItBesideTheDate()
	{
		BiggestDropView view = BiggestDropView.of(PanelJson.withBiggestDrop(RAID_DROP));

		assertEquals("Tombs of Amascut", view.getSource());
		assertEquals("18 Nov", view.getDate());
	}

	@Test
	public void aDropSavedWithoutItsBossNamesNoBoss()
	{
		String unknownSource = RAID_DROP.replace("Tombs of Amascut", "  ");

		assertEquals("", BiggestDropView.of(PanelJson.withBiggestDrop(unknownSource)).getSource());
	}

	@Test
	public void aBotTooOldToSendTheBossNamesNoBoss()
	{
		assertEquals("", BiggestDropView.of(PanelJson.withBiggestDrop(SPLIT_DROP)).getSource());
	}

	@Test
	public void withNoApprovedDropTheViewIsEmpty()
	{
		BiggestDropView view = BiggestDropView.of(PanelJson.withBiggestDrop("null"));

		assertTrue(view.isEmpty());
	}

	@Test
	public void aBotThatDoesNotSendTheDropGivesNoViewRatherThanAnEmptyOne()
	{
		assertNull(BiggestDropView.of(PanelJson.member()));
	}

	@Test
	public void aDateTheBotSendsInAnUnexpectedShapeIsShownAsItCame()
	{
		String odd = SPLIT_DROP.replace("2026-11-28", "last week");

		assertEquals("last week", BiggestDropView.of(PanelJson.withBiggestDrop(odd)).getDate());
	}

	@Test
	public void aRealDropWithoutAnItemNameIsShownAsAnUnknownItemRatherThanNoDrop()
	{
		BiggestDropView view = BiggestDropView.of(PanelJson.withBiggestDrop(SPLIT_DROP.replace("Twisted bow", "  ")));

		assertFalse(view.isEmpty());
		assertEquals("Unknown item", view.getItem());
	}
}
