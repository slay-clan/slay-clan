package com.slayclan.panel;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class LinkChipsTest
{
	@Test
	public void wiseOldManAndSlayClanLinksShareOneLineInAnEventCard()
	{
		JButton wiseOldMan = PanelParts.linkChip("Wise Old Man", ChipLook.LINK, () -> { });
		JButton clanSite = PanelParts.linkChip("slayclan.net", ChipLook.LINK, () -> { });
		JPanel row = new JPanel(new WrappingRow(PanelParts.BOX_TEXT_WIDTH, 6, 6));
		row.add(wiseOldMan);
		row.add(clanSite);

		assertEquals(wiseOldMan.getPreferredSize().height, row.getPreferredSize().height);
	}

	@Test
	public void aLinkShowsItsWholeLabelWithoutDotsAlsoUnderWindowsDisplayScaling()
	{
		for (double scale : new double[]{1, 1.25, 1.5, 1.75, 2})
		{
			for (String label : new String[]{"Wise Old Man", "slayclan.net", "templeosrs.com"})
			{
				JButton link = PanelParts.linkChip(label, ChipLook.LINK, () -> { });

				assertEquals(label + " at " + scale, label, labelDrawnAtPreferredSize(link, scale));
			}
		}
	}

	@Test
	public void tierChipsKeepTheirNormalSizeText()
	{
		assertEquals(12, PanelParts.chip("Social", ChipLook.PLAIN, () -> { }).getFont().getSize());
	}

	private static String labelDrawnAtPreferredSize(JButton link, double scale)
	{
		Dimension size = link.getPreferredSize();
		link.setSize(size);
		Insets insets = link.getInsets();
		Rectangle inside = new Rectangle(insets.left, insets.top,
			size.width - insets.left - insets.right, size.height - insets.top - insets.bottom);
		return SwingUtilities.layoutCompoundLabel(link, smoothTextMetricsAt(link, scale), link.getText(), link.getIcon(),
			link.getVerticalAlignment(), link.getHorizontalAlignment(),
			link.getVerticalTextPosition(), link.getHorizontalTextPosition(),
			inside, new Rectangle(), new Rectangle(), link.getIconTextGap());
	}

	private static FontMetrics smoothTextMetricsAt(JButton link, double scale)
	{
		Graphics2D graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		graphics.scale(scale, scale);
		graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		FontMetrics metrics = graphics.getFontMetrics(link.getFont());
		graphics.dispose();
		return metrics;
	}
}
