package com.slayclan.panel;

import com.slayclan.buyin.UnansweredTrade;
import com.slayclan.buyin.WaitingTrades;
import java.awt.Color;
import java.awt.Dimension;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import net.runelite.client.ui.DynamicGridLayout;

/** It shows and links. Every staff decision stays in Discord; the only action here is answering one's own trades. */
class StaffTab extends JPanel
{
	static final String NOTHING_WAITS = "Nothing waits for staff";
	private static final String WAITS_FOR_YOU = "Waits for you";
	private static final String WAITS_FOR_YOU_SPOKEN = "waits for you";
	static final String OPEN_IN_DISCORD = "Open in Discord";
	private static final String OPENS_IN_DISCORD = ", opens the post in Discord";
	private static final int NUMBER_COLUMN = 14;
	private static final int INSET_PADDING = 6;

	private final Consumer<String> openLink;
	private final Set<String> openRows;
	private StaffView view;
	private WaitingTrades trades = WaitingTrades.NONE;
	private Consumer<UnansweredTrade> answerTrade = trade ->
	{
	};

	/** @param openRows the lists and queues folded out, kept by the caller so they stay open for as long as the client runs */
	StaffTab(Consumer<String> openLink, Set<String> openRows)
	{
		this.openLink = openLink;
		this.openRows = openRows;
		setLayout(new DynamicGridLayout(0, 1, 0, 10));
		setOpaque(false);
	}

	/** An answer equal to the one shown leaves the tab as it is, so the keyboard focus and an open tooltip stay. */
	void show(StaffView view)
	{
		if (Objects.equals(view, this.view))
		{
			return;
		}
		this.view = view;
		if (view != null)
		{
			openRows.retainAll(keysOf(view));
		}
		rebuild();
	}

	void showTrades(WaitingTrades trades, Consumer<UnansweredTrade> answerTrade)
	{
		this.answerTrade = answerTrade;
		if (!trades.equals(this.trades))
		{
			this.trades = trades;
			rebuild();
		}
	}

	private static Set<String> keysOf(StaffView view)
	{
		Set<String> keys = new HashSet<>();
		view.getLists().forEach(list -> keys.add(list.getKey()));
		view.getQueues().forEach(queue -> keys.add(queue.getKey()));
		return keys;
	}

	private void rebuild()
	{
		removeAll();
		if (view != null)
		{
			addBoxes();
		}
		revalidate();
		repaint();
	}

	private void addBoxes()
	{
		if (hasBuyInsOfTheirOwn())
		{
			add(yourBuyInsBox());
		}
		if (view.getClanCash() != null)
		{
			add(clanCashBox(view.getClanCash()));
		}
		if (!view.getLists().isEmpty())
		{
			add(listsBox(view.getLists()));
		}
		add(waitingBox(view.getQueues()));
	}

	private boolean hasBuyInsOfTheirOwn()
	{
		return !trades.getTrades().isEmpty() || !view.getHolding().isEmpty() || !view.getToPay().isEmpty();
	}

	private JPanel yourBuyInsBox()
	{
		JPanel box = PanelParts.box();
		box.add(heading("Your trades", "", hasOwnActionWaiting()));
		if (!trades.getTrades().isEmpty())
		{
			UnansweredTradesBox.addTo(box, trades, trade -> answerTrade.accept(trade));
		}
		JPanel lines = PanelParts.stack(3);
		view.getHolding().forEach(line -> lines.add(amountRow(line, PanelColors.TEXT)));
		view.getToPay().forEach(line -> lines.add(amountRow(line, PanelColors.WAIT_YELLOW)));
		if (lines.getComponentCount() > 0)
		{
			box.add(lines);
		}
		return box;
	}

	private boolean hasOwnActionWaiting()
	{
		return !trades.getTrades().isEmpty() || !view.getToPay().isEmpty();
	}

	private static JComponent waitingDot(boolean waits)
	{
		if (!waits)
		{
			return null;
		}
		PanelParts.Dot dot = new PanelParts.Dot(PanelColors.WAIT_YELLOW);
		dot.setToolTipText(WAITS_FOR_YOU);
		dot.getAccessibleContext().setAccessibleDescription(WAITS_FOR_YOU);
		return dot;
	}

	private static JPanel clanCashBox(StaffView.ClanCash cash)
	{
		JPanel box = PanelParts.box();
		box.add(heading("Clan cash", cash.getTotal(), false));
		if (!cash.getHolders().isEmpty())
		{
			JPanel lines = PanelParts.stack(3);
			cash.getHolders().forEach(holder -> lines.add(amountRow(holder, holder.isOwn() ? PanelColors.RANK_GOLD : PanelColors.TEXT)));
			box.add(lines);
		}
		return box;
	}

	private JPanel listsBox(List<StaffView.OpenList> lists)
	{
		JPanel box = PanelParts.box();
		box.add(heading("Buy-in and payout lists", lists.size() + " open", view.isAListWaitingForApproval()));
		lists.stream().filter(StaffView.OpenList::isOfUnknownKind).forEach(list -> box.add(listRows(list)));
		addGroup(box, "Buy-ins", lists.stream().filter(StaffView.OpenList::isBuyIns).collect(Collectors.toList()));
		addGroup(box, "Payouts", lists.stream().filter(StaffView.OpenList::isPayouts).collect(Collectors.toList()));
		return box;
	}

	private void addGroup(JPanel box, String heading, List<StaffView.OpenList> lists)
	{
		if (!lists.isEmpty())
		{
			box.add(subHeading(heading));
			lists.forEach(list -> box.add(listRows(list)));
		}
	}

	private JPanel listRows(StaffView.OpenList list)
	{
		JPanel rows = PanelParts.stack(3);
		Fold fold = new Fold(list.getKey(), list.getTitle(), rows, () -> foldedOutList(list), list.isWaitsForApproval());
		rows.add(fold.header(null, list.getState().isEmpty() ? null : new PanelParts.Pill(list.getState(), list.getStateLook())));
		if (!list.getPotAndSummary().isEmpty())
		{
			rows.add(cut(list.getPotAndSummary(), PanelColors.MUTED));
		}
		list.getWarnings().forEach(warning -> rows.add(PanelParts.wrapped(warning, PanelColors.NEEDS_RED, PanelParts.BOX_TEXT_WIDTH)));
		fold.showBodyIfOpen();
		return rows;
	}

	private JPanel foldedOutList(StaffView.OpenList list)
	{
		JPanel body = foldedOut();
		list.getRows().forEach(row -> body.add(numberedRow(row)));
		if (!list.getHoldings().isEmpty())
		{
			body.add(subHeading("Holding"));
			list.getHoldings().forEach(holding -> body.add(amountRow(holding, PanelColors.TEXT)));
		}
		if (!list.getTotal().isEmpty())
		{
			JPanel total = PanelParts.row(null, PanelParts.bold("Total"), PanelParts.bold(list.getTotal()));
			total.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, PanelColors.LINE), new EmptyBorder(3, 0, 0, 0)));
			body.add(total);
		}
		if (!list.getPayLines().isEmpty())
		{
			body.add(subHeading("Who pays whom"));
			list.getPayLines().forEach(line -> body.add(cut(line, PanelColors.TEXT)));
		}
		if (!list.getAfter().isEmpty())
		{
			body.add(subHeading("After the payouts"));
			list.getAfter().forEach(holding -> body.add(amountRow(holding, PanelColors.TEXT)));
		}
		if (list.getLink() != null)
		{
			body.add(PanelParts.row(PanelParts.linkChip(OPEN_IN_DISCORD, ChipLook.LINK, () -> openLink.accept(list.getLink())), null, null));
		}
		return body;
	}

	private static JPanel numberedRow(StaffView.Row row)
	{
		JLabel number = PanelParts.small(row.isPaid() ? "" : row.getNumber(), PanelColors.MUTED);
		number.setIcon(row.isPaid() ? PanelIcons.check(PanelColors.GOOD_GREEN) : null);
		number.setPreferredSize(new Dimension(NUMBER_COLUMN, number.getPreferredSize().height));
		JLabel text = cut(row.getText(), row.isPaid() ? PanelColors.MUTED : PanelColors.TEXT);
		text.setToolTipText(row.getTooltip());
		JLabel amount = PanelParts.small(row.getAmount(), row.isPaid() ? PanelColors.MUTED : PanelColors.TEXT);
		if (row.isPaid())
		{
			text.setFont(PanelParts.struckThrough(text.getFont()));
			amount.setFont(PanelParts.struckThrough(amount.getFont()));
		}
		return PanelParts.row(number, text, amount);
	}

	private JPanel waitingBox(List<StaffView.Queue> queues)
	{
		JPanel box = PanelParts.box();
		int waiting = queues.stream().mapToInt(StaffView.Queue::getCount).sum();
		box.add(heading("Waiting for staff", waiting == 0 ? "" : String.valueOf(waiting), waiting > 0));
		if (queues.isEmpty())
		{
			box.add(PanelParts.wrapped(NOTHING_WAITS, PanelColors.MUTED, PanelParts.BOX_TEXT_WIDTH));
		}
		queues.forEach(queue -> box.add(queueRows(queue)));
		return box;
	}

	private JPanel queueRows(StaffView.Queue queue)
	{
		JPanel rows = PanelParts.stack(3);
		Fold fold = new Fold(queue.getKey(), queue.getLabel(), rows, () -> foldedOutQueue(queue), true);
		rows.add(fold.header(String.valueOf(queue.getCount()), null));
		fold.showBodyIfOpen();
		return rows;
	}

	private JPanel foldedOutQueue(StaffView.Queue queue)
	{
		JPanel body = foldedOut();
		queue.getPosts().forEach(post -> body.add(PanelParts.row(null, postTitle(post), PanelParts.small(post.getWaited(), PanelColors.MUTED))));
		if (queue.getNotListed() > 0)
		{
			body.add(PanelParts.small(queue.getNotListed() + " more in Discord", PanelColors.MUTED));
		}
		return body;
	}

	private JComponent postTitle(StaffView.Post post)
	{
		if (post.getLink() == null)
		{
			return cut(post.getLabel(), PanelColors.TEXT);
		}
		JButton link = PanelParts.plainTipTextButton(post.getLabel(), PanelColors.TEXT, () -> openLink.accept(post.getLink()));
		link.setBorder(null);
		link.setToolTipText(post.getLabel() + OPENS_IN_DISCORD);
		return link;
	}

	/**
	 * The title and the fold arrow both fold the rows under it out and in. Only the title takes a tab stop, and the
	 * rows change in place, so the title keeps the keyboard focus.
	 */
	private final class Fold
	{
		private final String key;
		private final String title;
		private final JPanel rows;
		private final Supplier<JComponent> body;
		private final JButton name;
		private final JButton arrow;
		private final boolean waits;
		private JComponent shownBody;

		Fold(String key, String title, JPanel rows, Supplier<JComponent> body, boolean waits)
		{
			this.key = key;
			this.title = title;
			this.rows = rows;
			this.body = body;
			this.waits = waits;
			name = PanelParts.plainTipTextButton(title, PanelColors.TEXT, this::toggle);
			name.setToolTipText(title);
			arrow = PanelParts.signButton(null, this::toggle);
			arrow.setFocusable(false);
			showWhetherOpen();
		}

		JPanel header(String count, JComponent chip)
		{
			if (count != null)
			{
				arrow.setText(count);
				arrow.setHorizontalTextPosition(SwingConstants.LEFT);
				arrow.setIconTextGap(PanelParts.ROW_GAP);
			}
			name.setMinimumSize(new Dimension(0, name.getPreferredSize().height));
			return PanelParts.row(waitingDot(waits), name, chip == null ? arrow : PanelParts.row(chip, null, arrow));
		}

		void showBodyIfOpen()
		{
			if (isOpen())
			{
				shownBody = body.get();
				rows.add(shownBody);
			}
		}

		private void toggle()
		{
			if (openRows.remove(key))
			{
				rows.remove(shownBody);
				shownBody = null;
			}
			else
			{
				openRows.add(key);
				showBodyIfOpen();
			}
			showWhetherOpen();
			rows.revalidate();
			rows.repaint();
		}

		private void showWhetherOpen()
		{
			String action = (isOpen() ? "Fold in " : "Fold out ") + title;
			arrow.setIcon(PanelIcons.fold(isOpen(), PanelColors.MUTED));
			arrow.setToolTipText(action);
			arrow.getAccessibleContext().setAccessibleName(action);
			name.getAccessibleContext().setAccessibleDescription(waits ? action + ", " + WAITS_FOR_YOU_SPOKEN : action);
		}

		private boolean isOpen()
		{
			return openRows.contains(key);
		}
	}

	private static JPanel foldedOut()
	{
		JPanel body = new JPanel(new DynamicGridLayout(0, 1, 0, 3));
		body.setOpaque(true);
		body.setBackground(PanelColors.INSET_FILL);
		body.setBorder(new CompoundBorder(new LineBorder(PanelColors.INSET_EDGE), new EmptyBorder(INSET_PADDING, INSET_PADDING, INSET_PADDING, INSET_PADDING)));
		return body;
	}

	private static JPanel heading(String title, String count, boolean waits)
	{
		JLabel text = PanelParts.boxTitle(title);
		if (waits)
		{
			text.getAccessibleContext().setAccessibleDescription(WAITS_FOR_YOU_SPOKEN);
		}
		return PanelParts.row(waitingDot(waits), text, count.isEmpty() ? null : PanelParts.small(count, PanelColors.TEXT));
	}

	private static JLabel subHeading(String title)
	{
		JLabel heading = PanelParts.small(title, PanelColors.MUTED);
		heading.setBorder(new EmptyBorder(4, 0, 0, 0));
		return heading;
	}

	private static JPanel amountRow(StaffView.Line line, Color color)
	{
		return PanelParts.row(null, cut(line.getText(), color), PanelParts.small(line.getAmount(), color));
	}

	/** Swing cuts a label that does not fit with an ellipsis, so the tooltip keeps the whole text. */
	private static JLabel cut(String text, Color color)
	{
		JLabel label = PanelParts.small(text, color);
		label.setToolTipText(text);
		label.setMinimumSize(new Dimension(0, label.getPreferredSize().height));
		return label;
	}
}
