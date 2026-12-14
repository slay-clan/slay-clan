package com.slayclan.notsent;

import static org.junit.Assert.assertFalse;
import org.junit.Test;

public class NotSentReasonTest
{
	@Test
	public void everyReasonHasATextForTheMember()
	{
		for (NotSentReason reason : NotSentReason.values())
		{
			assertFalse(reason.name(), reason.getMemberText().isEmpty());
		}
	}
}
