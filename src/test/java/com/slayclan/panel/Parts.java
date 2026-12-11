package com.slayclan.panel;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.JLabel;

final class Parts
{
	private Parts()
	{
	}

	/** Every part of the given kind inside the container, in the order they are drawn. */
	static <T> List<T> of(Container container, Class<T> kind)
	{
		List<T> found = new ArrayList<>();
		for (Component child : container.getComponents())
		{
			if (kind.isInstance(child))
			{
				found.add(kind.cast(child));
			}
			if (child instanceof Container)
			{
				found.addAll(of((Container) child, kind));
			}
		}
		return found;
	}

	static AbstractButton button(Container container, String text)
	{
		return of(container, AbstractButton.class).stream().filter(button -> text.equals(button.getText())).findFirst().orElseThrow();
	}

	static JLabel label(Container container, String text)
	{
		return of(container, JLabel.class).stream().filter(label -> text.equals(label.getText())).findFirst().orElseThrow();
	}
}
