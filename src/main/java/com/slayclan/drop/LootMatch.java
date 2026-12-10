package com.slayclan.drop;

import com.slayclan.config.TaskDefinition;
import lombok.Value;

@Value
public class LootMatch
{
	TaskDefinition task;
	String itemName;
}
