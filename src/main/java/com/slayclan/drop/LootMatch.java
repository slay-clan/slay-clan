package com.slayclan.drop;

import com.slayclan.config.TaskDefinition;
import com.slayclan.notsent.LootTaskMatch;
import lombok.Value;

@Value
public class LootMatch
{
	TaskDefinition task;
	String itemName;

	public LootTaskMatch asNotSent()
	{
		return new LootTaskMatch(itemName, task.getName());
	}
}
