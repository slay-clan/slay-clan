package com.slayclan.panel;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.PluginPanel;

/** It only draws; what to show and when to ask the bot is decided by {@link SidePanel}. */
class SlayClanPanel extends PluginPanel
{
	static final String REFRESH_TOOLTIP = "Get the latest numbers from the bot. At most once a minute.";
	private static final int HEADER_ICON_HEIGHT = 24;
	private static final int NOTICE_POSITION = 1;
	private static final int NOTICE_WIDTH = PanelParts.CONTENT_WIDTH - 4;

	private final Runnable onOpened;
	private final Runnable onClosed;
	private final JButton refresh;
	private final JTextArea notice;
	private final JPanel tabs = new JPanel(new BorderLayout(0, 10));
	private final JPanel shownTab = new JPanel(new BorderLayout());
	private final Map<JButton, JComponent> tabButtons = new LinkedHashMap<>();
	private final MeTab meTab;
	private final TasksTab tasksTab = new TasksTab();
	private final EventsTab eventsTab;
	private final PostsTab postsTab = new PostsTab();

	SlayClanPanel(BufferedImage headerIcon, Runnable onRefresh, Runnable onOpened, Runnable onClosed, Consumer<String> openLink)
	{
		this.onOpened = onOpened;
		this.onClosed = onClosed;
		meTab = new MeTab(openLink);
		eventsTab = new EventsTab(openLink);
		setBackground(PanelColors.PANEL);
		getWrappedPanel().setBackground(PanelColors.PANEL);

		refresh = PanelParts.textButton("Refresh", PanelColors.MUTED, onRefresh);
		refresh.setIcon(PanelIcons.refresh(PanelColors.MUTED));
		refresh.setIconTextGap(5);
		refresh.setToolTipText(REFRESH_TOOLTIP);
		JLabel title = PanelParts.bold("Slay Clan");
		if (headerIcon != null)
		{
			int width = PanelIcons.widthAtHeight(headerIcon, HEADER_ICON_HEIGHT);
			title.setIcon(new ImageIcon(headerIcon.getScaledInstance(width, HEADER_ICON_HEIGHT, Image.SCALE_SMOOTH)));
			title.setIconTextGap(8);
		}
		JPanel header = PanelParts.row(null, title, refresh);
		header.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 0, 1, 0, PanelColors.LINE), new EmptyBorder(3, 4, 9, 4)));
		add(header);

		notice = PanelParts.wrapped("", PanelColors.MUTED, NOTICE_WIDTH);
		notice.setBorder(new EmptyBorder(4, 2, 4, 2));

		JPanel tabBar = new JPanel(new GridLayout(1, 0, 0, 0));
		tabBar.setOpaque(false);
		tabBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, PanelColors.LINE));
		tabBar.add(tabButton("Me", meTab));
		tabBar.add(tabButton("Tasks", tasksTab));
		tabBar.add(tabButton("Events", eventsTab));
		tabBar.add(tabButton("Posts", postsTab));
		shownTab.setOpaque(false);
		tabs.setOpaque(false);
		tabs.add(tabBar, BorderLayout.NORTH);
		tabs.add(shownTab, BorderLayout.CENTER);
		select(meTab);
	}

	private JButton tabButton(String name, JComponent tab)
	{
		JButton button = PanelParts.textButton(name, PanelColors.MUTED, () -> select(tab));
		button.setHorizontalAlignment(SwingConstants.CENTER);
		button.setBorderPainted(true);
		tabButtons.put(button, tab);
		return button;
	}

	private void select(JComponent tab)
	{
		tabButtons.forEach((button, content) ->
		{
			boolean selected = content == tab;
			button.setForeground(selected ? PanelColors.TEXT : PanelColors.MUTED);
			button.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 2, 0, selected ? PanelColors.ACCENT : PanelColors.PANEL),
				new EmptyBorder(8, 0, 6, 0)));
		});
		shownTab.removeAll();
		shownTab.add(tab, BorderLayout.CENTER);
		shownTab.revalidate();
		shownTab.repaint();
	}

	void showNotice(String text)
	{
		notice.setText(text);
		notice.setSize(NOTICE_WIDTH, Short.MAX_VALUE);
		// Taken out instead of hidden: the sidebar's layout keeps a line free for a hidden component
		remove(notice);
		if (!text.isEmpty())
		{
			add(notice, NOTICE_POSITION);
		}
		revalidate();
	}

	void showNumbers(PanelView view, RankIcons icons)
	{
		meTab.show(view, icons);
		tasksTab.show(view);
		eventsTab.show(view, icons);
		postsTab.show(view);
		if (tabs.getParent() == null)
		{
			add(tabs);
		}
		revalidate();
		repaint();
	}

	void hideNumbers()
	{
		remove(tabs);
		revalidate();
	}

	/** The button stays usable while it counts down: pressing it then redraws from the last answer. */
	void showRefresh(String text)
	{
		refresh.setText(text);
	}

	@Override
	public void onActivate()
	{
		onOpened.run();
	}

	@Override
	public void onDeactivate()
	{
		onClosed.run();
	}
}
