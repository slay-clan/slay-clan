package com.slayclan.panel;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PanelSetupTest
{
	private static final String BOT = "https://bot.example/api/v1/posts";

	@Test
	public void withPostingOnATokenSetAndThePlayerLoggedInThePanelIsReady()
	{
		assertEquals(PanelSetup.READY, PanelSetup.of(true, BOT, " sc_token-123_AbC ", true));
	}

	@Test
	public void theBotMayOnlyBeAskedWhenThePanelIsReady()
	{
		Set<PanelSetup> mayAsk = EnumSet.allOf(PanelSetup.class).stream().filter(PanelSetup::mayAskTheBot).collect(Collectors.toSet());

		assertEquals(Set.of(PanelSetup.READY), mayAsk);
	}

	@Test
	public void withoutATokenThePanelExplainsHowToGetOne()
	{
		PanelSetup setup = PanelSetup.of(true, BOT, "  ", true);

		assertEquals(PanelSetup.NO_TOKEN, setup);
		assertTrue(setup.getMessage().contains("/plugin token"));
	}

	@Test
	public void aTokenWithCharactersNoTokenHasAsksTheMemberToPasteItAgain()
	{
		assertEquals(PanelSetup.UNUSABLE_TOKEN, PanelSetup.of(true, BOT, "sc_tök", true));
		assertEquals(PanelSetup.UNUSABLE_TOKEN, PanelSetup.of(true, BOT, "sc_to ken", true));
		assertEquals(PanelSetup.UNUSABLE_TOKEN, PanelSetup.of(true, BOT, "sc_to\nken", true));
		assertEquals(PanelSetup.UNUSABLE_TOKEN, PanelSetup.of(true, BOT, "sc_to\u0007ken", true));
		assertTrue(PanelSetup.UNUSABLE_TOKEN.getMessage().contains("paste"));
	}

	@Test
	public void withPostingSwitchedOffThePanelAsksForItToBeTurnedOn()
	{
		assertEquals(PanelSetup.POSTING_OFF, PanelSetup.of(false, BOT, "sc_token", true));
	}

	@Test
	public void aBotUrlThatWouldExposeTheTokenCountsAsNoBotUrl()
	{
		assertEquals(PanelSetup.NO_BOT_URL, PanelSetup.of(true, "http://bot.example/api/v1/posts", "sc_token", true));
		assertEquals(PanelSetup.NO_BOT_URL, PanelSetup.of(true, "", "sc_token", true));
		assertEquals(PanelSetup.NO_BOT_URL, PanelSetup.of(true, null, "sc_token", true));
	}

	@Test
	public void whileLoggedOutThePanelWaitsForALogin()
	{
		assertEquals(PanelSetup.LOGGED_OUT, PanelSetup.of(true, BOT, "sc_token", false));
	}
}
