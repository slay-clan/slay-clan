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
	private boolean singleStackableCounts;
	private String valueOf;
	private int pieces;
	private boolean once;
	/**
	 * Whether the clan wrote "once" at all. A task the plugin only lists has no trigger to tell one-time from
	 * repeatable, so there the written word decides. Set by the parser, never read from the config.
	 */
	private transient boolean onceWritten;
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

	public boolean isPricedAsPiece()
	{
		return !Text.isBlank(valueOf) && pieces > 0;
	}

	/** Fixed points on a piece drop win over the piece's share: the piece is then posted as a task worth those points. */
	public boolean scoresPiecesByValue()
	{
		return isPricedAsPiece() && points <= 0;
	}

	/** The bot hands this task out from what it sees outside the game, so the plugin only lists it. */
	public boolean isHandledByBot()
	{
		return Names.same(handledBy, HANDLED_BY_BOT);
	}
}
