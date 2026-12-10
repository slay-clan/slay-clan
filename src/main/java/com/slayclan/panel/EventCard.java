package com.slayclan.panel;

import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class EventCard
{
	/** The kind in capitals such as "BOTW", or the competition's own title when it is no recurring kind. */
	String label;
	@Builder.Default
	String name = "";
	/** The in-game clan title whose picture the event uses, null for none. */
	String iconTitle;
	String pill;
	boolean running;
	@Builder.Default
	String subtitle = "";
	@Builder.Default
	List<Row> rows = List.of();
	/** Null when the event has no minimum to count. */
	Minimum minimum;
	@Builder.Default
	String dropBonus = "";
	@Builder.Default
	String note = "";
	@Builder.Default
	List<Link> links = List.of();

	@Value
	@Builder
	public static class Row
	{
		@Builder.Default
		String place = "";
		/** 1 to 3 for the first three places, 0 otherwise. */
		int medal;
		@Builder.Default
		String name = "";
		@Builder.Default
		String score = "";
		boolean own;
		/** Stands for the places left out between the top and the member's own. */
		boolean gap;

		static Row gap()
		{
			return Row.builder().gap(true).build();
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
