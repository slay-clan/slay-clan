package com.slayclan.panel;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.LayoutManager;

/**
 * Lays components out left to right and starts a new line when the next one does not fit, like the design's
 * row of tier buttons. The width is given, since the sidebar is asked for its height before it has a width.
 */
class WrappingRow implements LayoutManager
{
	private final int width;
	private final int gap;
	private final int lineGap;

	WrappingRow(int width, int gap, int lineGap)
	{
		this.width = width;
		this.gap = gap;
		this.lineGap = lineGap;
	}

	@Override
	public Dimension preferredLayoutSize(Container parent)
	{
		return new Dimension(width, place(parent, false));
	}

	@Override
	public Dimension minimumLayoutSize(Container parent)
	{
		return preferredLayoutSize(parent);
	}

	@Override
	public void layoutContainer(Container parent)
	{
		place(parent, true);
	}

	/** Returns the height the lines take. */
	private int place(Container parent, boolean move)
	{
		int x = 0;
		int y = 0;
		int lineHeight = 0;
		for (Component component : parent.getComponents())
		{
			if (!component.isVisible())
			{
				continue;
			}
			Dimension size = component.getPreferredSize();
			if (startsANewLine(x, size.width))
			{
				x = 0;
				y += lineHeight + lineGap;
				lineHeight = 0;
			}
			if (move)
			{
				component.setBounds(x, y, Math.min(size.width, width), size.height);
			}
			x += size.width + gap;
			lineHeight = Math.max(lineHeight, size.height);
		}
		return y + lineHeight;
	}

	private boolean startsANewLine(int x, int componentWidth)
	{
		return x > 0 && x + componentWidth > width;
	}

	@Override
	public void addLayoutComponent(String name, Component component)
	{
	}

	@Override
	public void removeLayoutComponent(Component component)
	{
	}
}
