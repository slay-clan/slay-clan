package com.slayclan.panel;

import com.slayclan.config.ClanRankDefinition;
import com.slayclan.config.PanelSettings;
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
 * minimums and links all come from the bot; the picture comes from the clan config's picture for the event kind,
 * or else from the clan rank named after the kind.
 */
public final class EventCards
{
	private static final String TEAM_TYPE = "team";
	private static final String WISE_OLD_MAN = "Wise Old Man";
	private static final String WISE_OLD_MAN_SITE = "wiseoldman.net";
	private static final String STANDINGS_LOADING = "Standings are loading";
	private static final String STANDINGS_NOT_FETCHED = "Standings could not be fetched";

	private final MemberPanel panel;
	private final List<ClanRankDefinition> ranks;
	private final PanelSettings settings;
	private final Instant now;
	private final boolean botReached;

	private EventCards(PanelSources sources, List<ClanRankDefinition> ranks, PanelSettings settings)
	{
		this.panel = sources.getMember();
		this.ranks = ranks;
		this.settings = settings;
		this.now = sources.getNow();
		this.botReached = sources.isBotReached();
	}

	public static List<EventCard> of(PanelSources sources, List<ClanRankDefinition> ranks, PanelSettings settings)
	{
		EventCards cards = new EventCards(sources, ranks, settings);
		return cards.panel.getEvents().stream()
			.filter(event -> !cards.isTakenByARunningEvent(event))
			.map(cards::card)
			.collect(Collectors.toList());
	}

	// Staff can give an event titled "BOTW - Obor" another kind, and the bot then still lists "No active BOTW" beside it
	private boolean isTakenByARunningEvent(PanelEvent event)
	{
		return !event.isRunning() && panel.getEvents().stream().filter(PanelEvent::isRunning).anyMatch(running -> runsAs(running, kindOf(event)));
	}

	private static boolean runsAs(PanelEvent running, String kind)
	{
		return kind.equalsIgnoreCase(kindOf(running)) || Initialism.of(kind).takenOutOf(Words.in(PanelText.trimmed(running.getTitle()))).isPresent();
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
			.note(standingsNote(event))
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

	private String standingsNote(PanelEvent event)
	{
		if (event.isResultsLoaded())
		{
			return "";
		}
		return standingsCouldNotBeFetched(event) ? STANDINGS_NOT_FETCHED : STANDINGS_LOADING;
	}

	// While the bot cannot be reached, the standings it had not loaded yet will not arrive either
	private boolean standingsCouldNotBeFetched(PanelEvent event)
	{
		return !botReached || event.isResultsFailed();
	}

	private boolean hasALabel(PanelEvent event)
	{
		return !kindOf(event).isEmpty() && settings.getOneOffEventKinds().stream().noneMatch(kindOf(event)::equalsIgnoreCase);
	}

	/** Null when neither the clan config nor a clan rank gives the kind a picture, so the panel draws its own sign. */
	private String iconTitle(PanelEvent event)
	{
		return settings.eventIconOf(kindOf(event)).orElseGet(() -> rankPictureNamedAfter(kindOf(event)));
	}

	private String rankPictureNamedAfter(String kind)
	{
		Initialism letters = Initialism.of(kind);
		return ranks.stream()
			.filter(rank -> letters.isSpelledBy(Words.in(rank.getName())))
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
