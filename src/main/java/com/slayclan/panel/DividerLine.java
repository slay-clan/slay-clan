package com.slayclan.panel;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.geom.AffineTransform;
import javax.swing.border.AbstractBorder;

/**
 * A line under a task drawn in screen pixels. A line in panel pixels lands on one more or one fewer screen pixel
 * from row to row under Windows display scaling, so every other line looked bolder.
 */
class DividerLine extends AbstractBorder
{
	static final int SCREEN_PIXELS = 2;

	private final Color color;

	DividerLine(Color color)
	{
		this.color = color;
	}

	@Override
	public void paintBorder(Component component, Graphics g, int x, int y, int width, int height)
	{
		Graphics2D screen = (Graphics2D) g.create();
		AffineTransform panelToScreen = screen.getTransform();
		int left = toScreenX(panelToScreen, x);
		int right = toScreenX(panelToScreen, x + width);
		int bottom = toScreenY(panelToScreen, y + height);
		screen.setTransform(new AffineTransform());
		screen.setColor(color);
		screen.fillRect(left, bottom - SCREEN_PIXELS, right - left, SCREEN_PIXELS);
		screen.dispose();
	}

	private static int toScreenX(AffineTransform transform, int x)
	{
		return (int) Math.round(transform.getTranslateX() + x * transform.getScaleX());
	}

	private static int toScreenY(AffineTransform transform, int y)
	{
		return (int) Math.round(transform.getTranslateY() + y * transform.getScaleY());
	}

	@Override
	public Insets getBorderInsets(Component component, Insets insets)
	{
		insets.set(0, 0, SCREEN_PIXELS, 0);
		return insets;
	}
}
