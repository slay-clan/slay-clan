package com.slayclan.panel;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.hiscore.HiscoreSkillType;

/**
 * What a Wise Old Man competition counts, told from the kind of hiscore its metric is. Wise Old Man names a
 * metric after the game's hiscore, such as "kril_tsutsaroth" or "clue_scrolls_all", so RuneLite's own hiscore
 * list says whether it is a skill or a boss, and a new boss needs nothing written here.
 */
public final class MetricUnit
{
	private static final Map<HiscoreSkillType, String> UNITS = Map.of(
		HiscoreSkillType.OVERALL, "xp",
		HiscoreSkillType.SKILL, "xp",
		HiscoreSkillType.BOSS, "kills");
	// RuneLite files points, ranks and log counts under activities too and gives no sign of which is which,
	// so the few that count things done are named here by how their hiscore name starts
	private static final Set<String> ACTIVITIES_THAT_COUNT_COMPLETIONS = Set.of("cluescrolls");

	private MetricUnit()
	{
	}

	/** Empty for a metric without a hiscore of that name, such as "ehb". */
	public static String of(String metric)
	{
		String wanted = lettersAndDigits(PanelText.trimmed(metric));
		return Arrays.stream(HiscoreSkill.values())
			.filter(hiscore -> lettersAndDigits(hiscore.getName()).equals(wanted))
			.map(MetricUnit::unitOf)
			.findFirst()
			.orElse("");
	}

	private static String unitOf(HiscoreSkill hiscore)
	{
		if (hiscore.getType() == HiscoreSkillType.ACTIVITY)
		{
			String name = lettersAndDigits(hiscore.getName());
			return ACTIVITIES_THAT_COUNT_COMPLETIONS.stream().anyMatch(name::startsWith) ? "completions" : "";
		}
		return UNITS.getOrDefault(hiscore.getType(), "");
	}

	private static String lettersAndDigits(String name)
	{
		return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}
}
