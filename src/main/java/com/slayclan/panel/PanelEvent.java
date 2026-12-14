package com.slayclan.panel;

import java.util.List;
import lombok.Data;

/**
 * One entry of the bot's event list: a running Wise Old Man competition with its standings, or a kind of
 * recurring event that has nothing running. Field names are the bot's contract and any of them may be missing.
 */
@Data
public class PanelEvent
{
	private boolean running;
	private String title;
	private String kind;
	private String type;
	/** The Wise Old Man metric the competition counts, such as "nex" or "farming". */
	private String metric;
	private String endsAt;
	private Double minimum;
	private double dropBonus;
	private Links links;
	private boolean resultsLoaded;
	/** The bot could not read the standings from Wise Old Man and keeps none from before. */
	private boolean resultsFailed;
	/** Teams and their totals in a team competition, players otherwise. */
	private List<Place> top3;
	private OwnPlace own;

	@Data
	public static class Links
	{
		private String wiseOldMan;
		private String website;
	}

	@Data
	public static class Place
	{
		private int rank;
		private String name;
		private double gained;
	}

	/** The member's own place among all players; the team fields are set only in a team competition. */
	@Data
	public static class OwnPlace
	{
		private int rank;
		private double gained;
		private Boolean reachedMinimum;
		private String team;
		private Integer teamRank;
	}
}
