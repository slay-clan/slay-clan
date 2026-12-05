package com.slayclan.panel;

import java.awt.Color;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;

class PostsTab extends JPanel
{
	private static final String NOTHING_WAITING = "Nothing is waiting. Posts the clan bot could not take yet, posts staff still have to review "
		+ "and posts you still have to answer in Discord show up here.";
	private static final String OPENS_THE_FORM = ", opens the post in Discord where you answer it";

	private final Consumer<String> openLink;

	PostsTab(Consumer<String> openLink)
	{
		this.openLink = openLink;
		setLayout(new DynamicGridLayout(0, 1, 0, 10));
		setOpaque(false);
	}

	void show(PanelView view)
	{
		removeAll();
		if (!view.getPostsInPlugin().isEmpty())
		{
			add(group("Waiting in the plugin", view.getPostsInPlugin(), view.getRetryText(), PanelColors.WAIT_YELLOW));
		}
		if (!view.getPostsForStaff().isEmpty())
		{
			add(group("Waiting for staff", view.getPostsForStaff(), "in review", PanelColors.REVIEW_BLUE));
		}
		if (!view.getAnswersInDiscord().isEmpty())
		{
			add(answersGroup(view.getAnswersInDiscord()));
		}
		if (getComponentCount() == 0)
		{
			add(PanelParts.noteBox(NOTHING_WAITING));
		}
		revalidate();
		repaint();
	}

	// Posts waiting in the plugin and for staff both carry the yellow wait pill; the dot tells who they wait for
	private static JPanel group(String title, List<String> posts, String state, Color dot)
	{
		JPanel box = groupBox(title, posts.size());
		posts.forEach(post -> box.add(PanelParts.row(new PanelParts.Dot(dot), withFullTitle(post), new PanelParts.Pill(state, PillLook.WAIT))));
		return box;
	}

	private JPanel answersGroup(List<WaitingPosts.AnswerInDiscord> answers)
	{
		JPanel box = groupBox("Answer in Discord", answers.size());
		answers.forEach(answer -> box.add(PanelParts.row(new PanelParts.Dot(PanelColors.ACCENT), answerTitle(answer),
			new PanelParts.Pill("needs you", PillLook.NEEDS_YOU))));
		return box;
	}

	private static JPanel groupBox(String title, int count)
	{
		JPanel box = PanelParts.box();
		box.add(PanelParts.row(null, PanelParts.small(title, PanelColors.MUTED), PanelParts.small(String.valueOf(count), PanelColors.TEXT)));
		return box;
	}

	private JComponent answerTitle(WaitingPosts.AnswerInDiscord answer)
	{
		if (answer.getUrl() == null)
		{
			return withFullTitle(answer.getLabel());
		}
		JComponent link = PanelParts.plainTipTextButton(answer.getLabel(), PanelColors.TEXT, () -> openLink.accept(answer.getUrl()));
		// The tab is rebuilt with every reply from the bot, like the chips, and a focused link that disappears made the list jump
		link.setFocusable(false);
		link.setBorder(null);
		link.setToolTipText(answer.getLabel() + OPENS_THE_FORM);
		return link;
	}

	private static JLabel withFullTitle(String post)
	{
		JLabel title = PanelParts.small(post, PanelColors.TEXT);
		title.setToolTipText(post);
		return title;
	}
}
