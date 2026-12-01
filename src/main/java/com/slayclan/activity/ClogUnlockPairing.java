package com.slayclan.activity;

import com.slayclan.task.Names;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import lombok.Value;

/**
 * Pairs the game's "New item added to your collection log" line with the item received around the same tick, so
 * the post carries that item's own id. A lookup by name cannot tell apart log entries that share a name, such as
 * the Graceful hood from Rooftop Agility and from Brimhaven. A line that finds no item of its name within the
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

	private final IntUnaryOperator canonical;
	private final IntFunction<String> nameOf;
	private final IntPredicate isLogItem;
	private final ToIntFunction<String> idByName;
	private final BiConsumer<ClogUnlock, A> post;
	private final List<Ticked<Integer>> received = new ArrayList<>();
	private final List<Ticked<Line<A>>> waiting = new ArrayList<>();

	/**
	 * @param canonical turns a noted or placeholder id into the item's own id, which the log uses
	 * @param isLogItem whether an item id, as turned by canonical, is an entry in the collection log
	 * @param idByName the fallback lookup, -1 when the name is unknown
	 */
	public ClogUnlockPairing(IntUnaryOperator canonical, IntFunction<String> nameOf, IntPredicate isLogItem,
		ToIntFunction<String> idByName, BiConsumer<ClogUnlock, A> post)
	{
		this.canonical = canonical;
		this.nameOf = nameOf;
		this.isLogItem = isLogItem;
		this.idByName = idByName;
		this.post = post;
	}

	public void onReceived(int itemId, int tick)
	{
		if (waiting.isEmpty())
		{
			received.add(new Ticked<>(itemId, tick));
			return;
		}
		Optional<Ticked<Line<A>>> unlock = takeFirst(waiting, line -> isLogEntryNamed(itemId, line.getValue().getName()));
		if (unlock.isPresent())
		{
			postReceived(unlock.get().getValue(), itemId);
		}
		else
		{
			received.add(new Ticked<>(itemId, tick));
		}
	}

	public void onUnlock(String name, int tick, A arrival)
	{
		Line<A> line = new Line<>(name, arrival);
		Optional<Ticked<Integer>> item = takeFirst(received, candidate -> isLogEntryNamed(candidate.getValue(), name));
		if (item.isPresent())
		{
			postReceived(line, item.get().getValue());
		}
		else
		{
			waiting.add(new Ticked<>(line, tick));
		}
	}

	public void onTick(int tick)
	{
		received.removeIf(item -> windowClosed(item, tick));
		takeAll(waiting, line -> windowClosed(line, tick)).forEach(line -> postGuessed(line.getValue()));
	}

	/** Posts every line still waiting with its guessed id, as once the session ends nothing received belongs to it. */
	public void flush()
	{
		received.clear();
		takeAll(waiting, line -> true).forEach(line -> postGuessed(line.getValue()));
	}

	// The name is checked first, as the log lookup reads the game cache
	private boolean isLogEntryNamed(int itemId, String name)
	{
		return Names.same(nameOf.apply(itemId), name) && isLogItem.test(canonical.applyAsInt(itemId));
	}

	private static boolean windowClosed(Ticked<?> entry, int tick)
	{
		return tick - entry.getTick() > WINDOW_TICKS;
	}

	private void postReceived(Line<A> line, int itemId)
	{
		post.accept(new ClogUnlock(line.getName(), canonical.applyAsInt(itemId), ClogUnlock.IdSource.RECEIVED), line.getArrival());
	}

	private void postGuessed(Line<A> line)
	{
		post.accept(new ClogUnlock(line.getName(), idByName.applyAsInt(line.getName()), ClogUnlock.IdSource.NAME), line.getArrival());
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
