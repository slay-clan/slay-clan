package com.slayclan.panel;

import lombok.Value;

@Value
class ClanRankingView
{
	private static final String KEY = "clanRanking";
	private static final String NO_POINTS_YET = "Clan ranking after your first points.";

	String text;
	boolean noPointsYet;

	/** Null when the bot is too old to send the ranking, so the panel does not claim there are no points. */
	static ClanRankingView of(MemberPanel panel)
	{
		if (!panel.sends(KEY))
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

	private static boolean isPlaced(MemberPanel.ClanRanking ranking)
	{
		return ranking.getPlace() >= 1 && ranking.getOf() >= ranking.getPlace();
	}
}
