package com.slayclan.trigger;

import com.slayclan.task.Names;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class Triggers
{
	public static final String DROP = "DROP";
	public static final String CLOG = "CLOG";
	public static final String LOOT = "LOOT";
	public static final String PET_DUPLICATE = "PET_DUPLICATE";
	public static final String DELVE = "DELVE";
	public static final String EQUIP = "EQUIP";
	public static final String CLOG_COUNT = "CLOG_COUNT";
	public static final String XP_PREFIX = "XP:";
	public static final String HOLD = "HOLD";
	private static final String CONTRACT_PREFIX = "CONTRACT:";
	private static final String KILL_PREFIX = "KILL:";
	private static final String COMBAT_ACHIEVEMENT_PREFIX = "CA:";
	public static final String RAID_PREFIX = "RAID:";
	private static final String ALTERNATIVE_SEPARATOR = "\\|";
	private static final String WILDCARD = "*";
	private static final List<String> WHOLE_TRIGGERS =
		List.of(DROP, CLOG, LOOT, PET_DUPLICATE, DELVE, EQUIP, CLOG_COUNT, HOLD);
	private static final List<String> TRIGGER_PREFIXES =
		List.of(XP_PREFIX, CONTRACT_PREFIX, KILL_PREFIX, COMBAT_ACHIEVEMENT_PREFIX, RAID_PREFIX);

	private Triggers()
	{
	}

	/** A task's trigger may name several events, any of which completes it. */
	public static List<String> alternatives(String taskTrigger)
	{
		return Arrays.stream(taskTrigger.split(ALTERNATIVE_SEPARATOR)).map(String::trim).collect(Collectors.toList());
	}

	/**
	 * False for a trigger this plugin version has no detection for, such as a type added for a newer version.
	 * Never stricter than the matching itself, so a task that can match today always counts as detectable.
	 */
	public static boolean isDetectable(String taskTrigger)
	{
		return taskTrigger != null && alternatives(taskTrigger).stream().anyMatch(Triggers::isDetectableAlternative);
	}

	private static boolean isDetectableAlternative(String alternative)
	{
		String written = Names.normalize(alternative);
		if (written.endsWith(WILDCARD))
		{
			return wildcardReachesADetectableTrigger(written.substring(0, written.length() - WILDCARD.length()));
		}
		return WHOLE_TRIGGERS.stream().anyMatch(whole -> Names.same(whole, written)) || startsWithATriggerPrefix(written);
	}

	private static boolean wildcardReachesADetectableTrigger(String start)
	{
		return startsWithATriggerPrefix(start)
			|| Stream.concat(WHOLE_TRIGGERS.stream(), TRIGGER_PREFIXES.stream())
				.anyMatch(detectable -> Names.normalize(detectable).startsWith(start));
	}

	private static boolean startsWithATriggerPrefix(String written)
	{
		return TRIGGER_PREFIXES.stream().anyMatch(prefix -> written.startsWith(Names.normalize(prefix)));
	}

	public static String kill(String bossName)
	{
		return KILL_PREFIX + bossName;
	}

	public static String raid(String raidName)
	{
		return RAID_PREFIX + raidName;
	}

	public static String contract(String contractName)
	{
		return CONTRACT_PREFIX + contractName;
	}

	public static String combatAchievement(String taskName)
	{
		return COMBAT_ACHIEVEMENT_PREFIX + taskName;
	}

	public static String combatAchievementId(int id)
	{
		return COMBAT_ACHIEVEMENT_PREFIX + "#" + id;
	}
}
