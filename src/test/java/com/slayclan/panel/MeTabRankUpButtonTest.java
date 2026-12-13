package com.slayclan.panel;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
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
	public void afterStaffRejectedTheRequestTheBoxSaysSoWithWhatStaffSaidAndOffersTheButtonAgain()
	{
		MeTab tab = MeTabs.showing(MeTabs.sources(rejected("Not enough clan events yet")));

		List<String> texts = PanelTexts.visible(tab);
		assertTrue(texts.contains("Rank-up request rejected"));
		assertTrue(texts.contains("Staff said: Not enough clan events yet"));
		assertFalse(texts.contains("Ready to rank up"));
		assertTrue(texts.indexOf("Staff said: Not enough clan events yet") > texts.indexOf("Rank-up request rejected"));
		assertTrue(button(tab, BUTTON).isPresent());
	}

	@Test
	public void theRejectedHeadingFitsTheSidePanelWithoutBeingCut()
	{
		MeTab tab = MeTabs.showing(MeTabs.sources(rejected("Not enough clan events yet")));

		JLabel heading = withEverythingInside(tab)
			.filter(JLabel.class::isInstance)
			.map(JLabel.class::cast)
			.filter(label -> "Rank-up request rejected".equals(label.getText()))
			.findFirst().orElseThrow();
		assertTrue("heading wants " + heading.getPreferredSize().width, heading.getPreferredSize().width <= PanelParts.BOX_TEXT_WIDTH);
	}

	@Test
	public void aRequestClosedWithoutARejectionShowsTheUsualReadyBoxAndButton()
	{
		MeTab tab = MeTabs.showing(MeTabs.sources(PanelJson.readyWithRankUpRequest("\"rankUpRequest\":\"closed\"")));

		assertTrue(PanelTexts.visible(tab).contains("Ready to rank up"));
		assertFalse(PanelTexts.visible(tab).contains("Rank-up request rejected"));
		assertTrue(button(tab, BUTTON).isPresent());
	}

	@Test
	public void aRejectReasonFromABotThatDoesNotSayTheRequestIsClosedIsNotShown()
	{
		MeTab tab = MeTabs.showing(MeTabs.sources(PanelJson.readyWithRankUpRequest("\"rankUpRejectReason\":\"Not enough clan events yet\"")));

		assertTrue(PanelTexts.visible(tab).contains("Ready to rank up"));
		assertFalse(PanelTexts.visible(tab).contains("Staff said: Not enough clan events yet"));
	}

	@Test
	public void aNewRequestSentAfterARejectionShowsTheWaitingBoxInsteadOfTheRejection()
	{
		MeTab tab = MeTabs.showing(MeTabs.sources(rejected("Not enough clan events yet")).rankUpProgress(RankUp.Progress.WAITING));

		assertTrue(PanelTexts.visible(tab).contains("Rank-up request sent"));
		assertFalse(PanelTexts.visible(tab).contains("Rank-up request rejected"));
		assertFalse(PanelTexts.visible(tab).contains("Staff said: Not enough clan events yet"));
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

	private static MemberPanel rejected(String reason)
	{
		return PanelJson.readyWithRankUpRequest("\"rankUpRequest\":\"closed\",\"rankUpRejectReason\":\"" + reason + "\"");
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
