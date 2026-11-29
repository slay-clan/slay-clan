package com.slayclan.panel;

import com.slayclan.config.ClanRankDefinition;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import okhttp3.HttpUrl;

/**
 * Turns the bot's event list into the boxes of the Events tab. Which events run, their titles, standings,
 * minimums and links all come from the bot; the picture comes from the clan rank named after the event kind.
 */
public final class EventCards
{
	private static final String TEAM_TYPE = "team";
	private static final String WISE_OLD_MAN = "Wise Old Man";
	// The bot finds the member by any of their accounts and does not say which, so the row cannot name one
	private static final String OWN_ROW_NAME = "You";
	private static final int MEDALS = 3;

	private EventCards()
	{
	}

	/** @param oneOffKinds the bot's kinds for competitions that are no recurring event, from the clan config; those go by their own title */
	public static List<EventCard> of(MemberPanel panel, List<ClanRankDefinition> ranks, List<String> oneOffKinds, Instant now)
	{
		return panel.getEvents().stream().map(event -> card(event, panel, ranks, oneOffKinds, now)).collect(Collectors.toList());
	}

	private static EventCard card(PanelEvent event, MemberPanel panel, List<ClanRankDefinition> ranks, List<String> oneOffKinds, Instant now)
	{
		String kind = PanelText.trimmed(event.getKind());
		String icon = iconTitle(kind, ranks);
		if (!event.isRunning())
		{
			String label = kind.toUpperCase(Locale.ROOT);
			return new EventCard(label, "", icon, "No active " + label, false, "", List.of(), null, "", "", links(event));
		}
		String title = PanelText.trimmed(event.getTitle());
		boolean labelled = hasALabel(kind, oneOffKinds);
		boolean team = TEAM_TYPE.equalsIgnoreCase(event.getType());
		boolean loaded = event.isResultsLoaded();
		return new EventCard(
			labelled ? kind.toUpperCase(Locale.ROOT) : title,
			labelled ? Initialism.without(title, kind) : "",
			icon,
			TimeLeft.until(event.getEndsAt(), now),
			true,
			team ? "Team event" + PanelText.SEPARATOR + "team standings" : "",
			loaded ? rows(event, panel, team) : List.of(),
			showsTheMembersOwnGain(loaded, team) ? minimum(event) : null,
			dropBonus(event.getDropBonus()),
			loaded ? "" : "Standings are loading",
			links(event));
	}

	// A minimum is the member's own gain against a number, which team standings do not carry
	private static boolean showsTheMembersOwnGain(boolean standingsLoaded, boolean teamEvent)
	{
		return standingsLoaded && !teamEvent;
	}

	private static boolean hasALabel(String kind, List<String> oneOffKinds)
	{
		return !kind.isEmpty() && oneOffKinds.stream().noneMatch(kind::equalsIgnoreCase);
	}

	private static String iconTitle(String kind, List<ClanRankDefinition> ranks)
	{
		return ranks.stream()
			.filter(rank -> Initialism.spells(rank.getName(), kind))
			.map(ClanRankDefinition::getIcon)
			.filter(Objects::nonNull)
			.findFirst()
			.orElse(null);
	}

	private static List<EventCard.Row> rows(PanelEvent event, MemberPanel panel, boolean team)
	{
		List<PanelEvent.Place> top = MemberPanel.present(event.getTop3());
		PanelEvent.OwnPlace own = event.getOwn();
		List<EventCard.Row> rows = new ArrayList<>();
		for (PanelEvent.Place place : top)
		{
			boolean mine = team ? isOwnTeam(place, own) : isOwnAccount(place, own, panel);
			String name = PanelText.trimmed(place.getName()) + (mine ? ownMark(team) : "");
			rows.add(new EventCard.Row(String.valueOf(place.getRank()), medal(place.getRank()), name, Numbers.compact(place.getGained()), mine, false));
		}
		if (nothingOfTheMembersToAdd(own, rows))
		{
			return rows;
		}
		int lastShown = top.isEmpty() ? 0 : top.get(top.size() - 1).getRank();
		if (team)
		{
			addOwnTeamBelow(rows, own, lastShown);
		}
		else
		{
			addBelow(rows, lastShown, own.getRank(), OWN_ROW_NAME, Numbers.compact(own.getGained()));
		}
		return rows;
	}

	private static boolean nothingOfTheMembersToAdd(PanelEvent.OwnPlace own, List<EventCard.Row> rows)
	{
		return own == null || rows.stream().anyMatch(EventCard.Row::isOwn);
	}

	// The bot gives the team's place but not its total, which only the top three carry
	private static void addOwnTeamBelow(List<EventCard.Row> rows, PanelEvent.OwnPlace own, int lastShown)
	{
		if (isInAPlacedTeam(own))
		{
			addBelow(rows, lastShown, own.getTeamRank(), own.getTeam() + ownMark(true), "");
		}
	}

	private static boolean isInAPlacedTeam(PanelEvent.OwnPlace own)
	{
		return own.getTeam() != null && own.getTeamRank() != null;
	}

	private static void addBelow(List<EventCard.Row> rows, int lastShown, int rank, String name, String score)
	{
		if (rank > lastShown + 1)
		{
			rows.add(EventCard.Row.gap());
		}
		rows.add(new EventCard.Row(String.valueOf(rank), medal(rank), name, score, true, false));
	}

	private static String ownMark(boolean team)
	{
		return team ? " (yours)" : " (you)";
	}

	private static int medal(int rank)
	{
		return isAMedalPlace(rank) ? rank : 0;
	}

	private static boolean isAMedalPlace(int rank)
	{
		return rank >= 1 && rank <= MEDALS;
	}

	private static boolean isOwnTeam(PanelEvent.Place place, PanelEvent.OwnPlace own)
	{
		return own != null && own.getTeam() != null && own.getTeam().equals(place.getName());
	}

	private static boolean isOwnAccount(PanelEvent.Place place, PanelEvent.OwnPlace own, MemberPanel panel)
	{
		return own != null && Stream.concat(Stream.of(panel.getRsn()), panel.getAlts().stream())
			.anyMatch(account -> AccountList.sameAccount(account, place.getName()));
	}

	private static EventCard.Minimum minimum(PanelEvent event)
	{
		double minimum = event.getMinimum() == null ? 0 : event.getMinimum();
		if (minimum <= 0)
		{
			return null;
		}
		PanelEvent.OwnPlace own = event.getOwn();
		double gained = own == null ? 0 : own.getGained();
		String counted = counted(Numbers.compact(minimum), MetricUnit.of(event.getMetric()));
		if (reached(own, minimum))
		{
			return new EventCard.Minimum(1, counted + " reached", true);
		}
		return new EventCard.Minimum(Numbers.fraction(gained, minimum), Numbers.compact(gained) + " of " + counted + " to count", false);
	}

	private static String counted(String amount, String unit)
	{
		return unit.isEmpty() ? amount : amount + " " + unit;
	}

	// The bot's own verdict when it gives one, so the panel and the event payout never disagree
	private static boolean reached(PanelEvent.OwnPlace own, double minimum)
	{
		if (own == null)
		{
			return false;
		}
		return own.getReachedMinimum() != null ? own.getReachedMinimum() : own.getGained() >= minimum;
	}

	private static String dropBonus(double bonus)
	{
		return bonus > 1 ? BigDecimal.valueOf(bonus).stripTrailingZeros().toPlainString() + "x drops for taking part" : "";
	}

	private static List<EventCard.Link> links(PanelEvent event)
	{
		PanelEvent.Links links = event.getLinks();
		if (links == null)
		{
			return List.of();
		}
		List<EventCard.Link> shown = new ArrayList<>();
		HttpUrl wiseOldMan = browsable(links.getWiseOldMan());
		if (wiseOldMan != null)
		{
			shown.add(new EventCard.Link(WISE_OLD_MAN, wiseOldMan.toString()));
		}
		HttpUrl website = browsable(links.getWebsite());
		if (website != null)
		{
			shown.add(new EventCard.Link(website.host().replaceFirst("^www\\.", ""), website.toString()));
		}
		return shown;
	}

	// The link opens in the member's browser, so nothing but a web page over TLS is ever offered
	private static HttpUrl browsable(String url)
	{
		HttpUrl parsed = url == null ? null : HttpUrl.parse(url);
		return isAWebPageOverTls(parsed) ? parsed : null;
	}

	private static boolean isAWebPageOverTls(HttpUrl url)
	{
		return url != null && url.isHttps();
	}
}
