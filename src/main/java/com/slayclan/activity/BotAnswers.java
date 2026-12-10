package com.slayclan.activity;

import com.slayclan.discord.BotReply;

public interface BotAnswers
{
	void tell(BotReply reply);

	void taskAnswered(String taskId, BotReply reply);

	void postRecorded();
}
