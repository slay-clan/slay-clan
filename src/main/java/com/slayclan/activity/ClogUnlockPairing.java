package com.slayclan.activity;

import com.slayclan.task.Names;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.Value;

/**
 * Pairs the game's "New item added to your collection log" line with the item received around the same tick, so
 * the post carries the id the log lists that item under. A lookup by name cannot tell apart log entries that share
 * a name, such as the Graceful hood from Rooftop Agility and from Brimhaven. A line that finds no item of its name within the
 * window, such as for an item sent straight to the bank, is posted with the id looked up by its name. So is a line
 * whose only same-name item is no log entry, such as a Graceful hood of another colour taken from the bank.
 *
 * @param <A> what was true when the line arrived, such as the account and the time, posted with the line however
 *            late it goes out
 */
public class ClogUnlockPairing<A>
{
	// Loot and inventory changes reach the plugin on the line's own tick or the one after; a little slack on top
	public static final int WINDOW_TICKS = 2;

	private final IntFunction<String> nameOf;
	private final IntFunction<OptionalInt> logIdOf;
	private final ToIntFunction<String> idByName;
	private final BiConsumer<ClogUnlock, A> post;
	private final List<Ticked<Integer>> received = new ArrayList<>();
	private final List<Ticked<Line<A>>> waiting = new ArrayList<>();
	private final List<Ticked<Integer>> taken = new ArrayList<>();

	/**
	 * @param logIdOf the id the full log lists a received item under, which can differ from the id received (a noted
	 *                item, a look-alike the game counts as one slot); empty when the item is no log entry
	 * @param idByName the fallback lookup, -1 when the name is unknown
	 */
	public ClogUnlockPairing(IntFunction<String> nameOf, IntFunction<OptionalInt> logIdOf,
		ToIntFunction<String> idByName, BiConsumer<ClogUnlock, A> post)
	{
		this.nameOf = nameOf;
		this.logIdOf = logIdOf;
		this.idByName = idByName;
		this.post = post;
	}

	// The Loot Tracker and the inventory both report the same drop, and one id can unlock only one log slot
	public void onReceived(int itemId, int tick)
	{
		if (alreadyReported(itemId))
		{
			return;
		}
		Ticked<Integer> item = new Ticked<>(itemId, tick);
		Optional<Ticked<Line<A>>> unlock = takeFirst(waiting, line -> isLogEntryNamed(itemId, line.getValue().getName()));
		if (unlock.isPresent())
		{
			postReceived(unlock.get().getValue(), item);
		}
		else
		{
			received.add(item);
		}
	}

	public void onUnlock(String name, int tick, A arrival)
	{
		Line<A> line = new Line<>(name, arrival);
		Optional<Ticked<Integer>> item = takeFirst(received, candidate -> isLogEntryNamed(candidate.getValue(), name));
		if (item.isPresent())
		{
			postReceived(line, item.get());
		}
		else
		{
			waiting.add(new Ticked<>(line, tick));
		}
	}

	public void onTick(int tick)
	{
		received.removeIf(item -> windowClosed(item, tick));
		taken.removeIf(item -> windowClosed(item, tick));
		takeAll(waiting, line -> windowClosed(line, tick)).forEach(line -> postGuessed(line.getValue()));
	}

	/** Posts every line still waiting with its guessed id, as once the session ends nothing received belongs to it. */
	public void flush()
	{
		flush(post);
	}

	/** Like {@link #flush()}, but hands the lines to {@code postNow}, for a plugin that stops and posts with what it had. */
	public void flush(BiConsumer<ClogUnlock, A> postNow)
	{
		received.clear();
		taken.clear();
		takeAll(waiting, line -> true).forEach(line -> postNow.accept(guessed(line.getValue()), line.getValue().getArrival()));
	}

	private boolean alreadyReported(int itemId)
	{
		return Stream.concat(received.stream(), taken.stream()).anyMatch(item -> item.getValue() == itemId);
	}

	// The name is checked first, as the log lookup reads the game cache
	private boolean isLogEntryNamed(int itemId, String name)
	{
		return Names.same(nameOf.apply(itemId), name) && logIdOf.apply(itemId).isPresent();
	}

	private static boolean windowClosed(Ticked<?> entry, int tick)
	{
		return tick - entry.getTick() > WINDOW_TICKS;
	}

	private void postReceived(Line<A> line, Ticked<Integer> item)
	{
		taken.add(item);
		int itemId = item.getValue();
		post.accept(new ClogUnlock(line.getName(), logIdOf.apply(itemId).orElse(itemId), ClogUnlock.IdSource.RECEIVED), line.getArrival());
	}

	private void postGuessed(Line<A> line)
	{
		post.accept(guessed(line), line.getArrival());
	}

	private ClogUnlock guessed(Line<A> line)
	{
		return new ClogUnlock(line.getName(), idByName.applyAsInt(line.getName()), ClogUnlock.IdSource.NAME);
	}

	private static <T> Optional<T> takeFirst(List<T> list, Predicate<T> wanted)
	{
		Iterator<T> entries = list.iterator();
		while (entries.hasNext())
		{
			T entry = entries.next();
			if (wanted.test(entry))
			{
				entries.remove();
				return Optional.of(entry);
			}
		}
		return Optional.empty();
	}

	private static <T> List<T> takeAll(List<T> list, Predicate<T> wanted)
	{
		List<T> taken = list.stream().filter(wanted).collect(Collectors.toList());
		list.removeAll(taken);
		return taken;
	}

	@Value
	private static class Line<A>
	{
		String name;
		A arrival;
	}

	@Value
	private static class Ticked<T>
	{
		T value;
		int tick;
	}
}
