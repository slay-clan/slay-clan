package com.slayclan.panel;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Point;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class StillCaretTest
{
	@Test
	public void addingTextToATaskDescriptionLeavesTheScrolledSidebarWhereItWas() throws Exception
	{
		JTextArea description = PanelParts.wrapped("A long task description ".repeat(60), Color.WHITE, 150);
		JScrollPane sidebar = new JScrollPane(description);
		sidebar.setSize(new Dimension(170, 80));
		sidebar.doLayout();
		sidebar.getViewport().doLayout();
		sidebar.getViewport().setViewPosition(new Point(0, 40));
		assertTrue(description.getPreferredSize().height > 200);

		description.setText("Another long task description ".repeat(60));
		description.getCaret().setDot(description.getDocument().getLength());
		SwingUtilities.invokeAndWait(() -> { });

		assertEquals(new Point(0, 40), sidebar.getViewport().getViewPosition());
	}
}
