package com.slayclan.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

final class PanelParts
{
	static final int CONTENT_WIDTH = PluginPanel.PANEL_WIDTH - 2 * PluginPanel.BORDER_OFFSET;
	private static final int BOX_PADDING = 10;
	static final int BOX_TEXT_WIDTH = CONTENT_WIDTH - 2 * BOX_PADDING;
	private static final int BOX_CORNER = 3;
	private static final int CHIP_CORNER = 4;

	private PanelParts()
	{
	}

	/**
	 * Every text from the clan config or the bot goes through here or {@link #wrapped}: a Swing label would
	 * otherwise render a text starting with an html tag, and could be made to load pictures from another site.
	 */
	static JLabel label(String text, Color color, Font font)
	{
		JLabel label = new JLabel(text);
		label.putClientProperty("html.disable", Boolean.TRUE);
		label.setForeground(color);
		label.setFont(font);
		return label;
	}

	static JLabel small(String text, Color color)
	{
		return label(text, color, FontManager.getRunescapeSmallFont());
	}

	static JLabel bold(String text)
	{
		return label(text, PanelColors.TEXT, FontManager.getRunescapeBoldFont());
	}

	/** A label with its sign after the text, as in "Wise Old Man" followed by the link arrow. */
	static JLabel withSignAfter(JLabel label, Icon sign)
	{
		label.setIcon(sign);
		label.setHorizontalTextPosition(SwingConstants.LEFT);
		return label;
	}

	static JLabel sign(Icon sign)
	{
		JLabel label = new JLabel(sign);
		label.setHorizontalAlignment(SwingConstants.CENTER);
		return label;
	}

	static JTextArea wrapped(String text, Color color, int width)
	{
		JTextArea area = new JTextArea(text);
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setEditable(false);
		area.setFocusable(false);
		area.setOpaque(false);
		area.setBorder(null);
		area.setFont(FontManager.getRunescapeSmallFont());
		area.setForeground(color);
		// The preferred height only counts the wrapped lines once the width is known
		area.setSize(width, Short.MAX_VALUE);
		return area;
	}

	static JPanel box()
	{
		return new Rounded(PanelColors.BOX, null, 8);
	}

	static JPanel readyBox()
	{
		return new Rounded(PanelColors.READY_FILL, PanelColors.READY_EDGE, 6);
	}

	static JPanel noteBox(String note)
	{
		JPanel box = box();
		box.add(wrapped(note, PanelColors.MUTED, BOX_TEXT_WIDTH));
		return box;
	}

	static JPanel stack(int gap)
	{
		JPanel stack = new JPanel(new DynamicGridLayout(0, 1, 0, gap));
		stack.setOpaque(false);
		return stack;
	}

	static Row row(JComponent left, JComponent middle, JComponent right)
	{
		Row row = new Row();
		if (left != null)
		{
			row.add(left, BorderLayout.WEST);
		}
		if (middle != null)
		{
			row.add(middle, BorderLayout.CENTER);
		}
		if (right != null)
		{
			row.add(right, BorderLayout.EAST);
		}
		return row;
	}

	static JButton textButton(String text, Color color, Runnable onClick)
	{
		return plain(new JButton(text), color, onClick);
	}

	static JButton signButton(Icon sign, Runnable onClick)
	{
		JButton button = plain(new JButton(sign), PanelColors.MUTED, onClick);
		button.setHorizontalAlignment(SwingConstants.RIGHT);
		return button;
	}

	static JButton chip(String text, Color color, Color outline, Color fill, Runnable onClick)
	{
		JButton chip = plain(new Filled(text, fill, outline), color, onClick);
		chip.setHorizontalAlignment(SwingConstants.CENTER);
		chip.setBorder(new EmptyBorder(3, 7, 3, 7));
		return chip;
	}

	/** A chip that opens a page in the member's browser, marked with the design's arrow. */
	static JButton linkChip(String text, Color outline, Runnable onClick)
	{
		JButton link = chip(text, PanelColors.TEXT, outline, PanelColors.LINK_FILL, onClick);
		link.setIcon(PanelIcons.opensInBrowser(PanelColors.TEXT));
		link.setHorizontalTextPosition(SwingConstants.LEFT);
		link.setIconTextGap(4);
		link.setToolTipText("Opens in your browser");
		return link;
	}

	private static JButton plain(JButton button, Color color, Runnable onClick)
	{
		button.putClientProperty("html.disable", Boolean.TRUE);
		button.setFont(FontManager.getRunescapeSmallFont());
		button.setForeground(color);
		button.setOpaque(false);
		button.setContentAreaFilled(false);
		button.setBorderPainted(false);
		button.setMargin(new Insets(0, 0, 0, 0));
		button.setBorder(new EmptyBorder(2, 0, 2, 0));
		button.setHorizontalAlignment(SwingConstants.LEFT);
		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		button.addActionListener(event -> onClick.run());
		return button;
	}

	static Bar accentBar(double fraction, int height)
	{
		return new Bar(fraction, PanelColors.ACCENT_DEEP, PanelColors.ACCENT, height);
	}

	static Bar goodBar(double fraction, int height)
	{
		return new Bar(fraction, PanelColors.GOOD_DEEP, PanelColors.GOOD_GREEN, height);
	}

	static Pill livePill(String text)
	{
		return new Pill(text, PanelColors.GOOD_GREEN, PanelColors.GOOD_SOFT);
	}

	static Pill quietPill(String text)
	{
		return new Pill(text, PanelColors.MUTED, PanelColors.MUTED_SOFT);
	}

	static Pill waitPill(String text)
	{
		return new Pill(text, PanelColors.WAIT_YELLOW, PanelColors.WAIT_SOFT);
	}

	static int widthAtHeight(BufferedImage image, int height)
	{
		return Math.max(1, image.getWidth() * height / image.getHeight());
	}

	private static Graphics2D smooth(Graphics graphics)
	{
		Graphics2D smooth = (Graphics2D) graphics.create();
		smooth.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		return smooth;
	}

	private static void paintRounded(Graphics graphics, JComponent on, Color fill, Color outline, int corner)
	{
		Graphics2D painter = smooth(graphics);
		painter.setColor(fill);
		painter.fillRoundRect(0, 0, on.getWidth(), on.getHeight(), 2 * corner, 2 * corner);
		if (outline != null)
		{
			painter.setColor(outline);
			painter.drawRoundRect(0, 0, on.getWidth() - 1, on.getHeight() - 1, 2 * corner, 2 * corner);
		}
		painter.dispose();
	}

	/** A box with the design's rounded corners; its colours may be see-through, so it paints over what lies under it. */
	private static class Rounded extends JPanel
	{
		private final Color fill;
		private final Color outline;

		Rounded(Color fill, Color outline, int gap)
		{
			super(new DynamicGridLayout(0, 1, 0, gap));
			this.fill = fill;
			this.outline = outline;
			setOpaque(false);
			setBorder(new EmptyBorder(BOX_PADDING, BOX_PADDING, BOX_PADDING, BOX_PADDING));
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			paintRounded(graphics, this, fill, outline, BOX_CORNER);
		}
	}

	/** A line of the panel that can carry one of the see-through colours, which Swing only gets right when painted over the parent. */
	static class Row extends JPanel
	{
		private Color tint;
		private Color outline;

		Row()
		{
			super(new BorderLayout(6, 0));
			setOpaque(false);
		}

		Row tinted(Color tint)
		{
			this.tint = tint;
			return this;
		}

		Row outlined(Color outline)
		{
			this.outline = outline;
			return this;
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			if (tint != null)
			{
				paintRounded(graphics, this, tint, outline, 2);
			}
		}
	}

	private static class Filled extends JButton
	{
		private final Color fill;
		private final Color outline;

		Filled(String text, Color fill, Color outline)
		{
			super(text);
			this.fill = fill;
			this.outline = outline;
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			paintRounded(graphics, this, fill, outline, CHIP_CORNER);
			super.paintComponent(graphics);
		}
	}

	static class Bar extends JComponent
	{
		private final double fraction;
		private final Color from;
		private final Color to;

		Bar(double fraction, Color from, Color to, int height)
		{
			this.fraction = fraction;
			this.from = from;
			this.to = to;
			setPreferredSize(new Dimension(0, height));
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			Graphics2D painter = (Graphics2D) graphics.create();
			painter.setColor(PanelColors.BAR_EDGE);
			painter.fillRect(0, 0, getWidth(), getHeight());
			painter.setColor(PanelColors.BAR_TRACK);
			painter.fillRect(1, 1, getWidth() - 2, getHeight() - 2);
			int filled = (int) Math.round((getWidth() - 2) * fraction);
			painter.setPaint(new GradientPaint(1, 0, from, Math.max(2, filled), 0, to));
			painter.fillRect(1, 1, filled, getHeight() - 2);
			painter.dispose();
		}
	}

	static class Pill extends JLabel
	{
		private final Color fill;

		Pill(String text, Color color, Color fill)
		{
			super(text);
			this.fill = fill;
			putClientProperty("html.disable", Boolean.TRUE);
			setFont(FontManager.getRunescapeSmallFont());
			setForeground(color);
			setBorder(new EmptyBorder(1, 6, 1, 6));
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			Graphics2D painter = smooth(graphics);
			painter.setColor(fill);
			painter.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
			painter.dispose();
			super.paintComponent(graphics);
		}
	}

	static class Tick extends JComponent
	{
		private static final int SIZE = 12;
		private final boolean done;

		Tick(boolean done)
		{
			this.done = done;
			setPreferredSize(new Dimension(SIZE, SIZE));
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			Graphics2D painter = smooth(graphics);
			int top = (getHeight() - SIZE) / 2;
			if (done)
			{
				painter.setColor(PanelColors.GOOD_GREEN);
				painter.fillRoundRect(0, top, SIZE, SIZE, 4, 4);
				PanelIcons.check(PanelColors.TICK_MARK).paintIcon(this, painter, 1, top + 1);
			}
			else
			{
				painter.setColor(PanelColors.LINE);
				painter.drawRoundRect(0, top, SIZE - 1, SIZE - 1, 4, 4);
			}
			painter.dispose();
		}
	}

	static class Dot extends JComponent
	{
		private static final int SIZE = 8;
		private final Color color;

		Dot(Color color)
		{
			this.color = color;
			setPreferredSize(new Dimension(SIZE, SIZE));
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			Graphics2D painter = smooth(graphics);
			painter.setColor(color);
			painter.fillOval(0, (getHeight() - SIZE) / 2, SIZE, SIZE);
			painter.dispose();
		}
	}
}
