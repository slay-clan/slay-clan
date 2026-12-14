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
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;
import javax.accessibility.AccessibleContext;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JToolTip;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.text.DefaultCaret;
import lombok.RequiredArgsConstructor;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.PluginPanel;

final class PanelParts
{
	// RuneLite draws its scrollbar 7 px wide, not SCROLLBAR_WIDTH, so this is the room left beside one
	private static final int RUNELITE_SCROLLBAR_WIDTH = 7;
	static final int CONTENT_WIDTH = PluginPanel.PANEL_WIDTH + PluginPanel.SCROLLBAR_WIDTH - 2 * PluginPanel.BORDER_OFFSET - RUNELITE_SCROLLBAR_WIDTH;
	private static final int BOX_PADDING = 10;
	static final int BOX_TEXT_WIDTH = CONTENT_WIDTH - 2 * BOX_PADDING;
	static final int ROW_GAP = 6;
	private static final int BOX_CORNER = 3;
	private static final int CHIP_CORNER = 4;
	private static final int ROW_CORNER = 2;
	private static final float LINK_FONT_SIZE = 11f;
	private static final int LINK_SIDE_PADDING = 5;

	private static final Font BODY_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
	private static final Font HEADING_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);

	private PanelParts()
	{
	}

	// The RuneLite pixel fonts turn grainy under Windows display scaling of 125 % and more
	static Font bodyFont()
	{
		return BODY_FONT;
	}

	static Font headingFont()
	{
		return HEADING_FONT;
	}

	/**
	 * Every text from the clan config or the bot goes through here or {@link #wrapped}: a Swing label would
	 * otherwise render a text starting with an html tag, and could be made to load pictures from another site.
	 */
	static JLabel label(String text, Color color, Font font)
	{
		JLabel label = new PlainTipLabel(text);
		label.putClientProperty("html.disable", Boolean.TRUE);
		label.setForeground(color);
		label.setFont(font);
		return label;
	}

	/** The tooltip keeps the whole text, since Swing cuts what does not fit with an ellipsis. */
	static JLabel cutToFit(JLabel label, int width)
	{
		int height = label.getPreferredSize().height;
		label.setToolTipText(label.getText());
		label.setPreferredSize(new Dimension(Math.min(label.getPreferredSize().width, width), height));
		label.setMinimumSize(new Dimension(0, height));
		return label;
	}

	static Font struckThrough(Font font)
	{
		return font.deriveFont(Map.of(TextAttribute.STRIKETHROUGH, TextAttribute.STRIKETHROUGH_ON));
	}

	static JLabel small(String text, Color color)
	{
		return label(text, color, bodyFont());
	}

	/** The title of a box, the same on every tab; grey small text stays for the labels inside a box. */
	static JLabel boxTitle(String text)
	{
		return bold(text);
	}

	static JLabel bold(String text)
	{
		return label(text, PanelColors.TEXT, headingFont());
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
		area.setCaret(new StillCaret());
		area.setOpaque(false);
		area.setBorder(null);
		area.setFont(bodyFont());
		area.setForeground(color);
		// The preferred height only counts the wrapped lines once the width is known
		area.setSize(width, Short.MAX_VALUE);
		return area;
	}

	static JPanel box()
	{
		return new Rounded(new Rounding(PanelColors.BOX, null, BOX_CORNER), new DynamicGridLayout(0, 1, 0, 8));
	}

	static JPanel readyBox()
	{
		return new Rounded(new Rounding(PanelColors.READY_FILL, PanelColors.READY_EDGE, BOX_CORNER), new DynamicGridLayout(0, 1, 0, 6));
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

	static DotButton tabButton(String text, Runnable onClick)
	{
		DotButton tab = new DotButton(text);
		plain(tab, PanelColors.MUTED, onClick);
		return tab;
	}

	/** For a text from the bot: its tooltip shows the text as typed, like the labels. */
	static JButton plainTipTextButton(String text, Color color, Runnable onClick)
	{
		return plain(new PlainTipButton(text), color, onClick);
	}

	static JButton signButton(Icon sign, Runnable onClick)
	{
		JButton button = plain(new JButton(sign), PanelColors.MUTED, onClick);
		button.setHorizontalAlignment(SwingConstants.RIGHT);
		return button;
	}

	/** A borderless button showing only a sign. The text is its tooltip and its accessible name. */
	static JButton iconButton(Icon sign, String text, Runnable onClick)
	{
		JButton button = plain(new PlainTipButton(sign), PanelColors.MUTED, onClick);
		button.setToolTipText(text);
		button.getAccessibleContext().setAccessibleName(text);
		return button;
	}

	static JButton chip(String text, ChipLook look, Runnable onClick)
	{
		return chipLike(new Filled(new Rounding(look.getFill(), look.getOutline(), CHIP_CORNER)), text, look, onClick);
	}

	private static JButton chipLike(Filled filled, String text, ChipLook look, Runnable onClick)
	{
		filled.setText(text);
		JButton chip = plain(filled, look.getText(), onClick);
		// Chips are rebuilt with every answer, and a focused one that disappears made the list jump
		chip.setFocusable(false);
		chip.setHorizontalAlignment(SwingConstants.CENTER);
		chip.setBorder(new EmptyBorder(3, 7, 3, 7));
		return chip;
	}

	/** A chip that opens a page in the member's browser, marked with the design's arrow. */
	static JButton linkChip(String text, ChipLook look, Runnable onClick)
	{
		JButton link = chipLike(new WholeLabelChip(new Rounding(look.getFill(), look.getOutline(), CHIP_CORNER)), text, look, onClick);
		link.setFont(bodyFont().deriveFont(LINK_FONT_SIZE));
		link.setBorder(new EmptyBorder(3, LINK_SIDE_PADDING, 3, LINK_SIDE_PADDING));
		link.setIcon(PanelIcons.opensInBrowser(look.getText()));
		link.setHorizontalTextPosition(SwingConstants.LEFT);
		link.setIconTextGap(3);
		link.setToolTipText("Opens in your browser");
		return link;
	}

	private static JButton plain(JButton button, Color color, Runnable onClick)
	{
		button.putClientProperty("html.disable", Boolean.TRUE);
		button.setFont(bodyFont());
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

	/** The default caret scrolls the sidebar to the end of a text area each time one is added, so every rebuild moved the scroll. */
	private static class StillCaret extends DefaultCaret
	{
		@Override
		protected void adjustVisibility(Rectangle nloc)
		{
		}
	}

	private static Graphics2D smooth(Graphics graphics)
	{
		Graphics2D smooth = (Graphics2D) graphics.create();
		smooth.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		return smooth;
	}

	/** A fill with rounded corners and, when it has one, an outline. The colours may be see-through, so it is painted over what lies under it. */
	@RequiredArgsConstructor
	private static class Rounding
	{
		private final Color fill;
		private final Color outline;
		private final int corner;

		void paint(Graphics graphics, JComponent on)
		{
			Graphics2D painter = smooth(graphics);
			painter.setColor(fill);
			painter.fillRoundRect(0, 0, on.getWidth(), on.getHeight(), 2 * corner, 2 * corner);
			if (outline != null)
			{
				painter.setColor(outline);
				painter.draw(new RoundRectangle2D.Float(0.5f, 0.5f, on.getWidth() - 1, on.getHeight() - 1, 2 * corner, 2 * corner));
			}
			painter.dispose();
		}
	}

	private static class Rounded extends JPanel
	{
		private final Rounding rounding;

		Rounded(Rounding rounding, DynamicGridLayout layout)
		{
			super(layout);
			this.rounding = rounding;
			setOpaque(false);
			setBorder(new EmptyBorder(BOX_PADDING, BOX_PADDING, BOX_PADDING, BOX_PADDING));
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			rounding.paint(graphics, this);
		}
	}

	/** A line of the panel that can carry one of the see-through colours. */
	static class Row extends JPanel
	{
		private Color tint;
		private Color outline;

		Row()
		{
			super(new BorderLayout(ROW_GAP, 0));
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
				new Rounding(tint, outline, ROW_CORNER).paint(graphics, this);
			}
		}
	}

	@RequiredArgsConstructor
	private static class Filled extends JButton
	{
		private final Rounding rounding;

		@Override
		protected void paintComponent(Graphics graphics)
		{
			rounding.paint(graphics, this);
			super.paintComponent(graphics);
		}
	}

	/**
	 * Swing sizes a button by its label measured in whole pixels, while the panel draws the label smoothed and
	 * Windows display scaling can draw it wider still, which cut "Wise Old Man" to "Wise Old M...".
	 */
	private static class WholeLabelChip extends Filled
	{
		private static final int SCALING_ROOM = 2;
		private static final FontRenderContext SMOOTH_TEXT = new FontRenderContext(null, true, true);

		WholeLabelChip(Rounding rounding)
		{
			super(rounding);
		}

		@Override
		public Dimension getPreferredSize()
		{
			Dimension size = super.getPreferredSize();
			return new Dimension(Math.max(size.width, widthOfWholeLabel()), size.height);
		}

		private int widthOfWholeLabel()
		{
			Insets insets = getInsets();
			int sign = getIcon() == null ? 0 : getIcon().getIconWidth() + getIconTextGap();
			int text = (int) Math.ceil(getFont().getStringBounds(getText(), SMOOTH_TEXT).getWidth());
			return insets.left + sign + text + SCALING_ROOM + insets.right;
		}
	}

	static class Bar extends JComponent
	{
		private final double fraction;
		private final BarLook look;

		Bar(double fraction, BarLook look)
		{
			this.fraction = fraction;
			this.look = look;
			setPreferredSize(new Dimension(0, look.getHeight()));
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
			painter.setPaint(new GradientPaint(1, 0, look.getFrom(), Math.max(2, filled), 0, look.getTo()));
			painter.fillRect(1, 1, filled, getHeight() - 2);
			painter.dispose();
		}
	}

	static class Pill extends JLabel
	{
		private final PillLook look;

		Pill(String text, PillLook look)
		{
			super(text);
			this.look = look;
			putClientProperty("html.disable", Boolean.TRUE);
			setFont(bodyFont());
			setForeground(look.getText());
			setBorder(new EmptyBorder(1, 6, 1, 6));
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			Graphics2D painter = smooth(graphics);
			painter.setColor(look.getFill());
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

		Color color()
		{
			return color;
		}

		@Override
		public AccessibleContext getAccessibleContext()
		{
			if (accessibleContext == null)
			{
				accessibleContext = new AccessibleJComponent()
				{
				};
			}
			return accessibleContext;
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

	/** A tab of the panel, which can carry the design's small dot in its top right corner while something waits behind it. */
	static class DotButton extends JButton
	{
		private static final int DOT_SIZE = 6;
		private static final int DOT_INSET = 4;
		private boolean dotLit;

		DotButton(String text)
		{
			super(text);
		}

		void setDotLit(boolean lit)
		{
			if (dotLit != lit)
			{
				dotLit = lit;
				repaint();
			}
		}

		boolean isDotLit()
		{
			return dotLit;
		}

		Color getDotColor()
		{
			return PanelColors.WAIT_YELLOW;
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			super.paintComponent(graphics);
			if (dotLit)
			{
				Graphics2D painter = smooth(graphics);
				painter.setColor(getDotColor());
				painter.fillOval(getWidth() - DOT_SIZE - DOT_INSET, DOT_INSET, DOT_SIZE, DOT_SIZE);
				painter.dispose();
			}
		}
	}

	private static class PlainTipButton extends JButton
	{
		PlainTipButton(Icon sign)
		{
			super(sign);
		}

		PlainTipButton(String text)
		{
			super(text);
		}

		@Override
		public JToolTip createToolTip()
		{
			JToolTip tip = super.createToolTip();
			tip.putClientProperty("html.disable", Boolean.TRUE);
			return tip;
		}
	}

	/** Its tooltip shows the text as typed, so a text from the bot that starts with an html tag cannot be drawn as a page. */
	private static class PlainTipLabel extends JLabel
	{
		PlainTipLabel(String text)
		{
			super(text);
		}

		@Override
		public JToolTip createToolTip()
		{
			JToolTip tip = super.createToolTip();
			tip.putClientProperty("html.disable", Boolean.TRUE);
			return tip;
		}
	}
}
