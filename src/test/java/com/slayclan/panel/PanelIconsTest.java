package com.slayclan.panel;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PanelIconsTest
{
	@Test
	public void theSidebarDotIsSetApartFromTheIconByAClearGapSoNoHaloShowsOnAnySidebarColour()
	{
		BufferedImage dotted = PanelIcons.withWaitingDot(filled(18, Color.WHITE));

		assertTrue(alphaAt(dotted, 10, 3) < 32);
		assertEquals(PanelColors.WAIT_YELLOW.getRGB() & 0xFFFFFF, dotted.getRGB(14, 3) & 0xFFFFFF);
		assertEquals(Color.WHITE.getRGB(), dotted.getRGB(2, 12));
	}

	private static BufferedImage filled(int size, Color color)
	{
		BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D painter = image.createGraphics();
		painter.setColor(color);
		painter.fillRect(0, 0, size, size);
		painter.dispose();
		return image;
	}

	private static int alphaAt(BufferedImage image, int x, int y)
	{
		return image.getRGB(x, y) >>> 24;
	}
}
