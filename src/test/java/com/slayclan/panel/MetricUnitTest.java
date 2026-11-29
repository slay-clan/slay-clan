package com.slayclan.panel;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class MetricUnitTest
{
	@Test
	public void aBossCompetitionCountsKills()
	{
		assertEquals("kills", MetricUnit.of("nex"));
		assertEquals("kills", MetricUnit.of("kril_tsutsaroth"));
		assertEquals("kills", MetricUnit.of("chambers_of_xeric_challenge_mode"));
	}

	@Test
	public void aSkillCompetitionCountsExperience()
	{
		assertEquals("xp", MetricUnit.of("farming"));
		assertEquals("xp", MetricUnit.of("overall"));
	}

	@Test
	public void anActivityCompetitionCountsCompletions()
	{
		assertEquals("completions", MetricUnit.of("clue_scrolls_all"));
		assertEquals("completions", MetricUnit.of("clue_scrolls_master"));
	}

	@Test
	public void anActivityThatCountsPointsARankOrALogHasNoUnit()
	{
		assertEquals("", MetricUnit.of("league_points"));
		assertEquals("", MetricUnit.of("soul_wars_zeal"));
		assertEquals("", MetricUnit.of("collections_logged"));
		assertEquals("", MetricUnit.of("colosseum_glory"));
		assertEquals("", MetricUnit.of("bounty_hunter_hunter"));
		assertEquals("", MetricUnit.of("last_man_standing"));
		assertEquals("", MetricUnit.of("guardians_of_the_rift"));
	}

	@Test
	public void aMetricTheGameHasNoHiscoreForHasNoUnit()
	{
		assertEquals("", MetricUnit.of("ehb"));
		assertEquals("", MetricUnit.of("a_boss_from_next_year"));
		assertEquals("", MetricUnit.of(""));
		assertEquals("", MetricUnit.of(null));
	}
}
