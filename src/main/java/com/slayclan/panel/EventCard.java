package com.slayclan.panel;

import java.util.List;
import lombok.Value;

@Value
public class EventCard
{
	/** The kind in capitals such as "BOTW", or the competition's own title when it is no recurring kind. */
	String label;
	String name;
	/** The in-game clan title whose picture the event uses, null for none. */
	String iconTitle;
	String pill;
	boolean running;
	String subtitle;
	List<Row> rows;
	/** Null when the event has no minimum to count. */
	Minimum minimum;
	String dropBonus;
	String note;
	List<Link> links;

	@Value
	public static class Row
	{
		String place;
		/** 1 to 3 for the first three places, 0 otherwise. */
		int medal;
		String name;
		String score;
		boolean own;
		/** Stands for the places left out between the top and the member's own. */
		boolean gap;

		static Row gap()
		{
			return new Row("", 0, "", "", false, true);
		}
	}

	@Value
	public static class Minimum
	{
		double fraction;
		String text;
		boolean reached;
	}

	@Value
	public static class Link
	{
		String label;
		String url;
	}
}
