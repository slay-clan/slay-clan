package com.slayclan.panel;

import com.slayclan.config.ClanRankDefinition;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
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
	private static final String WISE_OLD_MAN_SITE = "wiseoldman.net";

	private final MemberPanel panel;
	private final List<ClanRankDefinition> ranks;
	private final List<String> oneOffKinds;
	private final Instant now;

	private EventCards(MemberPanel panel, List<ClanRankDefinition> ranks, List<String> oneOffKinds, Instant now)
	{
		this.panel = panel;
		this.ranks = ranks;
		this.oneOffKinds = oneOffKinds;
		this.now = now;
	}

	/** @param oneOffKinds the bot's kinds for competitions that are no recurring event, from the clan config; those go by their own title */
	public static List<EventCard> of(MemberPanel panel, List<ClanRankDefinition> ranks, List<String> oneOffKinds, Instant now)
	{
		EventCards cards = new EventCards(panel, ranks, oneOffKinds, now);
		return panel.getEvents().stream().map(cards::card).collect(Collectors.toList());
	}

	private EventCard card(PanelEvent event)
	{
		return event.isRunning() ? running(event) : notRunning(event);
	}

	private EventCard notRunning(PanelEvent event)
	{
		String label = kindOf(event).toUpperCase(Locale.ROOT);
		return EventCard.builder()
			.label(label)
			.iconTitle(iconTitle(event))
			.pill("No active " + label)
			.links(links(event))
			.build();
	}

	private EventCard running(PanelEvent event)
	{
		String title = PanelText.trimmed(event.getTitle());
		boolean labelled = hasALabel(event);
		boolean loaded = event.isResultsLoaded();
		return EventCard.builder()
			.label(labelled ? kindOf(event).toUpperCase(Locale.ROOT) : title)
			.name(labelled ? Initialism.of(kindOf(event)).takenOutOf(Words.in(title)).orElse(title) : "")
			.iconTitle(iconTitle(event))
			.pill(TimeLeft.until(event.getEndsAt(), now))
			.running(true)
			.subtitle(isTeamEvent(event) ? "Team event" + PanelText.SEPARATOR + "team standings" : "")
			.rows(loaded ? EventStandings.of(event, panel) : List.of())
			.minimum(showsTheMembersOwnGain(event) ? minimum(event) : null)
			.dropBonus(dropBonus(event))
			.note(loaded ? "" : "Standings are loading")
			.links(links(event))
			.build();
	}

	private static String kindOf(PanelEvent event)
	{
		return PanelText.trimmed(event.getKind());
	}

	static boolean isTeamEvent(PanelEvent event)
	{
		return TEAM_TYPE.equalsIgnoreCase(event.getType());
	}

	// A minimum is the member's own gain against a number, which team standings do not carry
	private static boolean showsTheMembersOwnGain(PanelEvent event)
	{
		return event.isResultsLoaded() && !isTeamEvent(event);
	}

	private boolean hasALabel(PanelEvent event)
	{
		return !kindOf(event).isEmpty() && oneOffKinds.stream().noneMatch(kindOf(event)::equalsIgnoreCase);
	}

	private String iconTitle(PanelEvent event)
	{
		Initialism kind = Initialism.of(kindOf(event));
		return ranks.stream()
			.filter(rank -> kind.isSpelledBy(Words.in(rank.getName())))
			.map(ClanRankDefinition::getIcon)
			.filter(Objects::nonNull)
			.findFirst()
			.orElse(null);
	}

	private static EventCard.Minimum minimum(PanelEvent event)
	{
		double minimum = event.getMinimum() == null ? 0 : event.getMinimum();
		if (minimum <= 0)
		{
			return null;
		}
		double gained = event.getOwn() == null ? 0 : event.getOwn().getGained();
		String unit = MetricUnit.of(event.getMetric());
		String counted = unit.isEmpty() ? Numbers.compact(minimum) : Numbers.compact(minimum) + " " + unit;
		if (reached(event))
		{
			return new EventCard.Minimum(1, counted + " reached", true);
		}
		return new EventCard.Minimum(Numbers.fraction(gained, minimum), Numbers.compact(gained) + " of " + counted + " to count", false);
	}

	// The bot's own verdict when it gives one, so the panel and the event payout never disagree
	private static boolean reached(PanelEvent event)
	{
		PanelEvent.OwnPlace own = event.getOwn();
		if (own == null)
		{
			return false;
		}
		return own.getReachedMinimum() != null ? own.getReachedMinimum() : own.getGained() >= event.getMinimum();
	}

	private static String dropBonus(PanelEvent event)
	{
		double bonus = event.getDropBonus();
		return bonus > 1 ? BigDecimal.valueOf(bonus).stripTrailingZeros().toPlainString() + "x drops for taking part" : "";
	}

	private static List<EventCard.Link> links(PanelEvent event)
	{
		PanelEvent.Links links = event.getLinks();
		if (links == null)
		{
			return List.of();
		}
		return Stream.of(links.getWiseOldMan(), links.getWebsite())
			.map(EventCards::browsable)
			.flatMap(Optional::stream)
			.map(page -> new EventCard.Link(siteName(page), page.toString()))
			.collect(Collectors.toList());
	}

	private static String siteName(HttpUrl page)
	{
		String site = page.host().replaceFirst("^www\\.", "");
		return WISE_OLD_MAN_SITE.equals(site) ? WISE_OLD_MAN : site;
	}

	// The link opens in the member's browser, so nothing but a web page over TLS is ever offered
	private static Optional<HttpUrl> browsable(String url)
	{
		return Optional.ofNullable(url).map(HttpUrl::parse).filter(HttpUrl::isHttps);
	}
}
