package com.slayclan.panel;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.PluginPanel;

/** It only draws; what to show and when to ask the bot is decided by {@link SidePanel}. */
class SlayClanPanel extends PluginPanel
{
	private static final String SOMETHING_WAITS = "Something waits for staff";
	static final String UPDATE_TOOLTIP = "The panel asks the clan bot for new numbers by itself every "
		+ RefreshGate.OPEN_PANEL_INTERVAL_MILLIS / 1000 + " seconds while it is open.";
	private static final int HEADER_ICON_HEIGHT = 24;
	private static final int NOTICE_POSITION = 1;
	private static final int SCROLL_UNIT = 16;
	private static final int NOTICE_WIDTH = PanelParts.CONTENT_WIDTH - 4;

	private final Runnable onOpened;
	private final Runnable onClosed;
	private final JLabel updateStatus;
	private final JTextArea notice;
	private final JPanel fixedTop = new JPanel(new DynamicGridLayout(0, 1, 0, 3));
	private final JPanel tabBar = new JPanel(new GridLayout(1, 0, 0, 0));
	private final JPanel shownTab = new JPanel(new BorderLayout());
	private final ScrollContent scrollContent = new ScrollContent();
	private final JScrollPane contentScroll = new JScrollPane(scrollContent, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
	private final Map<JButton, JComponent> tabButtons = new LinkedHashMap<>();
	private final MeTab meTab;
	private final TasksTab tasksTab;
	private final EventsTab eventsTab;
	private final StaffTab staffTab;
	private final PanelParts.DotButton staffTabButton;
	// Null while the bot's answer has no staff block, so the Staff tab is not shown
	private StaffView staff;
	// The numbers are hidden for a moment after a failed answer or a settings change, which takes the Staff tab away
	private boolean staffTabSelectedWhenHidden;
	private WaitingTrades waitingTrades = WaitingTrades.NONE;
	private Consumer<UnansweredTrade> answerTrade = trade ->
	{
	};
	private JPanel unansweredTrades;

	SlayClanPanel(BufferedImage headerIcon, PanelActions actions)
	{
		super(false);
		this.onOpened = actions.getOpened();
		this.onClosed = actions.getClosed();
		tasksTab = new TasksTab(actions.getHidesDoneTasks(), actions.getRememberHidesDoneTasks());
		meTab = new MeTab(actions.getOpenLink(), actions.getAskToRankUp());
		eventsTab = new EventsTab(actions.getOpenLink());
		staffTab = new StaffTab(actions.getOpenLink(), actions.getOpenStaffRows());
		setBackground(PanelColors.PANEL);
		setLayout(new BorderLayout());
		fixedTop.setBackground(PanelColors.PANEL);
		fixedTop.setBorder(new EmptyBorder(PluginPanel.BORDER_OFFSET, PluginPanel.BORDER_OFFSET, 0, PluginPanel.BORDER_OFFSET));
		add(fixedTop, BorderLayout.NORTH);
		contentScroll.setBorder(null);
		contentScroll.setBackground(PanelColors.PANEL);
		contentScroll.getViewport().setBackground(PanelColors.PANEL);
		scrollContent.add(shownTab, BorderLayout.NORTH);

		updateStatus = PanelParts.small("", PanelColors.MUTED);
		updateStatus.setToolTipText(UPDATE_TOOLTIP);
		JLabel title = PanelParts.bold("Slay Clan");
		if (headerIcon != null)
		{
			int width = PanelIcons.widthAtHeight(headerIcon, HEADER_ICON_HEIGHT);
			title.setIcon(new ImageIcon(headerIcon.getScaledInstance(width, HEADER_ICON_HEIGHT, Image.SCALE_SMOOTH)));
			title.setIconTextGap(8);
		}
		JPanel header = PanelParts.row(null, title, updateStatus);
		header.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 0, 1, 0, PanelColors.LINE), new EmptyBorder(3, 4, 9, 4)));
		fixedTop.add(header);

		notice = PanelParts.wrapped("", PanelColors.MUTED, NOTICE_WIDTH);
		notice.setBorder(new EmptyBorder(4, 2, 4, 2));

		tabBar.setOpaque(false);
		tabBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, PanelColors.LINE));
		tabBar.add(tabButton("Me", meTab));
		tabBar.add(tabButton("Tasks", tasksTab));
		tabBar.add(tabButton("Events", eventsTab));
		staffTabButton = tabButton("Staff", staffTab);
		shownTab.setOpaque(false);
		select(meTab);
	}

	private PanelParts.DotButton tabButton(String name, JComponent tab)
	{
		PanelParts.DotButton button = PanelParts.tabButton(name, () -> select(tab));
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
		contentScroll.getViewport().setViewPosition(new Point(0, 0));
	}

	// RuneLite's ClientUI resizes even a maximized window to the sidebar's preferred size, so a box appearing would make the window jump
	@Override
	public Dimension getPreferredSize()
	{
		return new Dimension(super.getPreferredSize().width, 0);
	}

	@Override
	public Dimension getMinimumSize()
	{
		return new Dimension(super.getMinimumSize().width, 0);
	}

	JScrollPane contentScroll()
	{
		return contentScroll;
	}

	void showNotice(String text)
	{
		if (alreadyShowsNotice(text))
		{
			return;
		}
		notice.setText(text);
		notice.setSize(NOTICE_WIDTH, Short.MAX_VALUE);
		// Taken out instead of hidden: the sidebar's layout keeps a line free for a hidden component
		fixedTop.remove(notice);
		if (!text.isEmpty())
		{
			fixedTop.add(notice, unansweredTrades == null ? NOTICE_POSITION : NOTICE_POSITION + 1);
		}
		revalidate();
	}

	/**
	 * Right under the header, so a trade waiting for an answer is seen whichever tab is open. Staff answer theirs in
	 * the Staff tab instead, whose dot says that one waits.
	 */
	void showUnansweredTrades(WaitingTrades waiting, Consumer<UnansweredTrade> answer)
	{
		waitingTrades = waiting;
		answerTrade = answer;
		placeUnansweredTrades();
	}

	private void placeUnansweredTrades()
	{
		if (unansweredTrades != null)
		{
			fixedTop.remove(unansweredTrades);
			unansweredTrades = null;
		}
		boolean answeredInTheStaffTab = staff != null;
		staffTab.showTrades(answeredInTheStaffTab ? waitingTrades : WaitingTrades.NONE, answerTrade);
		if (waitsAboveTheTabs(answeredInTheStaffTab))
		{
			unansweredTrades = UnansweredTradesBox.of(waitingTrades, answerTrade);
			fixedTop.add(unansweredTrades, NOTICE_POSITION);
		}
		showStaffDot(StaffView.waits(staff, waitingTrades));
		revalidate();
		repaint();
	}

	private void showStaffDot(boolean lit)
	{
		String said = lit ? SOMETHING_WAITS : null;
		staffTabButton.setDotLit(lit);
		staffTabButton.setToolTipText(said);
		staffTabButton.getAccessibleContext().setAccessibleDescription(said);
	}

	private boolean waitsAboveTheTabs(boolean answeredInTheStaffTab)
	{
		return !answeredInTheStaffTab && !waitingTrades.getTrades().isEmpty();
	}

	private void showStaff(StaffView shown)
	{
		boolean hadTheTab = staff != null;
		boolean getsTheTab = shown != null;
		staff = shown;
		staffTab.show(shown);
		if (getsTheTab != hadTheTab)
		{
			addOrTakeAwayTheStaffTab(getsTheTab);
		}
		placeUnansweredTrades();
	}

	private void addOrTakeAwayTheStaffTab(boolean add)
	{
		if (add)
		{
			tabBar.add(staffTabButton);
			return;
		}
		tabBar.remove(staffTabButton);
		if (staffTab.getParent() != null)
		{
			select(meTab);
		}
	}

	private boolean alreadyShowsNotice(String text)
	{
		return text.equals(notice.getText()) && text.isEmpty() == (notice.getParent() == null);
	}

	void showNumbers(PanelView view, RankIcons icons)
	{
		meTab.show(view, icons);
		tasksTab.show(view);
		eventsTab.show(view, icons);
		showStaff(view.getStaff());
		if (staffTabComesBackSelected())
		{
			select(staffTab);
		}
		staffTabSelectedWhenHidden = false;
		if (tabBar.getParent() == null)
		{
			fixedTop.add(tabBar);
			add(contentScroll, BorderLayout.CENTER);
		}
		revalidate();
		repaint();
	}

	private boolean staffTabComesBackSelected()
	{
		return staffTabSelectedWhenHidden && staff != null;
	}

	void hideNumbers()
	{
		staffTabSelectedWhenHidden |= staffTab.getParent() != null;
		showStaff(null);
		fixedTop.remove(tabBar);
		remove(contentScroll);
		revalidate();
		repaint();
	}

	void showUpdateStatus(String text)
	{
		updateStatus.setText(text);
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

	/**
	 * Follows the viewport's width, and keeps the room inside at {@link PanelParts#CONTENT_WIDTH} whether a scrollbar
	 * shows or not, so the wrapped texts are drawn at the width they were wrapped for and keep it between tabs.
	 */
	private static class ScrollContent extends JPanel implements Scrollable
	{
		ScrollContent()
		{
			super(new BorderLayout());
			setBackground(PanelColors.PANEL);
		}

		@Override
		public Insets getInsets()
		{
			int right = Math.max(PluginPanel.BORDER_OFFSET, getWidth() - PluginPanel.BORDER_OFFSET - PanelParts.CONTENT_WIDTH);
			return new Insets(10, PluginPanel.BORDER_OFFSET, PluginPanel.BORDER_OFFSET, right);
		}

		@Override
		public Dimension getPreferredScrollableViewportSize()
		{
			return new Dimension(getPreferredSize().width, 0);
		}

		@Override
		public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction)
		{
			return SCROLL_UNIT;
		}

		@Override
		public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction)
		{
			return Math.max(SCROLL_UNIT, visible.height - SCROLL_UNIT);
		}

		@Override
		public boolean getScrollableTracksViewportWidth()
		{
			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight()
		{
			return false;
		}
	}
}
