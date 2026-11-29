package com.slayclan.panel;

import java.awt.Color;
import java.awt.Dimension;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

class MeTab extends JPanel
{
	private static final int RANK_ICON_SIZE = 26;
	private static final int NEXT_RANK_ICON_SIZE = 18;
	private static final int TICK_ICON_SIZE = 13;
	private static final int STAR_COLUMN = 10;
	private static final float POINTS_FONT_SIZE = 32f;
	private static final String READY_HEADING = "Ready to rank up";
	private static final String READY_LINE = "Your rank changes when staff approve your request.";

	private final Consumer<String> openLink;
	private PanelView view;
	private RankIcons icons;
	private boolean accountsOpen;
	private boolean allCategoriesShown;

	MeTab(Consumer<String> openLink)
	{
		this.openLink = openLink;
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
		names.add(withNote(PanelParts.bold(accounts.getRankName()), accounts.getRankNote()));
		names.add(withNote(PanelParts.small(accounts.getWho(), PanelColors.TEXT), accounts.getWhoNote()));
		box.add(PanelParts.row(rankIcon, names, null));

		JLabel points = PanelParts.label(view.getPoints(), PanelColors.TEXT, FontManager.getRunescapeBoldFont().deriveFont(POINTS_FONT_SIZE));
		JLabel unit = PanelParts.small("clan points", PanelColors.MUTED);
		unit.setVerticalAlignment(SwingConstants.BOTTOM);
		unit.setBorder(new EmptyBorder(0, 0, 4, 0));
		box.add(PanelParts.row(points, unit, null));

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

	private static JPanel withNote(JLabel main, String note)
	{
		return PanelParts.row(main, note.isEmpty() ? null : PanelParts.small((PanelText.SEPARATOR + note).trim(), PanelColors.MUTED), null);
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
		box.add(PanelParts.row(null, PanelParts.small("Next rank", PanelColors.MUTED), next));
		box.add(bar.isReady() ? PanelParts.goodBar(bar.getFraction(), 10) : PanelParts.accentBar(bar.getFraction(), 10));

		JLabel from = PanelParts.small(bar.getFrom(), PanelColors.MUTED);
		from.setIcon(icons.icon(view.getRankIconTitle(), TICK_ICON_SIZE));
		JLabel need = PanelParts.withSignAfter(PanelParts.small(bar.getNeed(), PanelColors.MUTED), icons.icon(view.getNextRankIconTitle(), TICK_ICON_SIZE));
		box.add(PanelParts.row(from, null, need));

		if (!bar.getPointsToGo().isEmpty())
		{
			box.add(PanelParts.row(PanelParts.small(bar.getPointsToGo(), PanelColors.TEXT), PanelParts.small("points to go", PanelColors.MUTED), null));
		}
		if (!rankUp.getBarNote().isEmpty())
		{
			box.add(PanelParts.wrapped(rankUp.getBarNote(), PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
		}
		return box;
	}

	private JPanel readyBox(RankUp rankUp)
	{
		JPanel box = PanelParts.readyBox();
		JLabel heading = PanelParts.label(READY_HEADING, PanelColors.GOOD_GREEN, FontManager.getRunescapeBoldFont());
		heading.setIcon(PanelIcons.readyTick(PanelColors.GOOD_GREEN, PanelColors.TICK_MARK));
		heading.setIconTextGap(7);
		box.add(heading);
		box.add(PanelParts.wrapped(READY_LINE, PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
		if (!rankUp.getReadyNote().isEmpty())
		{
			box.add(PanelParts.wrapped(rankUp.getReadyNote(), PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
		}
		if (rankUp.getButtonLabel() != null)
		{
			box.add(PanelParts.row(
				PanelParts.linkChip(rankUp.getButtonLabel(), PanelColors.READY_EDGE, () -> openLink.accept(rankUp.getButtonUrl())), null, null));
		}
		return box;
	}

	private JPanel categoriesBox(PointCategories categories)
	{
		JPanel box = PanelParts.box();
		box.add(PanelParts.small("Where your points come from", PanelColors.MUTED));
		JPanel lines = PanelParts.stack(3);
		categories.getEarning().forEach(line -> lines.add(categoryRow(line, line.isManual() ? PanelColors.MUTED : PanelColors.TEXT)));
		if (allCategoriesShown)
		{
			categories.getEmpty().forEach(line -> lines.add(categoryRow(line, PanelColors.FAINT)));
		}
		box.add(lines);
		if (!categories.getEmpty().isEmpty())
		{
			box.add(PanelParts.textButton(allCategoriesShown ? "Show only what gave points" : categories.showAllText(),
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

	private void toggleCategories()
	{
		allCategoriesShown = !allCategoriesShown;
		rebuild();
	}
}
