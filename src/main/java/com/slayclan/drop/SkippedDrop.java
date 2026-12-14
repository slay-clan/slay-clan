package com.slayclan.drop;

import com.slayclan.notsent.NotSentPost;
import com.slayclan.notsent.NotSentReason;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SkippedDrop
{
	String itemName;
	long value;
	NotSentReason reason;
	/** The finished item a piece is valued by; null for every other reason. */
	String finishedItem;

	public SkippedDrop(String itemName, long value, NotSentReason reason)
	{
		this(itemName, value, reason, null);
	}

	static SkippedDrop withoutGePrice(String pieceName, String finishedItem)
	{
		return new SkippedDrop(pieceName, 0, NotSentReason.NO_GE_PRICE, finishedItem);
	}

	public NotSentPost asNotSent()
	{
		return new NotSentPost(itemName, reason);
	}

	public String logReason()
	{
		switch (reason)
		{
			case STACKABLE:
				return "stackable items do not count";
			case STACKABLE_PILE:
				return "only a single stackable item counts";
			case NO_DROP_POINTS:
				return "the DROP task sets no valuePerPoint";
			case NO_GE_PRICE:
				return "valueOf '" + finishedItem + "' has no GE price";
			case SOURCE_NEVER_COUNTS:
				return "its loot source is in the clan config's ignoredLootSources";
			default:
				return reason.getMemberText();
		}
	}
}
