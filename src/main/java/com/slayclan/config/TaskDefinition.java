package com.slayclan.config;

import com.slayclan.task.Names;
import java.util.List;
import lombok.Data;

@Data
public class TaskDefinition
{
	static final String HANDLED_BY_BOT = "bot";

	private String id;
	private String name;
	private String description;
	private String trigger;
	private String tier;
	/** The task's number within its tier on the clan's task list, 0 when the clan gave none. */
	private int order;
	private String handledBy;
	private int points;
	private int minPlayers = 1;
	private long minValue;
	private long valuePerPoint;
	private boolean includeStackable;
	private boolean once;
	private boolean clanOnly;
	private List<String> items;
	private int required;
	private List<String> sources;
	private String maxTime;
	private String timeType;
	private int teamSize;
	private int minLevel;
	private long minXp;
	private int minCount;
	private int minKillCount;

	/** The bot hands this task out from what it sees outside the game, so the plugin only lists it. */
	public boolean isHandledByBot()
	{
		return Names.same(handledBy, HANDLED_BY_BOT);
	}
}
