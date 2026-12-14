package com.slayclan.notsent;

import lombok.Getter;

/** The texts are in the words the side panel shows the member. */
public enum NotSentReason
{
	STACKABLE("stackable, never counts"),
	STACKABLE_PILE("more than one of a stackable item"),
	NO_DROP_POINTS("drop points not set up by staff"),
	NO_GE_PRICE("the finished item has no GE price"),
	NOT_ALL_CLAN("a non-clan player was in the team"),
	TEAM_UNKNOWN("the team could not be checked"),
	WRONG_WORLD("wrong world type"),
	SOURCE_NEVER_COUNTS("this loot source never counts");

	@Getter
	private final String memberText;

	NotSentReason(String memberText)
	{
		this.memberText = memberText;
	}
}
