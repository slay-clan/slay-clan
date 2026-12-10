package com.slayclan.panel;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Value;

@Value
@Builder(access = AccessLevel.PRIVATE)
class BiggestDropView
{
	private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
	private static final String UNKNOWN_ITEM = "Unknown item";
	private static final BiggestDropView NONE = builder().none(true).build();

	boolean none;
	String item;
	String value;
	/** Empty when the member kept the whole drop. */
	String shareNote;
	/** Empty when an older bot sent none or the drop was saved before the bot kept it. */
	String source;
	String date;

	/** Null when the bot is too old to send the drop, so the panel does not claim there was none. */
	static BiggestDropView of(MemberPanel panel)
	{
		if (!panel.sends("biggestDrop"))
		{
			return null;
		}
		MemberPanel.BiggestDrop drop = panel.getBiggestDrop();
		if (drop == null)
		{
			return NONE;
		}
		return builder()
			.item(itemText(PanelText.trimmed(drop.getItem())))
			.value(Numbers.compact(drop.getValue()))
			.shareNote(shareNote(drop))
			.source(PanelText.trimmed(drop.getSource()))
			.date(dateText(PanelText.trimmed(drop.getDate())))
			.build();
	}

	boolean isEmpty()
	{
		return none;
	}

	private static String itemText(String item)
	{
		return item.isEmpty() ? UNKNOWN_ITEM : item;
	}

	private static String shareNote(MemberPanel.BiggestDrop drop)
	{
		return isSplit(drop) ? "Your share " + Numbers.compact(drop.getShare()) : "";
	}

	private static boolean isSplit(MemberPanel.BiggestDrop drop)
	{
		return drop.getShare() > 0 && drop.getShare() < drop.getValue();
	}

	String dateAfterSource()
	{
		return PanelText.SEPARATOR + date;
	}

	private static String dateText(String date)
	{
		try
		{
			return SHORT_DATE.format(LocalDate.parse(date));
		}
		catch (DateTimeParseException e)
		{
			return date;
		}
	}
}
