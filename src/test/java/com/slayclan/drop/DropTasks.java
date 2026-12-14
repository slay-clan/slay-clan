package com.slayclan.drop;

import com.slayclan.config.TaskDefinition;

public final class DropTasks
{
	private DropTasks()
	{
	}

	public static TaskDefinition countingSingleStackables(TaskDefinition dropTask)
	{
		dropTask.setSingleStackableCounts(true);
		return dropTask;
	}
}
