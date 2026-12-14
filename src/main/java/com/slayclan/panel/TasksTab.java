package com.slayclan.panel;

import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;

class TasksTab extends JPanel
{
	private static final int SUB_INDENT = 20;
	private static final int TASK_SIDE_PADDING = 4;
	private static final String NOT_LOADED = "The clan's task list has not loaded yet. It loads at login when Enable posting is on and the Clan config URL is set.";

	private static final String ALL_DONE = "All done in this tier";
	private static final String HIDE_DONE = "Hide completed tasks";
	private static final String SHOW_DONE = "Show completed tasks";

	private final BooleanSupplier hidesDone;
	private final Consumer<Boolean> rememberHidesDone;
	private Map<String, TaskList.Tier> tiers = Map.of();
	private String selectedTier;

	TasksTab(BooleanSupplier hidesDone, Consumer<Boolean> rememberHidesDone)
	{
		this.hidesDone = hidesDone;
		this.rememberHidesDone = rememberHidesDone;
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
		JPanel chips = new JPanel(new WrappingRow(PanelParts.CONTENT_WIDTH, 4, 6));
		chips.setOpaque(false);
		tiers.keySet().forEach(tier -> chips.add(chip(tier)));
		return chips;
	}

	private JButton chip(String tier)
	{
		return PanelParts.chip(tier, tier.equals(selectedTier) ? ChipLook.SELECTED : ChipLook.PLAIN, () -> select(tier));
	}

	private void select(String tier)
	{
		selectedTier = tier;
		rebuild();
	}

	private JButton hideDoneEye()
	{
		boolean hidden = hidesDone.getAsBoolean();
		return hidden
			? PanelParts.iconButton(PanelIcons.eyeSlashed(ChipLook.SELECTED.getOutline()), SHOW_DONE, this::flipHideDone)
			: PanelParts.iconButton(PanelIcons.eye(PanelColors.MUTED), HIDE_DONE, this::flipHideDone);
	}

	private void flipHideDone()
	{
		rememberHidesDone.accept(!hidesDone.getAsBoolean());
		rebuild();
	}

	private JPanel tierBox(TaskList.Tier tier)
	{
		JPanel box = PanelParts.box();
		JComponent left = hasOneTimeTasks(tier) ? hideDoneEye() : null;
		box.add(PanelParts.row(left, summaryLabel(tier), null));
		List<TaskList.Row> rows = visibleRows(tier);
		if (rows.isEmpty())
		{
			box.add(PanelParts.small(ALL_DONE, PanelColors.MUTED));
			return box;
		}
		JPanel tasks = PanelParts.stack(0);
		for (int index = 0; index < rows.size(); index++)
		{
			tasks.add(taskPanel(rows.get(index), index == rows.size() - 1));
		}
		box.add(tasks);
		return box;
	}

	private static JLabel summaryLabel(TaskList.Tier tier)
	{
		JLabel summary = PanelParts.small(tier.getSummary(), PanelColors.MUTED);
		summary.setHorizontalAlignment(SwingConstants.RIGHT);
		summary.setToolTipText(tier.getSummary());
		return summary;
	}

	private List<TaskList.Row> visibleRows(TaskList.Tier tier)
	{
		if (!hidesDone.getAsBoolean())
		{
			return tier.getRows();
		}
		return tier.getRows().stream().filter(row -> !isDoneOneTimeTask(row)).collect(Collectors.toList());
	}

	private static boolean isDoneOneTimeTask(TaskList.Row row)
	{
		return row.isDone() && !row.isRepeatable();
	}

	private static boolean hasOneTimeTasks(TaskList.Tier tier)
	{
		return tier.getRows().stream().anyMatch(row -> !row.isRepeatable());
	}

	private static JPanel taskPanel(TaskList.Row row, boolean last)
	{
		JPanel task = PanelParts.stack(4);
		task.setBorder(BorderFactory.createCompoundBorder(
			last ? BorderFactory.createEmptyBorder() : new DividerLine(PanelColors.DIVIDER),
			new EmptyBorder(10, TASK_SIDE_PADDING, 10, TASK_SIDE_PADDING)));
		JLabel name = PanelParts.small(row.getName(), PanelColors.TEXT);
		name.setToolTipText(row.getName());
		task.add(PanelParts.row(new PanelParts.Tick(row.isDone()), name, PanelParts.small(row.getTrailing(), PanelColors.MUTED)));

		JPanel sub = PanelParts.stack(3);
		sub.setBorder(new EmptyBorder(0, SUB_INDENT, 0, 0));
		if (!row.getDescription().isEmpty())
		{
			sub.add(PanelParts.wrapped(row.getDescription(), PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH - SUB_INDENT - 2 * TASK_SIDE_PADDING));
		}
		if (row.getBar() != null)
		{
			sub.add(new PanelParts.Bar(row.getBar().getFraction(), BarLook.GOOD_THIN));
			sub.add(PanelParts.row(PanelParts.small(row.getBar().getHave(), PanelColors.MUTED), null,
				PanelParts.small(row.getBar().getNeed(), PanelColors.MUTED)));
		}
		if (row.getBest() != null)
		{
			String best = row.getBest().getText();
			sub.add(PanelParts.row(new PanelParts.Pill(best, row.getBest().isWithinLimit() ? PillLook.LIVE : PillLook.QUIET), null, null));
		}
		if (sub.getComponentCount() > 0)
		{
			task.add(sub);
		}
		return task;
	}
}
