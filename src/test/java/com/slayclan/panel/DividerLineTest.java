package com.slayclan.panel;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class DividerLineTest
{
	private static final Color LINE = Color.RED;

	@Test
	public void everyLineBetweenTasksIsEquallyThickUnderDisplayScaling()
	{
		for (double scale : new double[] {1.0, 1.25, 1.5, 2.0})
		{
			assertEveryLineIsEquallyThick(scale);
		}
	}

	private static void assertEveryLineIsEquallyThick(double scale)
	{
		BufferedImage screen = new BufferedImage(100, 700, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = screen.createGraphics();
		g.scale(scale, scale);
		JPanel row = new JPanel();
		DividerLine line = new DividerLine(LINE);
		for (int top = 0; top < 300; top += 31)
		{
			Graphics2D rowGraphics = (Graphics2D) g.create();
			rowGraphics.translate(0, top);
			line.paintBorder(row, rowGraphics, 0, 0, 60, 31);
			rowGraphics.dispose();
		}
		g.dispose();

		int run = 0;
		int lines = 0;
		for (int y = 0; y < screen.getHeight(); y++)
		{
			if (screen.getRGB(10, y) == LINE.getRGB())
			{
				run++;
			}
			else if (run > 0)
			{
				assertEquals("scale " + scale, DividerLine.SCREEN_PIXELS, run);
				lines++;
				run = 0;
			}
		}
		assertTrue("scale " + scale, lines > 0);
	}
}
