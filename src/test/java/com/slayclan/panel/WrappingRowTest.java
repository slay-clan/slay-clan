package com.slayclan.panel;

import java.awt.Dimension;
import javax.swing.JPanel;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class WrappingRowTest
{
	private final JPanel row = new JPanel(new WrappingRow(200, 4, 6));

	@Test
	public void buttonsThatDoNotFitOnTheLineContinueOnTheNext()
	{
		addButtons(5);

		row.setSize(row.getPreferredSize());
		row.doLayout();

		assertEquals(new Dimension(200, 46), row.getPreferredSize());
		assertEquals("0,0", place(0));
		assertEquals("64,0", place(1));
		assertEquals("128,0", place(2));
		assertEquals("0,26", place(3));
		assertEquals("64,26", place(4));
	}

	@Test
	public void buttonsThatFitStayOnOneLine()
	{
		addButtons(3);

		assertEquals(new Dimension(200, 20), row.getPreferredSize());
	}

	@Test
	public void aRowWithoutButtonsTakesNoHeight()
	{
		assertEquals(0, row.getPreferredSize().height);
	}

	private void addButtons(int count)
	{
		for (int index = 0; index < count; index++)
		{
			JPanel button = new JPanel();
			button.setPreferredSize(new Dimension(60, 20));
			row.add(button);
		}
	}

	private String place(int index)
	{
		return row.getComponent(index).getX() + "," + row.getComponent(index).getY();
	}
}
