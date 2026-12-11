package com.slayclan.panel;

import com.google.gson.Gson;
import java.util.List;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PanelReplyParserStaffTest
{
	private final PanelReplyParser parser = new PanelReplyParser(new Gson());

	@Test
	public void anAnswerForAStaffMemberCarriesTheirClanCashBuyInsListsAndTheStaffQueue()
	{
		StaffBlock staff = PanelJson.withStaff(PanelJson.STAFF).getStaff();

		assertEquals(240_000_000, staff.getClanCashHeld(), 0);
		assertEquals("Bingo December", staff.getBuyIns().getHolding().get(0).getEvent());
		assertEquals("Muse", staff.getBuyIns().getToPay().get(0).getMember());
		assertEquals(395_000_000, staff.getClanCash().getTotal(), 0);
		assertEquals(List.of(false, true, false), staff.getClanCash().getHolders().stream().map(StaffBlock.Holder::isYou).collect(Collectors.toList()));
		assertEquals(List.of("taking-buy-ins", "paying-out"), staff.getLists().stream().map(StaffBlock.OpenList::getState).collect(Collectors.toList()));
		assertEquals(Boolean.TRUE, staff.getLists().get(1).getRows().get(0).getPaid());
		assertEquals(List.of("Tekk pays Rowell 200m", "Xalchs keeps 90m"), staff.getLists().get(1).getPayLines());
		assertEquals(Integer.valueOf(4), staff.getWaiting().get(0).getCount());
		assertEquals("https://discord.com/channels/1/5/6", staff.getWaiting().get(0).getPosts().get(0).getLink());
	}

	@Test
	public void anAnswerForAMemberWithoutTheStaffRoleCarriesNoStaffBlock()
	{
		assertNull(PanelJson.member().getStaff());
	}

	@Test
	public void aStaffBlockWithoutAnyOfItsPartsIsStillAStaffBlock()
	{
		StaffBlock staff = PanelJson.withStaff("{}").getStaff();

		assertNotNull(staff);
		assertNull(staff.getClanCashHeld());
		assertNull(staff.getLists());
	}

	@Test
	public void aStaffBlockThatCannotBeReadIsLeftOutWhileTheMembersNumbersStay()
	{
		PanelFetch fetch = parser.parse(PanelJson.memberWithStaff("{\"lists\":\"none\",\"clanCashHeld\":\"a lot\"}"));

		assertEquals(PanelFetch.Outcome.LOADED, fetch.getOutcome());
		assertNull(fetch.getPanel().getStaff());
		assertEquals("Amu2e", fetch.getPanel().getRsn());
	}

	@Test
	public void aStaffBlockThatIsNotAnObjectIsLeftOut()
	{
		assertTrue(List.of("[]", "\"yes\"", "null", "7").stream().allMatch(staff -> PanelJson.withStaff(staff).getStaff() == null));
	}

	@Test
	public void anAnswerThatChangedOnlyInTheStaffBlockCountsAsNewSoTheStaffTabIsDrawnAgain()
	{
		assertNotEquals(PanelJson.withStaff(PanelJson.STAFF), PanelJson.withStaff("{}"));
		assertNotEquals(PanelJson.withStaff("{}"), PanelJson.member());
	}
}
