package com.slayclan.panel;

import lombok.Value;

@Value
class ClanRankingView
{
	private static final String KEY = "clanRanking";
	private static final String NO_POINTS_YET = "Clan ranking after your first points.";

	String text;
	boolean noPointsYet;

	/** Null when the member hid the row, or when the bot is too old to send it so the panel does not claim there are no points. */
	static ClanRankingView of(MemberPanel panel, boolean shown)
	{
		if (!rowIsWanted(panel, shown))
		{
			return null;
		}
		MemberPanel.ClanRanking ranking = panel.getClanRanking();
		if (ranking == null)
		{
			return new ClanRankingView(NO_POINTS_YET, true);
		}
		if (!isPlaced(ranking))
		{
			return null;
		}
		return new ClanRankingView("Clan ranking #" + ranking.getPlace() + " of " + ranking.getOf(), false);
	}

	private static boolean rowIsWanted(MemberPanel panel, boolean shown)
	{
		return shown && panel.sends(KEY);
	}

	private static boolean isPlaced(MemberPanel.ClanRanking ranking)
	{
		return ranking.getPlace() >= 1 && ranking.getOf() >= ranking.getPlace();
	}
}
