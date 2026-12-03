package com.slayclan.notsent;

import com.slayclan.config.TaskDefinition;
import com.slayclan.trigger.PersonalBest;
import com.slayclan.trigger.TimeFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import javax.inject.Inject;
import javax.inject.Singleton;

/** Decides which skipped drops and posts become Not sent rows, and tells the side panel whenever the rows change. */
@Singleton
public class NotSentRecorder
{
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
		if (block != PostingBlock.SETUP)
		{
			skipped.forEach(post -> add(post.getWhat(), post.getReason()));
		}
	}

	/** An item that is both a valuable drop and a LOOT task match gets one row, the drop's. */
	public void wrongWorldLoot(PostingBlock block, List<String> dropItems, List<LootTaskMatch> lootTasks)
	{
		if (block != PostingBlock.WORLD_TYPE_ONLY)
		{
			return;
		}
		Set<String> items = new LinkedHashSet<>(dropItems);
		items.forEach(item -> add(item, NotSentReason.WRONG_WORLD));
		lootTasks.stream()
			.filter(match -> !items.contains(match.getItem()))
			.forEach(match -> add(match.getTask(), NotSentReason.WRONG_WORLD));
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
		posts.add(what, reason);
		changed.run();
	}
}
