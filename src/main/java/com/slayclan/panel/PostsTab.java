package com.slayclan.panel;

import java.awt.Color;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;

class PostsTab extends JPanel
{
	private static final String NOTHING_WAITING = "Nothing is waiting. Posts the clan bot could not take yet and posts staff still have to review show up here.";

	PostsTab()
	{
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
		if (getComponentCount() == 0)
		{
			add(PanelParts.noteBox(NOTHING_WAITING));
		}
		revalidate();
		repaint();
	}

	// Both groups wait, so both carry the yellow wait pill; the dot tells who they wait for
	private static JPanel group(String title, List<String> posts, String state, Color dot)
	{
		JPanel box = PanelParts.box();
		box.add(PanelParts.row(null, PanelParts.small(title, PanelColors.MUTED), PanelParts.small(String.valueOf(posts.size()), PanelColors.TEXT)));
		posts.forEach(post -> box.add(PanelParts.row(new PanelParts.Dot(dot), withFullTitle(post), new PanelParts.Pill(state, PillLook.WAIT))));
		return box;
	}

	private static JLabel withFullTitle(String post)
	{
		JLabel title = PanelParts.small(post, PanelColors.TEXT);
		title.setToolTipText(post);
		return title;
	}
}
