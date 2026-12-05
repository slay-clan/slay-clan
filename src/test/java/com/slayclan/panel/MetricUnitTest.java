package com.slayclan.panel;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class MetricUnitTest
{
	@Test
	public void aBossCompetitionCountsKills()
	{
		assertEquals(List.of("kills", "kills", "kills"), units("nex", "kril_tsutsaroth", "chambers_of_xeric_challenge_mode"));
	}

	@Test
	public void aSkillCompetitionCountsExperience()
	{
		assertEquals(List.of("xp", "xp"), units("farming", "overall"));
	}

	@Test
	public void anActivityCompetitionCountsCompletions()
	{
		assertEquals(List.of("completions", "completions"), units("clue_scrolls_all", "clue_scrolls_master"));
	}

	@Test
	public void anActivityThatCountsPointsARankOrALogHasNoUnit()
	{
		assertEquals(List.of("", "", "", "", "", "", ""), units("league_points", "soul_wars_zeal", "collections_logged",
			"colosseum_glory", "bounty_hunter_hunter", "last_man_standing", "guardians_of_the_rift"));
	}

	@Test
	public void aMetricTheGameHasNoHiscoreForHasNoUnit()
	{
		assertEquals(List.of("", "", "", ""), units("ehb", "a_boss_from_next_year", "", null));
	}

	private static List<String> units(String... metrics)
	{
		return Arrays.stream(metrics).map(MetricUnit::of).collect(Collectors.toList());
	}
}
