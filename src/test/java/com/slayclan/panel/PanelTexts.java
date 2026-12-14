package com.slayclan.panel;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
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
		return collected(container, child -> true, true);
	}

	/** Labels and text areas the member can see; button texts are left out. */
	static List<String> visible(Container container)
	{
		return collected(container, Component::isVisible, false);
	}

	private static List<String> collected(Container container, Predicate<Component> wanted, boolean withButtons)
	{
		List<String> texts = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			if (!wanted.test(child))
			{
				continue;
			}
			if (child instanceof JLabel)
			{
				texts.add(((JLabel) child).getText());
			}
			else if (isAButtonToRead(child, withButtons))
			{
				texts.add(((AbstractButton) child).getText());
			}
			else if (child instanceof JTextComponent)
			{
				texts.add(((JTextComponent) child).getText());
			}
			if (child instanceof Container)
			{
				texts.addAll(collected((Container) child, wanted, withButtons));
			}
		}
		return texts;
	}

	private static boolean isAButtonToRead(Component child, boolean withButtons)
	{
		return withButtons && child instanceof AbstractButton;
	}
}
