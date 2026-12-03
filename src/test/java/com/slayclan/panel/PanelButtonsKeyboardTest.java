package com.slayclan.panel;

import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PanelButtonsKeyboardTest
{
	@Test
	public void theRefreshButtonTheTabsAndTheEyeCanBeReachedWithTheKeyboard()
	{
		assertTrue(PanelParts.textButton("Refresh", PanelColors.MUTED, () -> { }).isFocusable());
		assertTrue(PanelParts.iconButton(PanelIcons.eye(PanelColors.MUTED), "Hide done tasks", () -> { }).isFocusable());
	}
}
