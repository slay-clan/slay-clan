package com.slayclan.panel;

import java.awt.Color;
import java.awt.Dimension;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;

class MeTab extends JPanel
{
	private static final int RANK_ICON_SIZE = 26;
	private static final int NEXT_RANK_ICON_SIZE = 18;
	private static final int TICK_ICON_SIZE = 13;
	private static final int STAR_COLUMN = 10;
	private static final float POINTS_FONT_SIZE = 26f;
	private static final String READY_LINE = "Your rank changes when staff approve your request.";
	private static final String WAITING_HEADING = "Rank-up request sent";
	private static final String WAITING_LINE = "Waiting for staff. Your rank changes when they approve it.";
	private static final String REJECTED_HEADING = "Rank-up request rejected";
	private static final String STAFF_SAID = "Staff said: ";
	private static final String SENDING_LABEL = "Sending...";
	private static final int POSTS_SHOWN = 5;
	private static final String NOTHING_WAITING = "Nothing is waiting. New posts show here until staff review them.";
	private static final String OPENS_THE_FORM = ", opens the post in Discord where you answer it";
	private static final String NOBODY_REVIEWED = "Staff have not reviewed any of your posts yet.";
	private static final String EVERYTHING_WENT_OUT = "Every drop and post the plugin saw went out.";
	private static final String NO_PROGRESS_KNOWN = "Log in to see your progress.";
	private static final String NO_LOG_PROGRESS_KNOWN = "Log in and open the collection log to see your progress.";
	private static final String NO_GOALS = "No tasks with a goal yet.";
	private static final String TASKS_NOT_LOADED = "The clan's task list has not loaded yet.";
	private static final String NO_STORED_TIME = "Finish a timed task to see it here.";
	private static final String ONLY_TIMES_WITHIN_LIMIT = "Your stored times are already within the limits. A timed task is done once staff approve a posted run.";
	private static final String ALL_GOALS_DONE = "Every task with a goal is done. The rest are on the Tasks tab.";
	private static final String BIGGEST_DROP_TITLE = "Biggest drop" + PanelText.SEPARATOR + "last 30 days";
	private static final String NO_BIGGEST_DROP = "No drop worth points in the last 30 days.";

	private final Consumer<String> openLink;
	private final Consumer<RankUp> askToRankUp;
	private PanelView view;
	private RankIcons icons;
	private boolean accountsOpen;
	private boolean allCategoriesShown;
	private boolean allPostsShown;

	MeTab(Consumer<String> openLink, Consumer<RankUp> askToRankUp)
	{
		this.openLink = openLink;
		this.askToRankUp = askToRankUp;
		setLayout(new DynamicGridLayout(0, 1, 0, 10));
		setOpaque(false);
	}

	void show(PanelView view, RankIcons icons)
	{
		this.view = view;
		this.icons = icons;
		rebuild();
	}

	private void rebuild()
	{
		removeAll();
		add(identityBox());
		if (view.getRankBar() != null)
		{
			add(nextRankBox(view.getRankBar(), view.getRankUp()));
		}
		if (isReadyToRankUp())
		{
			add(readyBox(view.getRankUp()));
		}
		add(yourPostsBox(view.getYourPosts()));
		if (view.getRecentDecisions() != null)
		{
			add(recentDecisionsBox(view.getRecentDecisions()));
		}
		add(notSentBox(view.getNotSent()));
		add(closestToDoneBox(view.getClosestToDone()));
		if (view.getBiggestDrop() != null)
		{
			add(biggestDropBox(view.getBiggestDrop()));
		}
		add(categoriesBox(view.getCategories()));
		revalidate();
		repaint();
	}

	private boolean isReadyToRankUp()
	{
		return view.getRankUp() != null && view.getRankUp().isReady();
	}

	private JPanel identityBox()
	{
		AccountList accounts = view.getAccounts();
		JPanel box = PanelParts.box();
		JLabel rankIcon = new JLabel(icons.icon(view.getRankIconTitle(), RANK_ICON_SIZE));
		JPanel names = PanelParts.stack(2);
		names.add(PanelParts.bold(accounts.getRankName()));
		names.add(PanelParts.small(accounts.getWho(), PanelColors.TEXT));
		box.add(PanelParts.row(rankIcon, names, null));

		JLabel points = PanelParts.label(view.getPoints(), PanelColors.TEXT, PanelParts.headingFont().deriveFont(POINTS_FONT_SIZE));
		JLabel unit = PanelParts.small("clan points", PanelColors.MUTED);
		unit.setVerticalAlignment(SwingConstants.BOTTOM);
		unit.setBorder(new EmptyBorder(0, 0, 4, 0));
		box.add(PanelParts.row(points, unit, null));
		if (view.getClanRanking() != null)
		{
			box.add(clanRankingRow(view.getClanRanking()));
		}

		box.add(PanelParts.row(null,
			PanelParts.textButton(accounts.heading(), PanelColors.MUTED, this::toggleAccounts),
			PanelParts.signButton(PanelIcons.fold(accountsOpen, PanelColors.MUTED), this::toggleAccounts)));
		if (accountsOpen)
		{
			JPanel list = PanelParts.stack(3);
			accounts.getEntries().forEach(entry -> list.add(accountRow(entry)));
			box.add(list);
		}
		return box;
	}

	private static JPanel clanRankingRow(ClanRankingView ranking)
	{
		boolean none = ranking.isNoPointsYet();
		JLabel line = PanelParts.small(ranking.getText(), none ? PanelColors.MUTED : PanelColors.TEXT);
		line.setIcon(PanelIcons.trophy(none ? PanelColors.MUTED : PanelColors.RANK_GOLD));
		line.setIconTextGap(6);
		return PanelParts.row(line, null, null);
	}

	private static JPanel accountRow(AccountList.Entry entry)
	{
		PanelParts.Row row = PanelParts.row(starColumn(entry.isMain()),
			PanelParts.small(entry.getName(), PanelColors.TEXT),
			PanelParts.small(entry.isMain() ? "main" : "alt", PanelColors.MUTED));
		row.setBorder(new EmptyBorder(3, 4, 3, 4));
		return entry.isCurrent() ? row.tinted(PanelColors.ACCENT_SOFT) : row;
	}

	// The alts keep the star's width free, so every name starts at the same place
	private static JComponent starColumn(boolean main)
	{
		if (main)
		{
			return PanelParts.sign(PanelIcons.star(PanelColors.RANK_GOLD));
		}
		return (JComponent) Box.createRigidArea(new Dimension(STAR_COLUMN, STAR_COLUMN));
	}

	private JPanel nextRankBox(RankBar bar, RankUp rankUp)
	{
		JPanel box = PanelParts.box();
		JLabel next = PanelParts.bold(bar.getNextRank());
		next.setIcon(icons.icon(view.getNextRankIconTitle(), NEXT_RANK_ICON_SIZE));
		next.setIconTextGap(8);
		box.add(PanelParts.row(null, PanelParts.boxTitle("Next rank"), next));
		box.add(new PanelParts.Bar(bar.getFraction(), bar.isReady() ? BarLook.GOOD : BarLook.ACCENT));

		JLabel from = PanelParts.small(bar.getFrom(), PanelColors.MUTED);
		from.setIcon(icons.icon(view.getMainRankIconTitle(), TICK_ICON_SIZE));
		JLabel need = PanelParts.withSignAfter(PanelParts.small(bar.getNeed(), PanelColors.MUTED), icons.icon(view.getNextRankIconTitle(), TICK_ICON_SIZE));
		box.add(PanelParts.row(from, null, need));

		if (!bar.getPointsToGo().isEmpty())
		{
			box.add(PanelParts.row(PanelParts.small(bar.getPointsToGo(), PanelColors.TEXT), PanelParts.small("points to go", PanelColors.MUTED), null));
		}
		if (!rankUp.getBarNote().isEmpty())
		{
			box.add(PanelParts.wrapped(rankUp.getBarNote(), PanelColors.TEXT, PanelParts.BOX_TEXT_WIDTH));
			addStats(box, rankUp);
		}
		return box;
	}

	private static void addStats(JPanel box, RankUp rankUp)
	{
		if (!rankUp.getStats().isEmpty())
		{
			box.add(PanelParts.wrapped(rankUp.getStats(), PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
		}
	}

	private JPanel readyBox(RankUp rankUp)
	{
		JPanel box = PanelParts.readyBox();
		box.add(readyBoxHeading(rankUp));
		box.add(PanelParts.wrapped(readyLine(rankUp), PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
		if (!rankUp.getReadyNote().isEmpty())
		{
			box.add(PanelParts.wrapped(rankUp.getReadyNote(), PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
			addStats(box, rankUp);
		}
		if (showsAskButton(rankUp))
		{
			box.add(PanelParts.row(askButton(rankUp), null, null));
		}
		return box;
	}

	private JLabel readyBoxHeading(RankUp rankUp)
	{
		if (rankUp.isRejected())
		{
			return PanelParts.label(REJECTED_HEADING, PanelColors.NEEDS_RED, PanelParts.headingFont());
		}
		JLabel heading = PanelParts.label(readyHeading(rankUp), PanelColors.GOOD_GREEN, PanelParts.headingFont());
		heading.setIcon(PanelIcons.readyTick(PanelColors.GOOD_GREEN, PanelColors.TICK_MARK));
		heading.setIconTextGap(7);
		return heading;
	}

	private String readyHeading(RankUp rankUp)
	{
		return isWaiting(rankUp) ? WAITING_HEADING : view.getAccounts().rankUpHeading();
	}

	private static String readyLine(RankUp rankUp)
	{
		if (rankUp.isRejected())
		{
			return STAFF_SAID + rankUp.getRejectReason();
		}
		return isWaiting(rankUp) ? WAITING_LINE : READY_LINE;
	}

	private static boolean isWaiting(RankUp rankUp)
	{
		return rankUp.getProgress() == RankUp.Progress.WAITING;
	}

	private static boolean showsAskButton(RankUp rankUp)
	{
		return rankUp.getButtonLabel() != null && rankUp.getProgress() != RankUp.Progress.WAITING;
	}

	private JButton askButton(RankUp rankUp)
	{
		boolean sending = rankUp.getProgress() == RankUp.Progress.SENDING;
		JButton ask = PanelParts.chip(sending ? SENDING_LABEL : rankUp.getButtonLabel(), ChipLook.LINK_IN_THE_READY_BOX, () -> askToRankUp.accept(rankUp));
		ask.setEnabled(!sending);
		ask.setToolTipText("Sends your rank-up request to staff, the answer shows in the game chat");
		return ask;
	}

	private JPanel yourPostsBox(List<WaitingPosts.YourPost> posts)
	{
		JPanel box = PanelParts.box();
		box.add(PanelParts.row(null, PanelParts.boxTitle("Your posts"),
			posts.isEmpty() ? null : PanelParts.small(String.valueOf(posts.size()), PanelColors.TEXT)));
		if (posts.isEmpty())
		{
			box.add(PanelParts.wrapped(NOTHING_WAITING, PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
			return box;
		}
		JPanel lines = PanelParts.stack(3);
		posts.stream().limit(allPostsShown ? posts.size() : POSTS_SHOWN).forEach(post -> lines.add(postRow(post)));
		box.add(lines);
		if (posts.size() > POSTS_SHOWN)
		{
			box.add(PanelParts.textButton(allPostsShown ? "Show fewer posts" : "Show all " + posts.size() + " posts",
				PanelColors.ACCENT, this::togglePosts));
		}
		return box;
	}

	private static JPanel recentDecisionsBox(List<StaffDecisions.Line> decisions)
	{
		JPanel box = PanelParts.box();
		box.add(PanelParts.boxTitle("Recent decisions"));
		if (decisions.isEmpty())
		{
			box.add(PanelParts.wrapped(NOBODY_REVIEWED, PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
			return box;
		}
		JPanel lines = PanelParts.stack(3);
		decisions.forEach(decision -> lines.add(decisionRow(decision)));
		box.add(lines);
		return box;
	}

	private static JPanel notSentBox(List<NotSentLine> notSent)
	{
		JPanel box = PanelParts.box();
		box.add(PanelParts.boxTitle("Not sent"));
		if (notSent.isEmpty())
		{
			box.add(PanelParts.wrapped(EVERYTHING_WENT_OUT, PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
			return box;
		}
		JPanel lines = PanelParts.stack(6);
		notSent.forEach(post -> lines.add(notSentRow(post)));
		box.add(lines);
		return box;
	}

	private static JPanel notSentRow(NotSentLine post)
	{
		JPanel row = PanelParts.stack(1);
		JLabel what = PanelParts.small(post.getWhat(), PanelColors.TEXT);
		what.setToolTipText(post.getWhat());
		JLabel when = post.getWhen().isEmpty() ? null : PanelParts.small(post.getWhen(), PanelColors.MUTED);
		row.add(PanelParts.row(null, what, when));
		row.add(PanelParts.wrapped(post.getReason(), PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
		return row;
	}

	private static JPanel closestToDoneBox(ClosestToDone closest)
	{
		JPanel box = PanelParts.box();
		box.add(PanelParts.boxTitle("Closest to done"));
		if (closest.getLines().isEmpty())
		{
			String line = emptyLine(closest.getEmpty());
			box.add(PanelParts.wrapped(line, PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
			return box;
		}
		JPanel lines = PanelParts.stack(8);
		closest.getLines().forEach(line -> lines.add(closestToDoneRow(line)));
		box.add(lines);
		return box;
	}

	private static JPanel biggestDropBox(BiggestDropView drop)
	{
		JPanel box = PanelParts.box();
		box.add(PanelParts.cutToFit(PanelParts.boxTitle(BIGGEST_DROP_TITLE), PanelParts.BOX_TEXT_WIDTH));
		if (drop.isEmpty())
		{
			box.add(PanelParts.wrapped(NO_BIGGEST_DROP, PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
			return box;
		}
		JLabel item = PanelParts.small(drop.getItem(), PanelColors.TEXT);
		item.setToolTipText(drop.getItem());
		JLabel value = PanelParts.small(drop.getValue(), PanelColors.RANK_GOLD);
		if (!drop.getShareNote().isEmpty())
		{
			value.setToolTipText(drop.getShareNote());
		}
		JPanel lines = PanelParts.stack(2);
		lines.add(PanelParts.row(null, item, value));
		lines.add(sourceAndDateLine(drop));
		box.add(lines);
		return box;
	}

	static JComponent sourceAndDateLine(BiggestDropView drop)
	{
		if (drop.getSource().isEmpty())
		{
			return PanelParts.small(drop.getDate(), PanelColors.MUTED);
		}
		JLabel source = PanelParts.small(drop.getSource(), PanelColors.MUTED);
		source.setToolTipText(drop.getSource());
		// BoxLayout takes width only from what may shrink, so the source is cut short and the date stays whole
		source.setMinimumSize(new Dimension(0, source.getPreferredSize().height));
		JPanel line = new JPanel();
		line.setLayout(new BoxLayout(line, BoxLayout.X_AXIS));
		line.setOpaque(false);
		line.add(source);
		line.add(PanelParts.small(drop.dateAfterSource(), PanelColors.MUTED));
		line.add(Box.createHorizontalGlue());
		return line;
	}

	private static String emptyLine(ClosestToDone.Empty empty)
	{
		switch (empty)
		{
			case TASKS_NOT_LOADED:
				return TASKS_NOT_LOADED;
			case NO_GOALS:
				return NO_GOALS;
			case ALL_DONE:
				return ALL_GOALS_DONE;
			case NO_STORED_TIME:
				return NO_STORED_TIME;
			case NO_LOG_PROGRESS_KNOWN:
				return NO_LOG_PROGRESS_KNOWN;
			case ONLY_TIMES_WITHIN_LIMIT:
				return ONLY_TIMES_WITHIN_LIMIT;
			default:
				return NO_PROGRESS_KNOWN;
		}
	}

	private static JPanel closestToDoneRow(ClosestToDone.Line line)
	{
		JPanel row = PanelParts.stack(3);
		JLabel name = PanelParts.small(line.getName(), PanelColors.TEXT);
		name.setToolTipText(line.getName());
		row.add(name);
		row.add(new PanelParts.Bar(line.getFraction(), BarLook.GOOD_THIN));
		row.add(PanelParts.row(PanelParts.small(line.getHave(), PanelColors.MUTED), null, PanelParts.small(line.getNeed(), PanelColors.MUTED)));
		return row;
	}

	private static JPanel decisionRow(StaffDecisions.Line decision)
	{
		JLabel title = PanelParts.small(decision.getLabel(), PanelColors.TEXT);
		title.setToolTipText(decision.getLabel());
		JLabel outcome = PanelParts.small(decision.getOutcome(), decision.isGain() ? PanelColors.GOOD_GREEN : PanelColors.MUTED);
		return PanelParts.row(decisionMark(decision.isGain()), title, outcome);
	}

	private static JLabel decisionMark(boolean gain)
	{
		JLabel mark = PanelParts.sign(gain ? PanelIcons.check(PanelColors.GOOD_GREEN) : PanelIcons.cross(PanelColors.NEEDS_RED));
		mark.getAccessibleContext().setAccessibleName(gain ? "Approved" : "Rejected");
		return mark;
	}

	private JPanel postRow(WaitingPosts.YourPost post)
	{
		return PanelParts.row(new PanelParts.Dot(post.getStage().getDot()), postTitle(post),
			new PanelParts.Pill(post.getPillText(), post.getStage().getPill()));
	}

	private JComponent postTitle(WaitingPosts.YourPost post)
	{
		if (post.getUrl() == null)
		{
			JLabel title = PanelParts.small(post.getLabel(), PanelColors.TEXT);
			title.setToolTipText(post.getHover());
			return title;
		}
		JComponent link = PanelParts.plainTipTextButton(post.getLabel(), PanelColors.TEXT, () -> openLink.accept(post.getUrl()));
		// The tab is rebuilt with every reply from the bot, and a focused link that disappears made the list jump
		link.setFocusable(false);
		link.setBorder(null);
		link.setToolTipText(post.getHover() + OPENS_THE_FORM);
		return link;
	}

	private JPanel categoriesBox(PointCategories categories)
	{
		JPanel box = PanelParts.box();
		box.add(PanelParts.boxTitle("Points by category"));
		JPanel lines = PanelParts.stack(3);
		categories.getEarning().forEach(line -> lines.add(categoryRow(line, line.isManual() ? PanelColors.MUTED : PanelColors.TEXT)));
		if (allCategoriesShown)
		{
			categories.getEmpty().forEach(line -> lines.add(categoryRow(line, PanelColors.FAINT)));
		}
		box.add(lines);
		if (!categories.getEmpty().isEmpty())
		{
			box.add(PanelParts.textButton(allCategoriesShown ? "Hide empty categories" : categories.showAllText(),
				PanelColors.ACCENT, this::toggleCategories));
		}
		return box;
	}

	private static JPanel categoryRow(PointCategories.Line line, Color color)
	{
		return PanelParts.row(null, PanelParts.small(line.getName(), color), PanelParts.small(line.getPoints(), color));
	}

	private void toggleAccounts()
	{
		accountsOpen = !accountsOpen;
		rebuild();
	}

	private void togglePosts()
	{
		allPostsShown = !allPostsShown;
		rebuild();
	}

	private void toggleCategories()
	{
		allCategoriesShown = !allCategoriesShown;
		rebuild();
	}
}
