package com.slayclan;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class SlayClanConfigTest
{
	// Renaming a key after a hub release silently resets the setting for every member
	@Test
	public void theSettingForPbsTooSlowForTheBoardIsSavedAsShowPbTooSlow()
	{
		assertEquals("showPbTooSlow", SlayClanConfig.SHOW_PB_TOO_SLOW_KEY);
	}
}
