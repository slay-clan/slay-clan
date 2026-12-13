package com.slayclan.panel;

import com.slayclan.buyin.WaitingTrades;
import com.slayclan.config.DiscordLink;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import lombok.Value;

@Value
public class StaffView
{
	List<Line> holding;
	List<Line> toPay;
	/** Null when the bot sends no clan cash. */
	ClanCash clanCash;
	List<OpenList> lists;
	/** Only the kinds with a post waiting. */
	List<Queue> queues;
	/** Whether the bot's answer alone lights the dot; the member's own unanswered trades are added by {@link #waits}. */
	boolean anythingWaiting;

	@Value
	public static class Line
	{
		String text;
		String amount;
		boolean own;
	}

	@Value
	public static class ClanCash
	{
		String total;
		/** Largest first. */
		List<Line> holders;
	}

	@Value
	public static class OpenList
	{
		/** Tells the lists apart for as long as the client runs, so an opened one stays open. */
		String key;
		/** Empty for an older bot, or a kind this client does not know. */
		String kind;
		String title;
		String state;
		PillLook stateLook;
		String potAndSummary;
		List<String> warnings;
		/** Null when the bot gave no Discord link. */
		String link;
		List<Row> rows;
		List<Line> holdings;
		String total;
		List<String> payLines;
		List<Line> after;

		boolean isBuyIns()
		{
			return BUY_INS_KIND.equals(kind);
		}

		boolean isPayouts()
		{
			return PAYOUTS_KIND.equals(kind);
		}

		boolean isOfUnknownKind()
		{
			return !isBuyIns() && !isPayouts();
		}
	}

	@Value
	public static class Row
	{
		String number;
		String text;
		String amount;
		String tooltip;
		boolean paid;
	}

	@Value
	public static class Queue
	{
		String key;
		String label;
		int count;
		/** Oldest first. */
		List<Post> posts;
		/** How many waiting posts the bot left out of its answer. */
		int notListed;
	}

	@Value
	public static class Post
	{
		String label;
		String waited;
		/** Null when the bot gave no Discord link, so the post opens nothing. */
		String link;
	}

	private static final String TAKING_BUY_INS = "taking-buy-ins";
	private static final String WAITING_FOR_APPROVAL = "waiting-for-approval";
	private static final String PAYING_OUT = "paying-out";
	private static final String BUY_INS_KIND = "buy-ins";
	private static final String PAYOUTS_KIND = "payouts";
	private static final Map<String, String> TITLE_PREFIXES = Map.of(BUY_INS_KIND, "Buy-ins: ", PAYOUTS_KIND, "Payouts: ");
	private static final Map<String, String> QUEUE_LABELS = Map.of(
		"tasks", "Tasks to review",
		"drops", "Drops to review",
		"pbs", "PBs to review",
		"applications", "Applications",
		"rank-ups", "Rank-up requests");

	/** @return null for a member the bot sends no staff block */
	static StaffView of(StaffBlock staff, Instant now)
	{
		return of(staff, now, ZoneId.systemDefault());
	}

	static StaffView of(StaffBlock staff, Instant now, ZoneId zone)
	{
		if (staff == null)
		{
			return null;
		}
		StaffBlock.BuyIns buyIns = staff.getBuyIns() == null ? new StaffBlock.BuyIns() : staff.getBuyIns();
		List<Line> toPay = mapped(buyIns.getToPay(), StaffView::payLine);
		List<StaffBlock.OpenList> lists = MemberPanel.present(staff.getLists());
		List<Queue> queues = mapped(staff.getWaiting(), waiting -> queue(waiting, now)).stream()
			.filter(queue -> queue.getCount() > 0)
			.collect(Collectors.toUnmodifiableList());
		boolean somethingWaits = !toPay.isEmpty() || !queues.isEmpty() || aListWaitsForApproval(lists);
		return new StaffView(
			mapped(buyIns.getHolding(), holding -> new Line("You hold in " + PanelText.trimmed(holding.getEvent()), gp(holding.getGp()), false)),
			toPay,
			clanCash(staff.getClanCash()),
			IntStream.range(0, lists.size()).mapToObj(index -> openList(lists.get(index), index, zone)).collect(Collectors.toUnmodifiableList()),
			queues,
			somethingWaits);
	}

	/** The yellow dot: lit for staff while the bot says something waits or one of their own trades is unanswered. */
	static boolean waits(StaffView staff, WaitingTrades ownTrades)
	{
		return staff != null && (staff.isAnythingWaiting() || !ownTrades.getTrades().isEmpty());
	}

	private static boolean aListWaitsForApproval(List<StaffBlock.OpenList> lists)
	{
		return lists.stream().anyMatch(list -> WAITING_FOR_APPROVAL.equals(PanelText.trimmed(list.getState())));
	}

	private static Line payLine(StaffBlock.ToPay row)
	{
		String event = PanelText.trimmed(row.getEvent());
		String whom = "Pay " + PanelText.trimmed(row.getMember());
		return new Line(event.isEmpty() ? whom : whom + PanelText.SEPARATOR + event, gp(row.getGp()), false);
	}

	private static ClanCash clanCash(StaffBlock.ClanCash cash)
	{
		if (cash == null)
		{
			return null;
		}
		List<Line> holders = MemberPanel.present(cash.getHolders()).stream()
			.sorted(Comparator.comparingDouble(StaffView::held).reversed())
			.map(holder -> new Line(PanelText.trimmed(holder.getName()) + (holder.isYou() ? " (you)" : ""), gp(holder.getGp()), holder.isYou()))
			.collect(Collectors.toUnmodifiableList());
		return new ClanCash(gp(cash.getTotal()), holders);
	}

	private static double held(StaffBlock.Holder holder)
	{
		return holder.getGp() == null ? 0 : holder.getGp();
	}

	private static OpenList openList(StaffBlock.OpenList list, int index, ZoneId zone)
	{
		String kind = PanelText.trimmed(list.getKind());
		String title = PanelText.trimmed(list.getTitle());
		String link = DiscordLink.checked(list.getLink()).orElse(null);
		String state = PanelText.trimmed(list.getState());
		return new OpenList(
			link == null ? "list:" + kind + ":" + title + ":" + index : "list:" + link,
			kind,
			withoutKindPrefix(kind, title),
			inWords(state),
			stateLook(state),
			potAndSummary(list),
			texts(list.getWarnings()),
			link,
			mapped(list.getRows(), row -> BUY_INS_KIND.equals(kind) ? buyInRow(row, zone) : payoutRow(row)),
			holderLines(list.getHoldings(), ""),
			gp(list.getTotal()),
			texts(list.getPayLines()),
			holderLines(list.getAfter(), " holds"));
	}

	private static String withoutKindPrefix(String kind, String title)
	{
		return startsWithItsKindPrefix(kind, title) ? title.substring(TITLE_PREFIXES.get(kind).length()).trim() : title;
	}

	private static boolean startsWithItsKindPrefix(String kind, String title)
	{
		return TITLE_PREFIXES.containsKey(kind) && title.startsWith(TITLE_PREFIXES.get(kind));
	}

	private static String numberOf(StaffBlock.Row row)
	{
		return row.getNumber() == null ? "" : row.getNumber().toString();
	}

	private static Row payoutRow(StaffBlock.Row row)
	{
		String text = PanelText.trimmed(row.getText());
		return new Row(numberOf(row), text, gp(row.getGp()), text, Boolean.TRUE.equals(row.getPaid()));
	}

	private static String payerOf(StaffBlock.Row row, BuyInRowText parts)
	{
		String payer = PanelText.trimmed(row.getPayer());
		return payer.isEmpty() ? parts.getPayer() : payer;
	}

	private static Row buyInRow(StaffBlock.Row row, ZoneId zone)
	{
		String text = PanelText.trimmed(row.getText());
		BuyInRowText parts = BuyInRowText.of(text);
		String amount = row.getGp() == null ? parts.getAmount() : gp(row.getGp());
		return new Row(numberOf(row), payerOf(row, parts), amount, BuyInRowText.withDay(text, row.getRecordedAt(), zone), Boolean.TRUE.equals(row.getPaid()));
	}

	private static String inWords(String state)
	{
		switch (state)
		{
			case TAKING_BUY_INS:
				return "taking buy-ins";
			case WAITING_FOR_APPROVAL:
				return "to approve";
			default:
				return state.replace('-', ' ');
		}
	}

	private static PillLook stateLook(String state)
	{
		switch (state)
		{
			case TAKING_BUY_INS:
				return PillLook.WAIT;
			case WAITING_FOR_APPROVAL:
				return PillLook.REVIEW;
			case PAYING_OUT:
				return PillLook.LIVE;
			default:
				return PillLook.QUIET;
		}
	}

	private static String potAndSummary(StaffBlock.OpenList list)
	{
		return Stream.of(list.getPot() == null ? "" : "Pot " + gp(list.getPot()), PanelText.trimmed(list.getSummary()))
			.filter(part -> !part.isEmpty())
			.collect(Collectors.joining(PanelText.SEPARATOR));
	}

	private static List<Line> holderLines(List<StaffBlock.Holder> holders, String after)
	{
		return mapped(holders, holder -> new Line(PanelText.trimmed(holder.getName()) + after, gp(holder.getGp()), false));
	}

	private static Queue queue(StaffBlock.Waiting waiting, Instant now)
	{
		String kind = PanelText.trimmed(waiting.getKind());
		List<Post> posts = mapped(waiting.getPosts(), post -> post(post, now));
		int count = waiting.getCount() == null ? posts.size() : Math.max(waiting.getCount(), posts.size());
		return new Queue("waiting:" + kind, QUEUE_LABELS.getOrDefault(kind, kind), count, posts, count - posts.size());
	}

	private static Post post(StaffBlock.Post post, Instant now)
	{
		String who = PanelText.trimmed(post.getWho());
		String what = PanelText.trimmed(post.getWhat());
		return new Post(what.isEmpty() ? who : who + PanelText.SEPARATOR + what, waited(post.getPostedAt(), now), DiscordLink.checked(post.getLink()).orElse(null));
	}

	/** Such as "3 d", "5 h" or "20 min"; empty when the bot's time cannot be read. */
	static String waited(String postedAt, Instant now)
	{
		Duration waited;
		try
		{
			waited = Duration.between(OffsetDateTime.parse(PanelText.trimmed(postedAt)).toInstant(), now);
		}
		catch (DateTimeParseException unreadable)
		{
			return "";
		}
		if (waited.toDays() > 0)
		{
			return waited.toDays() + " d";
		}
		if (waited.toHours() > 0)
		{
			return waited.toHours() + " h";
		}
		return waited.toMinutes() > 0 ? waited.toMinutes() + " min" : "now";
	}

	private static String gp(Double amount)
	{
		return amount == null ? "" : Numbers.compact(amount);
	}

	private static List<String> texts(List<String> texts)
	{
		return mapped(texts, PanelText::trimmed);
	}

	private static <T, R> List<R> mapped(List<T> list, Function<T, R> shown)
	{
		return MemberPanel.present(list).stream().map(shown).collect(Collectors.toUnmodifiableList());
	}
}
