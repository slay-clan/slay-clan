package com.slayclan.panel;

import com.google.gson.Gson;
import com.slayclan.config.RemoteConfigParser;
import java.awt.Component;
import java.awt.Container;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JToolTip;
import javax.swing.plaf.basic.BasicHTML;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class PostsTabTooltipTest
{
	private static final String LONG_TITLE = "Clan Raid (Repeatable) with a title much too long to fit in the narrow side panel";

	@Test
	public void hoveringAPostTitleShowsTheWholeTitle()
	{
		JLabel title = titleLabel(LONG_TITLE);

		assertEquals(LONG_TITLE, title.getToolTipText());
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

	private static JLabel titleLabel(String title)
	{
		String reply = PanelJson.MEMBER.replace("\"waitingForStaff\":[", "\"waitingForStaff\":[{\"kind\":\"task\",\"title\":" + new Gson().toJson(title) + "},");
		PanelView view = PanelView.of(PanelSources.builder().member(PanelJson.panel(reply))
			.clanConfig(new RemoteConfigParser(new Gson()).parse("{\"clanName\":\"SlayClan\",\"tasks\":{}}").orElseThrow())
			.loggedInName("Amu2e").now(Instant.parse("2026-11-28T10:00:00Z")).build());
		PostsTab tab = new PostsTab(link -> { });
		tab.show(view);
		List<JLabel> labels = new ArrayList<>();
		collect(tab, labels);
		return labels.stream().filter(label -> label.getText().contains(title.substring(0, 12))).findFirst().orElseThrow();
	}

	private static void collect(Container container, List<JLabel> found)
	{
		for (Component child : container.getComponents())
		{
			if (child instanceof JLabel)
			{
				found.add((JLabel) child);
			}
			if (child instanceof Container)
			{
				collect((Container) child, found);
			}
		}
	}
}
