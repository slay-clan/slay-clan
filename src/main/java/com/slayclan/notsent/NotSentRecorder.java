package com.slayclan.notsent;

import com.slayclan.config.TaskDefinition;
import com.slayclan.trigger.PersonalBest;
import com.slayclan.trigger.TimeFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import javax.inject.Inject;
import javax.inject.Singleton;

/** Decides which skipped drops and posts become Not sent rows, and tells the side panel whenever the rows change. */
@Singleton
public class NotSentRecorder
{
	private static final int NAMED_IN_ONE_ROW = 2;

	private final NotSentPosts posts;
	private volatile Runnable changed = () -> { };

	@Inject
	public NotSentRecorder(NotSentPosts posts)
	{
		this.posts = posts;
	}

	public void whenChanged(Runnable listener)
	{
		changed = listener;
	}

	public List<NotSentPost> newestFirst()
	{
		return posts.newestFirst();
	}

	public void forget()
	{
		posts.clear();
		changed.run();
	}

	public void skippedDrops(PostingBlock block, List<NotSentPost> skipped)
	{
		if (block == PostingBlock.SETUP)
		{
			return;
		}
		Map<NotSentReason, List<String>> itemsByReason = new LinkedHashMap<>();
		skipped.forEach(post -> itemsByReason.computeIfAbsent(post.getReason(), reason -> new ArrayList<>()).add(post.getWhat()));
		itemsByReason.forEach((reason, items) -> add(inOneRow(items), reason));
	}

	// One loot can leave out many items at once, and a row each would push every older row out
	private static String inOneRow(Collection<String> names)
	{
		List<String> distinct = new ArrayList<>(new LinkedHashSet<>(names));
		String named = String.join(", ", distinct.subList(0, Math.min(NAMED_IN_ONE_ROW, distinct.size())));
		int more = distinct.size() - NAMED_IN_ONE_ROW;
		return more > 0 ? named + " +" + more + " more" : named;
	}

	/** An item that is both a valuable drop and a LOOT task match is named once, as the drop. */
	public void wrongWorldLoot(PostingBlock block, List<String> dropItems, List<LootTaskMatch> lootTasks)
	{
		if (block != PostingBlock.WORLD_TYPE_ONLY)
		{
			return;
		}
		Set<String> items = new LinkedHashSet<>(dropItems);
		List<String> names = new ArrayList<>(items);
		lootTasks.stream()
			.filter(match -> !items.contains(match.getItem()))
			.forEach(match -> names.add(match.getTask()));
		if (!names.isEmpty())
		{
			add(inOneRow(names), NotSentReason.WRONG_WORLD);
		}
	}

	/** @param tasksMet read only on a wrong world, since it reads the team from the game */
	public void wrongWorldTasks(PostingBlock block, Supplier<List<TaskDefinition>> tasksMet)
	{
		if (block == PostingBlock.WORLD_TYPE_ONLY)
		{
			tasks(tasksMet.get(), NotSentReason.WRONG_WORLD);
		}
	}

	public void wrongWorldNewRecord(PostingBlock block, String boss, List<PersonalBest> bests)
	{
		if (block == PostingBlock.WORLD_TYPE_ONLY)
		{
			newRecord(boss, bests, NotSentReason.WRONG_WORLD);
		}
	}

	// Only the game's own "new personal best" is one the member expects to see posted; every other kill time stays quiet
	public void newRecord(String boss, List<PersonalBest> bests, NotSentReason reason)
	{
		bests.stream()
			.filter(PersonalBest::isNewRecord)
			.findFirst()
			.ifPresent(best -> add(boss + " " + TimeFormat.of(best.getBestSeconds()), reason));
	}

	public void tasks(List<TaskDefinition> tasks, NotSentReason reason)
	{
		tasks.forEach(task -> add(task.getName(), reason));
	}

	public void lootTaskWithoutClanTeam(String task, boolean teamRead)
	{
		add(task, teamRead ? NotSentReason.NOT_ALL_CLAN : NotSentReason.TEAM_UNKNOWN);
	}

	private void add(String what, NotSentReason reason)
	{
		if (posts.add(what, reason))
		{
			changed.run();
		}
	}
}
