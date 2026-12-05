package com.slayclan.panel;

import java.awt.Dimension;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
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
		assertEquals(List.of("0,0", "64,0", "128,0", "0,26", "64,26"), places());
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

	private List<String> places()
	{
		return IntStream.range(0, row.getComponentCount())
			.mapToObj(index -> row.getComponent(index).getX() + "," + row.getComponent(index).getY())
			.collect(Collectors.toList());
	}
}
