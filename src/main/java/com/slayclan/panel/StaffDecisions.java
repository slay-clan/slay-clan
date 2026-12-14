package com.slayclan.panel;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import lombok.Value;

final class StaffDecisions
{
	private static final String KEY = "recentDecisions";
	private static final String REJECTED = "rejected";
	private static final String APPROVED = "approved";
	private static final String DROP = "drop";

	private StaffDecisions()
	{
	}

	/** Null when the bot is too old to send the decisions, so the panel does not claim staff reviewed nothing. */
	static List<Line> sentBy(MemberPanel panel)
	{
		if (!panel.sends(KEY))
		{
			return null;
		}
		return panel.getRecentDecisions() == null ? List.of() : of(panel.getRecentDecisions());
	}

	static List<Line> of(List<MemberPanel.RecentDecision> decisions)
	{
		return decisions.stream()
			.map(decision -> new Line(WaitingPosts.labelled(PanelText.trimmed(decision.getKind()), PanelText.trimmed(decision.getTitle())),
				outcome(decision), gavePoints(decision)))
			.collect(Collectors.toList());
	}

	private static boolean gavePoints(MemberPanel.RecentDecision decision)
	{
		return decision.isApproved() && decision.getPoints() >= 0;
	}

	private static String outcome(MemberPanel.RecentDecision decision)
	{
		if (!decision.isApproved())
		{
			return REJECTED;
		}
		if (approvedWithoutPoints(decision))
		{
			return APPROVED;
		}
		return (decision.getPoints() >= 0 ? "+" : "") + points(decision.getPoints());
	}

	private static boolean approvedWithoutPoints(MemberPanel.RecentDecision decision)
	{
		return decision.getPoints() == 0 && !isDrop(decision);
	}

	private static boolean isDrop(MemberPanel.RecentDecision decision)
	{
		return DROP.equals(PanelText.trimmed(decision.getKind()));
	}

	// A share of a split drop can be 2.5, which a whole number would hide
	private static String points(double points)
	{
		DecimalFormat format = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.US));
		format.setRoundingMode(RoundingMode.HALF_UP);
		return format.format(points);
	}

	@Value
	static class Line
	{
		String label;
		String outcome;
		/** False for a rejection or points taken away. */
		boolean gain;
	}
}
