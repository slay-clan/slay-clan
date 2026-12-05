package com.slayclan;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class SlayClanConfigTest
{
	// Renaming a key after a hub release silently resets the setting for every member
	@Test
	public void theSettingForPbAnswersInChatIsSavedAsPbAnswersInChat()
	{
		assertEquals("pbAnswersInChat", SlayClanConfig.PB_ANSWERS_IN_CHAT_KEY);
	}

	@Test
	public void thePbAnswersDropdownShowsReadableChoices()
	{
		assertEquals("All", PbAnswersInChat.ALL.toString());
		assertEquals("Sent for review only", PbAnswersInChat.SENT_FOR_REVIEW_ONLY.toString());
		assertEquals("None", PbAnswersInChat.NONE.toString());
	}
}
