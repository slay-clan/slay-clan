package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfigParser;
import com.slayclan.discord.PendingPost;
import com.slayclan.discord.PostPayload;
import java.awt.Component;
import java.awt.Container;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JToolTip;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.JTextComponent;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class MeTabYourPostsTest
{
	private static final String FORM_URL = "https://discord.com/channels/1049805003453386822/1059059296521949255/1446000000000000000";
	private static final String ANSWER = "[{\"kind\":\"drop\",\"title\":\"Tanzanite fang\",\"url\":\"" + FORM_URL + "\"}]";
	private static final String STAFF_POSTS = "\"waitingForStaff\":[{\"kind\":\"task\",\"title\":\"Clan Raid (Repeatable)\"},"
		+ "{\"kind\":\"drop\",\"title\":\"Dragon warhammer\"},{\"kind\":\"pb\",\"title\":\"Vardorvis 1:02\"}]";
	private static final String NOTHING_WAITING = "Nothing is waiting. New posts show here until staff review them.";

	@Test
	public void yourPostsShowWhatNeedsAnAnswerInDiscordFirstThenWhatStaffReviewThenWhatThePluginStillSends()
	{
		List<String> texts = texts(tabShowing(PanelJson.withAnswersInDiscord(ANSWER), List.of(keptPersonalBest()), link -> { }));

		assertEquals(List.of("Drop · Tanzanite fang", "Clan Raid (Repeatable)", "PB · Zulrah 0:58"),
			inShownOrder(texts, "PB · Zulrah 0:58", "Clan Raid (Repeatable)", "Drop · Tanzanite fang"));
	}

	@Test
	public void eachOfYourPostsIsMarkedWithWhoItWaitsFor()
	{
		List<String> texts = texts(tabShowing(PanelJson.withAnswersInDiscord(ANSWER), List.of(keptPersonalBest()), link -> { }));

		assertTrue(texts.contains("needs you"));
		assertTrue(texts.contains("in review"));
		assertTrue(texts.contains("retry 2 min"));
	}

	@Test
	public void yourPostsSitBetweenTheClanPointsAndThePointsByCategory()
	{
		List<String> texts = texts(tabShowing(PanelJson.member(), List.of(), link -> { }));

		assertTrue(texts.indexOf("clan points") < texts.indexOf("Your posts"));
		assertTrue(texts.indexOf("Your posts") < texts.indexOf("Points by category"));
	}

	@Test
	public void clickingADropThatNeedsAnAnswerOpensItsFormInDiscord()
	{
		List<String> opened = new ArrayList<>();
		MeTab tab = tabShowing(PanelJson.withAnswersInDiscord(ANSWER), List.of(), opened::add);

		button(tab, "Drop · Tanzanite fang").doClick();

		assertEquals(List.of(FORM_URL), opened);
	}

	@Test
	public void hoveringALinkedDropShowsItsWholeTitleAndThatItOpensDiscord()
	{
		MeTab tab = tabShowing(PanelJson.withAnswersInDiscord(ANSWER), List.of(), link -> { });

		assertEquals("Drop · Tanzanite fang, opens the post in Discord where you answer it",
			button(tab, "Drop · Tanzanite fang").getToolTipText());
	}

	@Test
	public void aDropWithoutADiscordLinkIsShownButOpensNothing()
	{
		MeTab tab = tabShowing(PanelJson.withAnswersInDiscord("[{\"kind\":\"drop\",\"title\":\"Tanzanite fang\",\"url\":\"https://example.org/x\"}]"),
			List.of(), link -> { });

		assertTrue(texts(tab).contains("Drop · Tanzanite fang"));
		assertFalse(buttons(tab).stream().anyMatch(button -> button.getText().contains("Tanzanite")));
	}

	@Test
	public void withNothingWaitingYourPostsStillShowsAndSaysNothingIsWaiting()
	{
		List<String> texts = texts(tabShowing(withStaffPosts("[]"), List.of(), link -> { }));

		assertTrue(texts.contains("Your posts"));
		assertTrue(texts.contains(NOTHING_WAITING));
	}

	@Test
	public void withAPostWaitingTheNothingIsWaitingLineIsNotShown()
	{
		assertFalse(texts(tabShowing(PanelJson.member(), List.of(), link -> { })).contains(NOTHING_WAITING));
	}

	@Test
	public void onlyTheFirstFivePostsShowUntilShowAllIsPressed()
	{
		MeTab tab = tabShowing(withStaffPosts(sevenStaffPosts()), List.of(), link -> { });

		assertTrue(texts(tab).contains("Post 5"));
		assertFalse(texts(tab).contains("Post 6"));
	}

	@Test
	public void pressingShowAllShowsEveryPostAndOffersToShowFewer()
	{
		MeTab tab = tabShowing(withStaffPosts(sevenStaffPosts()), List.of(), link -> { });

		button(tab, "Show all 7 posts").doClick();

		assertTrue(texts(tab).contains("Post 7"));
		assertTrue(texts(tab).contains("Show fewer posts"));
	}

	@Test
	public void fivePostsOrFewerNeedNoShowAllButton()
	{
		assertFalse(buttons(tabShowing(PanelJson.member(), List.of(), link -> { })).stream()
			.anyMatch(button -> button.getText().startsWith("Show all") && button.getText().endsWith("posts")));
	}

	@Test
	public void hoveringAPostTitleShowsTheWholeTitle()
	{
		String longTitle = "Clan Raid (Repeatable) with a title much too long to fit in the narrow side panel";

		assertEquals(longTitle, titleLabel(longTitle).getToolTipText());
	}

	@Test
	public void aTitleThatLooksLikeHtmlIsShownAsPlainTextInTheTooltip()
	{
		JLabel title = titleLabel("<html><img src='http://example.com/x.png'>Dragon warhammer");

		JToolTip tip = title.createToolTip();
		tip.setTipText(title.getToolTipText());

		assertNotNull(title.getToolTipText());
		assertNull(tip.getClientProperty(BasicHTML.propertyKey));
	}

	@Test
	public void aLinkedDropWhoseTitleLooksLikeHtmlIsShownAsPlainTextInTheTooltip()
	{
		String title = "<html><img src='http://example.com/x.png'>Fang";
		MeTab tab = tabShowing(PanelJson.withAnswersInDiscord("[{\"kind\":\"bingo\",\"title\":" + new Gson().toJson(title)
			+ ",\"url\":\"" + FORM_URL + "\"}]"), List.of(), link -> { });
		AbstractButton link = button(tab, title);

		JToolTip tip = link.createToolTip();
		tip.setTipText(link.getToolTipText());

		assertNull(tip.getClientProperty(BasicHTML.propertyKey));
	}

	private static List<String> inShownOrder(List<String> texts, String... wanted)
	{
		return texts.stream().filter(Arrays.asList(wanted)::contains).collect(Collectors.toList());
	}

	private static JLabel titleLabel(String title)
	{
		MeTab tab = tabShowing(withStaffPosts("[{\"kind\":\"task\",\"title\":" + new Gson().toJson(title) + "}]"), List.of(), link -> { });
		return components(tab).stream().filter(JLabel.class::isInstance).map(JLabel.class::cast)
			.filter(label -> label.getText() != null && label.getText().contains(title.substring(0, 12)))
			.findFirst().orElseThrow();
	}

	private static String sevenStaffPosts()
	{
		return IntStream.rangeClosed(1, 7).mapToObj(post -> "{\"kind\":\"task\",\"title\":\"Post " + post + "\"}")
			.collect(Collectors.joining(",", "[", "]"));
	}

	private static MemberPanel withStaffPosts(String postsJson)
	{
		return PanelJson.panel(PanelJson.MEMBER.replace(STAFF_POSTS, "\"waitingForStaff\":" + postsJson));
	}

	private static PendingPost keptPersonalBest()
	{
		return new PendingPost("2026-11-28T09:00:00Z",
			new PostPayload("pb", "0123456789abcdef", "Amu2e", null, "2026-11-28T09:00:00Z", Map.of("Boss", "Zulrah", "Time", "0:58"), null, null));
	}

	private static MeTab tabShowing(MemberPanel member, List<PendingPost> kept, Consumer<String> openLink)
	{
		MeTab tab = new MeTab(openLink);
		tab.show(PanelView.of(PanelSources.builder().member(member)
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{}}").orElseThrow())
			.keptPosts(kept).secondsUntilRetry(OptionalLong.of(120))
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build()), mock(RankIcons.class));
		return tab;
	}

	private static AbstractButton button(Container tab, String text)
	{
		return buttons(tab).stream().filter(button -> button.getText().equals(text)).findFirst().orElseThrow();
	}

	private static List<String> texts(Container container)
	{
		List<String> texts = new ArrayList<>();
		for (Component child : components(container))
		{
			if (child instanceof JLabel)
			{
				texts.add(((JLabel) child).getText());
			}
			else if (child instanceof AbstractButton)
			{
				texts.add(((AbstractButton) child).getText());
			}
			else if (child instanceof JTextComponent)
			{
				texts.add(((JTextComponent) child).getText());
			}
		}
		return texts;
	}

	private static List<AbstractButton> buttons(Container container)
	{
		return components(container).stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
			.collect(Collectors.toList());
	}

	private static List<Component> components(Container container)
	{
		List<Component> found = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			found.add(child);
			if (child instanceof Container)
			{
				found.addAll(components((Container) child));
			}
		}
		return found;
	}
}
