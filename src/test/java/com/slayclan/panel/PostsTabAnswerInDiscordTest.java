package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfigParser;
import java.awt.Component;
import java.awt.Container;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JToolTip;
import javax.swing.plaf.basic.BasicHTML;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PostsTabAnswerInDiscordTest
{
	private static final String FORM_URL = "https://discord.com/channels/1049805003453386822/1059059296521949255/1446000000000000000";
	private static final String ANSWER = "[{\"kind\":\"drop\",\"title\":\"Tanzanite fang\",\"url\":\"" + FORM_URL + "\"}]";

	@Test
	public void aDropWaitingForTheMemberShowsUnderAnswerInDiscordMarkedNeedsYou()
	{
		PostsTab tab = tabShowing(ANSWER, link -> { });

		List<String> texts = texts(tab);
		assertTrue(texts.contains("Answer in Discord"));
		assertTrue(texts.contains("Drop · Tanzanite fang"));
		assertTrue(texts.contains("needs you"));
	}

	@Test
	public void answerInDiscordComesAfterThePostsWaitingForStaff()
	{
		List<String> texts = texts(tabShowing(ANSWER, link -> { }));

		assertTrue(texts.indexOf("Waiting for staff") < texts.indexOf("Answer in Discord"));
	}

	@Test
	public void clickingTheDropOpensItsFormInDiscord()
	{
		List<String> opened = new ArrayList<>();
		PostsTab tab = tabShowing(ANSWER, opened::add);

		button(tab, "Drop · Tanzanite fang").doClick();

		assertEquals(List.of(FORM_URL), opened);
	}

	@Test
	public void hoveringALinkedDropShowsItsWholeTitleAndThatItOpensDiscord()
	{
		PostsTab tab = tabShowing(ANSWER, link -> { });

		assertEquals("Drop · Tanzanite fang, opens the post in Discord where you answer it",
			button(tab, "Drop · Tanzanite fang").getToolTipText());
	}

	@Test
	public void aLinkedAnswerWhoseTitleLooksLikeHtmlIsShownAsPlainTextInTheTooltip()
	{
		// A bingo answer is shown under its bare title, so only it can start with an html tag; a drop starts "Drop · "
		String title = "<html><img src='http://example.com/x.png'>Fang";
		PostsTab tab = tabShowing("[{\"kind\":\"bingo\",\"title\":" + new Gson().toJson(title) + ",\"url\":\"" + FORM_URL + "\"}]",
			link -> { });
		AbstractButton link = button(tab, title);

		JToolTip tip = link.createToolTip();
		tip.setTipText(link.getToolTipText());

		assertNull(tip.getClientProperty(BasicHTML.propertyKey));
	}

	@Test
	public void aDropWithoutADiscordLinkIsShownButOpensNothing()
	{
		PostsTab tab = tabShowing("[{\"kind\":\"drop\",\"title\":\"Tanzanite fang\",\"url\":\"https://example.org/x\"}]", link -> { });

		assertTrue(texts(tab).contains("Drop · Tanzanite fang"));
		assertFalse(buttons(tab).stream().anyMatch(button -> button.getText().contains("Tanzanite")));
	}

	@Test
	public void withNothingToAnswerThereIsNoAnswerInDiscordBox()
	{
		assertFalse(texts(tabShowing("[]", link -> { })).contains("Answer in Discord"));
	}

	@Test
	public void withOnlyAnAnswerWaitingTheNothingIsWaitingNoteIsNotShown()
	{
		String onlyAnswer = PanelJson.MEMBER.replace("\"waitingForStaff\":[{\"kind\":\"task\",\"title\":\"Clan Raid (Repeatable)\"},"
			+ "{\"kind\":\"drop\",\"title\":\"Dragon warhammer\"},{\"kind\":\"pb\",\"title\":\"Vardorvis 1:02\"}]", "\"waitingForStaff\":[]")
			.replace("\"events\":[]", "\"events\":[],\"answerInDiscord\":" + ANSWER);
		PostsTab tab = new PostsTab(link -> { });

		tab.show(viewOf(PanelJson.panel(onlyAnswer)));

		assertTrue(texts(tab).contains("Answer in Discord"));
		assertFalse(texts(tab).stream().anyMatch(text -> text.startsWith("Nothing is waiting")));
	}

	private static PostsTab tabShowing(String answersJson, java.util.function.Consumer<String> openLink)
	{
		PostsTab tab = new PostsTab(openLink);
		tab.show(viewOf(PanelJson.withAnswersInDiscord(answersJson)));
		return tab;
	}

	private static PanelView viewOf(MemberPanel member)
	{
		return PanelView.of(PanelSources.builder().member(member)
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{}}").orElseThrow())
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build());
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
		}
		return texts;
	}

	private static List<AbstractButton> buttons(Container container)
	{
		List<AbstractButton> buttons = new ArrayList<>();
		components(container).stream().filter(AbstractButton.class::isInstance).forEach(child -> buttons.add((AbstractButton) child));
		return buttons;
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
