package com.slayclan.panel;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javax.swing.AbstractButton;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MeTabRankUpButtonTest
{
	private static final String BUTTON = "Ask staff for a rank up";

	@Test
	public void pressingTheButtonInTheReadyBoxSendsTheRankUpRequestAndOpensNoLink()
	{
		List<RankUp> asked = new ArrayList<>();
		List<String> opened = new ArrayList<>();
		MeTab tab = MeTabs.showing(MeTabs.sources(PanelJson.withRankUp("", null, true)), opened::add, asked::add);

		button(tab, BUTTON).orElseThrow().doClick();

		assertEquals(1, asked.size());
		assertTrue(asked.get(0).isReady());
		assertEquals(List.of(), opened);
	}

	@Test
	public void whileTheRequestIsBeingSentTheButtonSaysSendingAndCannotBePressedAgain()
	{
		MeTab tab = MeTabs.showing(MeTabs.sources(PanelJson.withRankUp("", null, true)).rankUpProgress(RankUp.Progress.SENDING));

		assertEquals(Optional.empty(), button(tab, BUTTON));
		assertFalse(button(tab, "Sending...").orElseThrow().isEnabled());
	}

	@Test
	public void afterStaffWereAskedTheBoxSaysTheRequestIsWaitingAndHasNoButton()
	{
		MeTab tab = MeTabs.showing(MeTabs.sources(PanelJson.withRankUp("", null, true)).rankUpProgress(RankUp.Progress.WAITING));

		assertEquals(Optional.empty(), button(tab, BUTTON));
		assertEquals(Optional.empty(), button(tab, "Sending..."));
		assertTrue(PanelTexts.visible(tab).contains("Rank-up request sent"));
		assertTrue(PanelTexts.visible(tab).contains("Waiting for staff. Your rank changes when they approve it."));
		assertFalse(PanelTexts.visible(tab).contains("Your rank changes when staff approve your request."));
		assertFalse(PanelTexts.visible(tab).contains("Ready to rank up"));
	}

	@Test
	public void aMemberStillClimbingHasNoButtonToAskForARankUp()
	{
		MeTab tab = MeTabs.showing(MeTabs.sources(PanelJson.withRankUp("", null, false)));

		assertEquals(Optional.empty(), button(tab, BUTTON));
	}

	@Test
	public void aMemberWithThePointsWhoMissesTheWiseOldManRequirementHasNoButtonToAskForARankUp()
	{
		String notMet = "{\"line\":\"You have 91 EHB and 250 EHP, still 59 EHB or 200 EHP to go\",\"met\":false}";
		MeTab tab = MeTabs.showing(MeTabs.sources(PanelJson.withRankUp(PanelJson.RANK_UP_NOTE, notMet, true)));

		assertEquals(Optional.empty(), button(tab, BUTTON));
	}

	private static Optional<AbstractButton> button(Container container, String text)
	{
		return withEverythingInside(container)
			.filter(AbstractButton.class::isInstance)
			.map(AbstractButton.class::cast)
			.filter(button -> text.equals(button.getText()))
			.findFirst();
	}

	private static Stream<Component> withEverythingInside(Component component)
	{
		if (!(component instanceof Container))
		{
			return Stream.of(component);
		}
		return Stream.concat(Stream.of(component),
			Arrays.stream(((Container) component).getComponents()).flatMap(MeTabRankUpButtonTest::withEverythingInside));
	}
}
