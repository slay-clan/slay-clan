package com.slayclan.panel;

import java.awt.Color;
import java.awt.Dimension;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;

class EventsTab extends JPanel
{
	private static final int ICON_SIZE = 18;
	private static final int PLACE_WIDTH = 18;
	private static final Color[] PLACE_COLORS = {PanelColors.TEXT, PanelColors.RANK_GOLD, PanelColors.MEDAL_SILVER, PanelColors.MEDAL_BRONZE};
	private static final String NO_EVENTS = "No clan events are running.";

	private final Consumer<String> openLink;

	EventsTab(Consumer<String> openLink)
	{
		this.openLink = openLink;
		setLayout(new DynamicGridLayout(0, 1, 0, 10));
		setOpaque(false);
	}

	void show(PanelView view, RankIcons icons)
	{
		removeAll();
		List<EventCard> events = view.getEvents();
		if (events.isEmpty())
		{
			add(PanelParts.noteBox(NO_EVENTS));
		}
		events.forEach(event -> add(eventBox(event, icons)));
		revalidate();
		repaint();
	}

	private JPanel eventBox(EventCard event, RankIcons icons)
	{
		JPanel box = PanelParts.box();
		box.add(header(event, icons));
		if (!event.getSubtitle().isEmpty())
		{
			box.add(PanelParts.small(event.getSubtitle(), PanelColors.MUTED));
		}
		if (!event.getRows().isEmpty())
		{
			box.add(standings(event.getRows()));
		}
		if (event.getMinimum() != null)
		{
			box.add(new PanelParts.Bar(event.getMinimum().getFraction(), BarLook.GOOD));
			box.add(minimumLine(event.getMinimum()));
		}
		if (!event.getDropBonus().isEmpty())
		{
			box.add(PanelParts.small(event.getDropBonus(), PanelColors.RANK_GOLD));
		}
		if (!event.getNote().isEmpty())
		{
			box.add(PanelParts.small(event.getNote(), PanelColors.MUTED));
		}
		if (!event.getLinks().isEmpty())
		{
			box.add(links(event.getLinks()));
		}
		return box;
	}

	private static JPanel header(EventCard event, RankIcons icons)
	{
		JLabel label = PanelParts.bold(event.getLabel());
		label.setIcon(eventSign(event, icons));
		label.setIconTextGap(8);
		PanelParts.Pill pill = new PanelParts.Pill(event.getPill(), event.isRunning() ? PillLook.LIVE : PillLook.QUIET);
		if (event.getName().isEmpty())
		{
			return PanelParts.row(null, label, pill);
		}
		return PanelParts.row(label, PanelParts.small(event.getName(), PanelColors.MUTED), pill);
	}

	private static Icon eventSign(EventCard event, RankIcons icons)
	{
		return Optional.ofNullable(icons.icon(event.getIconTitle(), ICON_SIZE)).orElseGet(() -> PanelIcons.trophy(PanelColors.RANK_GOLD, ICON_SIZE));
	}

	// Every other line is shaded as in the design, counted over the lines as drawn, the gap line included
	private static JPanel standings(List<EventCard.Row> rows)
	{
		JPanel standings = PanelParts.stack(3);
		for (int line = 0; line < rows.size(); line++)
		{
			EventCard.Row row = rows.get(line);
			standings.add(row.isGap() ? PanelParts.sign(PanelIcons.placesLeftOut(PanelColors.MUTED)) : placeRow(row, line % 2 == 0));
		}
		return standings;
	}

	private static JComponent placeRow(EventCard.Row row, boolean shaded)
	{
		JLabel place = PanelParts.small(row.getPlace(), PLACE_COLORS[row.getMedal()]);
		place.setHorizontalAlignment(SwingConstants.CENTER);
		place.setPreferredSize(new Dimension(PLACE_WIDTH, place.getPreferredSize().height));
		PanelParts.Row line = PanelParts.row(place, PanelParts.small(row.getName(), PanelColors.TEXT), PanelParts.small(row.getScore(), PanelColors.TEXT));
		line.setBorder(new EmptyBorder(3, 4, 3, 4));
		if (row.isOwn())
		{
			return line.tinted(PanelColors.ACCENT_SOFT).outlined(PanelColors.ACCENT);
		}
		return shaded ? line.tinted(PanelColors.ROW_SHADE) : line;
	}

	private static JLabel minimumLine(EventCard.Minimum minimum)
	{
		if (!minimum.isReached())
		{
			JLabel text = PanelParts.small(minimum.getText(), PanelColors.MUTED);
			text.setHorizontalAlignment(SwingConstants.RIGHT);
			return text;
		}
		JLabel text = PanelParts.withSignAfter(PanelParts.small(minimum.getText(), PanelColors.GOOD_GREEN), PanelIcons.check(PanelColors.GOOD_GREEN));
		text.setHorizontalAlignment(SwingConstants.RIGHT);
		return text;
	}

	private JPanel links(List<EventCard.Link> links)
	{
		JPanel row = new JPanel(new WrappingRow(PanelParts.BOX_TEXT_WIDTH, 6, 6));
		row.setOpaque(false);
		links.forEach(link -> row.add(PanelParts.linkChip(link.getLabel(), ChipLook.LINK, () -> openLink.accept(link.getUrl()))));
		return row;
	}
}
