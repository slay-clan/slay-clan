package com.slayclan.panel;

import java.util.Optional;
import lombok.Value;

/**
 * The member's points against the next rank. The bot names the next rank only for ranks reached by points, so a
 * staff rank and the highest rank have no bar.
 */
@Value
public class RankBar
{
	String nextRank;
	double fraction;
	/** Where the bar starts: the current rank's points, or the member's own points when the bot does not say where the rank starts. */
	String from;
	String need;
	/** Empty once the points are reached. */
	String pointsToGo;
	/** The points for the next rank are reached, and the rank changes when staff approve it. */
	boolean ready;

	public static Optional<RankBar> of(MemberPanel panel)
	{
		MemberPanel.NextRank next = panel.getNextRank();
		if (!isReachedByPoints(next))
		{
			return Optional.empty();
		}
		double total = panel.getPoints().getTotal();
		boolean startKnown = saysWhereTheCurrentRankStarts(next);
		double start = startKnown ? next.getCurrentRankPoints() : 0;
		boolean ready = hasReachedThePoints(total, next);
		return Optional.of(new RankBar(
			PanelText.trimmed(next.getName()),
			ready ? 1 : Numbers.fraction(total - start, next.getPoints() - start),
			Numbers.whole(startKnown ? start : total),
			Numbers.whole(next.getPoints()),
			ready ? "" : Numbers.whole(next.getPointsToGo()),
			ready));
	}

	// The total is checked too: an answer that leaves the points to go out reads as 0, which is not a member who got there
	private static boolean hasReachedThePoints(double total, MemberPanel.NextRank next)
	{
		return next.getPointsToGo() <= 0 && total >= next.getPoints();
	}

	// A start at or above the next rank cannot be right, and a bar drawn from it would never fill
	private static boolean saysWhereTheCurrentRankStarts(MemberPanel.NextRank next)
	{
		Double start = next.getCurrentRankPoints();
		return start != null && start >= 0 && start < next.getPoints();
	}

	private static boolean isReachedByPoints(MemberPanel.NextRank next)
	{
		return next != null && next.getPoints() > 0;
	}
}
