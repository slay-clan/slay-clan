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

	@Test
	public void aDropWithoutAShareShowsOnlyTheWholeValue()
	{
		assertEquals("45m", BiggestDropView.of(PanelJson.withBiggestDrop(WHOLE_DROP.replace("\"share\":45000000", "\"share\":0"))).getValue());
	}

	@Test
	public void aShareAboveTheWholeValueIsLeftOut()
	{
		assertEquals("45m", BiggestDropView.of(PanelJson.withBiggestDrop(WHOLE_DROP.replace("\"share\":45000000", "\"share\":50000000"))).getValue());
	}

	@Test
	public void aDropWorthLessThanAHundredThousandShowsItsWholeValue()
	{
		String smallDrop = "{\"item\":\"Dragon spear\",\"value\":85000,\"share\":85000,\"date\":\"2026-11-28\"}";

		assertEquals("85,000", BiggestDropView.of(PanelJson.withBiggestDrop(smallDrop)).getValue());
	}
}
