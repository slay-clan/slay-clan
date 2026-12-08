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
		assertEquals("All except too slow", PbAnswersInChat.SENT_FOR_REVIEW_ONLY.toString());
		assertEquals("None", PbAnswersInChat.NONE.toString());
	}

	// Profiles store the choice by its constant name, so a renamed constant would reset every member's choice
	@Test
	public void thePbAnswersChoicesKeepTheNamesStoredInProfiles()
	{
		assertEquals("ALL", PbAnswersInChat.ALL.name());
		assertEquals("SENT_FOR_REVIEW_ONLY", PbAnswersInChat.SENT_FOR_REVIEW_ONLY.name());
		assertEquals("NONE", PbAnswersInChat.NONE.name());
	}
}
