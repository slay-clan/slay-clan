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
	private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
	private static final String UNKNOWN_ITEM = "Unknown item";
	private static final BiggestDropView NONE = builder().none(true).build();

	boolean none;
	String item;
	String value;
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
			.value(valueText(drop))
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

	private static String valueText(MemberPanel.BiggestDrop drop)
	{
		String whole = Numbers.compact(drop.getValue());
		return isSplit(drop) ? whole + ", your share " + Numbers.compact(drop.getShare()) : whole;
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
