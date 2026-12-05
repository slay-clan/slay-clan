package com.slayclan.panel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The lines under an event: the top three the bot sends, with the member's own place marked among them or added
 * below. In a team competition the lines are teams.
 */
final class EventStandings
{
	// The bot finds the member by any of their accounts and does not say which, so the row cannot name one
	private static final String OWN_ROW_NAME = "You";
	private static final int MEDALS = 3;

	private final PanelEvent event;
	private final MemberPanel panel;
	private final boolean team;

	private EventStandings(PanelEvent event, MemberPanel panel)
	{
		this.event = event;
		this.panel = panel;
		this.team = EventCards.isTeamEvent(event);
	}

	static List<EventCard.Row> of(PanelEvent event, MemberPanel panel)
	{
		return new EventStandings(event, panel).rows();
	}

	private List<EventCard.Row> rows()
	{
		List<PanelEvent.Place> top = MemberPanel.present(event.getTop3());
		List<EventCard.Row> rows = new ArrayList<>();
		top.forEach(place -> rows.add(placeRow(place)));
		if (nothingOfTheMembersToAdd(rows))
		{
			return rows;
		}
		int lastShown = top.isEmpty() ? 0 : top.get(top.size() - 1).getRank();
		ownRowBelow().ifPresent(own ->
		{
			if (ownRank() > lastShown + 1)
			{
				rows.add(EventCard.Row.gap());
			}
			rows.add(own);
		});
		return rows;
	}

	private EventCard.Row placeRow(PanelEvent.Place place)
	{
		boolean mine = isTheMembers(place);
		String name = PanelText.trimmed(place.getName()) + (mine ? ownMark() : "");
		return row(place.getRank(), name, Numbers.compact(place.getGained()), mine);
	}

	private static EventCard.Row row(int rank, String name, String score, boolean own)
	{
		return EventCard.Row.builder().place(String.valueOf(rank)).medal(medal(rank)).name(name).score(score).own(own).build();
	}

	private boolean isTheMembers(PanelEvent.Place place)
	{
		return team ? isOwnTeam(place) : isOwnAccount(place);
	}

	private boolean isOwnTeam(PanelEvent.Place place)
	{
		PanelEvent.OwnPlace own = event.getOwn();
		return own != null && own.getTeam() != null && own.getTeam().equals(place.getName());
	}

	private boolean isOwnAccount(PanelEvent.Place place)
	{
		return event.getOwn() != null && Stream.concat(Stream.of(panel.getRsn()), panel.getAlts().stream())
			.anyMatch(account -> AccountList.sameAccount(account, place.getName()));
	}

	private boolean nothingOfTheMembersToAdd(List<EventCard.Row> rows)
	{
		return event.getOwn() == null || rows.stream().anyMatch(EventCard.Row::isOwn);
	}

	// The bot gives the team's place but not its total, which only the top three carry
	private Optional<EventCard.Row> ownRowBelow()
	{
		PanelEvent.OwnPlace own = event.getOwn();
		if (!team)
		{
			return Optional.of(row(own.getRank(), OWN_ROW_NAME, Numbers.compact(own.getGained()), true));
		}
		if (!isInAPlacedTeam())
		{
			return Optional.empty();
		}
		return Optional.of(row(own.getTeamRank(), own.getTeam() + ownMark(), "", true));
	}

	private boolean isInAPlacedTeam()
	{
		return event.getOwn().getTeam() != null && event.getOwn().getTeamRank() != null;
	}

	private int ownRank()
	{
		return team ? event.getOwn().getTeamRank() : event.getOwn().getRank();
	}

	private String ownMark()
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
}
