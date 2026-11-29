package com.slayclan.panel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PanelNoticeTest
{
	private static final PanelFetch LOADED = PanelFetch.loaded(PanelJson.member());

	@Test
	public void aMissingTokenShowsHowToSetItInsteadOfNumbers()
	{
		PanelNotice notice = PanelNotice.of(PanelSetup.NO_TOKEN, LOADED, true);

		assertEquals(PanelSetup.NO_TOKEN.getMessage(), notice.getText());
		assertFalse(notice.isNumbersShown());
	}

	@Test
	public void beforeTheFirstAnswerThePanelSaysItIsLoading()
	{
		PanelNotice notice = PanelNotice.of(PanelSetup.READY, null, false);

		assertEquals("Loading your clan numbers...", notice.getText());
		assertFalse(notice.isNumbersShown());
	}

	@Test
	public void loadedNumbersAreShownWithoutANotice()
	{
		PanelNotice notice = PanelNotice.of(PanelSetup.READY, LOADED, true);

		assertEquals("", notice.getText());
		assertTrue(notice.isNumbersShown());
	}

	@Test
	public void aBotFromBeforeThePanelExistedGetsAShortNoteAndNoNumbers()
	{
		PanelNotice notice = PanelNotice.of(PanelSetup.READY, PanelFetch.failed(PanelFetch.Outcome.NOT_SUPPORTED), false);

		assertEquals("The clan bot does not support the panel yet.", notice.getText());
		assertFalse(notice.isNumbersShown());
	}

	@Test
	public void aRejectedTokenTellsTheMemberToGetANewOne()
	{
		PanelNotice notice = PanelNotice.of(PanelSetup.READY, PanelFetch.failed(PanelFetch.Outcome.TOKEN_REJECTED), true);

		assertTrue(notice.getText().contains("/plugin token"));
		assertFalse(notice.isNumbersShown());
	}

	@Test
	public void aMemberTheBotRefusesSeesTheBotsReason()
	{
		PanelNotice notice = PanelNotice.of(PanelSetup.READY, PanelFetch.refused("You are no longer an active member."), true);

		assertEquals("You are no longer an active member.", notice.getText());
		assertFalse(notice.isNumbersShown());
	}

	@Test
	public void whenTheBotCannotBeReachedTheLastNumbersStayWithANote()
	{
		PanelNotice notice = PanelNotice.of(PanelSetup.READY, PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE), true);

		assertEquals("The clan bot could not be reached. These are the last numbers it gave.", notice.getText());
		assertTrue(notice.isNumbersShown());
	}

	@Test
	public void whenTheBotCannotBeReachedAndThereAreNoNumbersYetThePanelSaysItTriesAgain()
	{
		PanelNotice notice = PanelNotice.of(PanelSetup.READY, PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE), false);

		assertEquals("The clan bot could not be reached. The panel tries again by itself.", notice.getText());
		assertFalse(notice.isNumbersShown());
	}
}
