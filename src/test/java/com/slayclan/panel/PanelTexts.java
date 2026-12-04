package com.slayclan.panel;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.text.JTextComponent;

final class PanelTexts
{
	private PanelTexts()
	{
	}

	static boolean startsWith(String text, String prefix)
	{
		return text != null && text.startsWith(prefix);
	}

	/** Labels, buttons and text areas, hidden ones included. */
	static List<String> of(Container container)
	{
		List<String> texts = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			if (child instanceof JLabel)
			{
				texts.add(((JLabel) child).getText());
			}
			else if (child instanceof AbstractButton)
			{
				texts.add(((AbstractButton) child).getText());
			}
			else if (child instanceof JTextComponent)
			{
				texts.add(((JTextComponent) child).getText());
			}
			if (child instanceof Container)
			{
				texts.addAll(of((Container) child));
			}
		}
		return texts;
	}

	/** Labels and text areas the member can see; button texts are left out. */
	static List<String> visible(Container container)
	{
		List<String> texts = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			if (!child.isVisible())
			{
				continue;
			}
			if (child instanceof JLabel)
			{
				texts.add(((JLabel) child).getText());
			}
			if (child instanceof JTextComponent)
			{
				texts.add(((JTextComponent) child).getText());
			}
			if (child instanceof Container)
			{
				texts.addAll(visible((Container) child));
			}
		}
		return texts;
	}
}
