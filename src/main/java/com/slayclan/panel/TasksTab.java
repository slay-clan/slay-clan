package com.slayclan.panel;

import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;

class TasksTab extends JPanel
{
	private static final int SUB_INDENT = 20;
	private static final int TASK_SIDE_PADDING = 4;
	private static final String NOT_LOADED = "The clan's task list has not loaded yet. It loads at login when Enable posting is on and the Clan config URL is set.";

	private Map<String, TaskList.Tier> tiers = Map.of();
	private String selectedTier;

	TasksTab()
	{
		setLayout(new DynamicGridLayout(0, 1, 0, 10));
		setOpaque(false);
	}

	void show(PanelView view)
	{
		tiers = view.getTiers();
		rebuild();
	}

	private void rebuild()
	{
		removeAll();
		if (tiers.isEmpty())
		{
			add(PanelParts.noteBox(NOT_LOADED));
		}
		else
		{
			if (!tiers.containsKey(selectedTier))
			{
				selectedTier = tiers.keySet().iterator().next();
			}
			add(tierChips());
			add(tierBox(tiers.get(selectedTier)));
		}
		revalidate();
		repaint();
	}

	private JPanel tierChips()
	{
		JPanel chips = new JPanel(new WrappingRow(PanelParts.CONTENT_WIDTH, 4));
		chips.setOpaque(false);
		tiers.keySet().forEach(tier -> chips.add(chip(tier)));
		return chips;
	}

	private JButton chip(String tier)
	{
		if (tier.equals(selectedTier))
		{
			return PanelParts.chip(tier, PanelColors.RANK_GOLD, PanelColors.ACCENT, PanelColors.ACCENT_SOFT, () -> select(tier));
		}
		return PanelParts.chip(tier, PanelColors.TEXT, PanelColors.LINE, PanelColors.BOX, () -> select(tier));
	}

	private void select(String tier)
	{
		selectedTier = tier;
		rebuild();
	}

	private static JPanel tierBox(TaskList.Tier tier)
	{
		JPanel box = PanelParts.box();
		box.add(PanelParts.row(PanelParts.small(tier.getKind(), PanelColors.MUTED), null, PanelParts.small(tier.getSummary(), PanelColors.MUTED)));
		JPanel tasks = PanelParts.stack(0);
		List<TaskList.Row> rows = tier.getRows();
		for (int index = 0; index < rows.size(); index++)
		{
			tasks.add(taskPanel(rows.get(index), index == rows.size() - 1));
		}
		box.add(tasks);
		return box;
	}

	private static JPanel taskPanel(TaskList.Row row, boolean last)
	{
		JPanel task = PanelParts.stack(4);
		task.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 0, last ? 0 : 1, 0, PanelColors.DIVIDER),
			new EmptyBorder(6, TASK_SIDE_PADDING, 6, TASK_SIDE_PADDING)));
		task.add(PanelParts.row(new PanelParts.Tick(row.isDone()), PanelParts.small(row.getName(), PanelColors.TEXT),
			PanelParts.small(row.getTrailing(), PanelColors.MUTED)));

		JPanel sub = PanelParts.stack(3);
		sub.setBorder(new EmptyBorder(0, SUB_INDENT, 0, 0));
		if (!row.getDescription().isEmpty())
		{
			sub.add(PanelParts.wrapped(row.getDescription(), PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH - SUB_INDENT - 2 * TASK_SIDE_PADDING));
		}
		if (row.getBar() != null)
		{
			sub.add(PanelParts.goodBar(row.getBar().getFraction(), 6));
			sub.add(PanelParts.row(PanelParts.small(row.getBar().getHave(), PanelColors.MUTED), null,
				PanelParts.small(row.getBar().getNeed(), PanelColors.MUTED)));
		}
		if (row.getBest() != null)
		{
			String best = row.getBest().getText();
			sub.add(PanelParts.row(row.getBest().isWithinLimit() ? PanelParts.livePill(best) : PanelParts.quietPill(best), null, null));
		}
		if (sub.getComponentCount() > 0)
		{
			task.add(sub);
		}
		return task;
	}
}
