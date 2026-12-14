package com.slayclan.panel;

import com.slayclan.activity.StoredBestRun;
import com.slayclan.config.RemoteConfig;
import com.slayclan.config.TaskDefinition;
import com.slayclan.task.Names;
import com.slayclan.trigger.TimeFormat;
import com.slayclan.trigger.TimeParser;
import com.slayclan.trigger.TimedLine;
import com.slayclan.trigger.Triggers;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.DoubleFunction;
import java.util.stream.Collectors;
import lombok.Builder;
import lombok.Value;

/**
 * The clan's task list for the panel. Which tasks exist, their tier, order, points and text come from the clan
 * config, the ticks and counts from the bot's approved posts, and the progress from what the game has reported.
 * A task this plugin version cannot detect is listed all the same and only lacks the progress.
 */
public final class TaskList
{
	private static final String CHALLENGE_TIME_TYPE = "challenge";

	private TaskList()
	{
	}

	@Value
	public static class Tier
	{
		/** "Repeatable" for a tier of only repeatable tasks, empty otherwise. */
		String kind;
		String summary;
		List<Row> rows;
	}

	@Value
	@Builder
	public static class Row
	{
		String name;
		@Builder.Default
		String description = "";
		/** The points, or how many times a repeatable task was done. */
		String trailing;
		boolean done;
		boolean repeatable;
		/** Set for a one-time task whose goal is a number the plugin can measure, done or not. */
		GoalKind goal;
		/** Null when there is nothing to measure or the task is done. */
		Bar bar;
		/** Null for a task without a time limit, and for one without a trigger, which no stored time can belong to. */
		Best best;

		public boolean isMeasurable()
		{
			return goal != null;
		}
	}

	public enum GoalKind
	{
		EXPERIENCE,
		LOG_SLOTS,
		LOG_ITEMS,
		TIME
	}

	@Value
	public static class Bar
	{
		double fraction;
		String have;
		String need;
	}

	@Value
	public static class Best
	{
		String text;
		boolean withinLimit;
		/** The time limit over the best time, at most 1; 0 while there is no stored time. */
		double fraction;
		String limitText;
	}

	public static List<String> tiers(RemoteConfig config)
	{
		return config.getTiers().stream().filter(tier -> !listed(config, tier).isEmpty()).collect(Collectors.toList());
	}

	public static Tier tier(RemoteConfig config, String tier, List<MemberPanel.DoneTask> done, GameProgress game)
	{
		List<TaskDefinition> tasks = listed(config, tier);
		List<Counted> counted = tasks.stream()
			.map(task -> new Counted(task, repeats(task), timesDone(task, done)))
			.collect(Collectors.toList());
		return new Tier(counted.stream().allMatch(Counted::isRepeatable) ? "Repeatable" : "", summary(counted), counted.stream().map(task -> row(task, game)).collect(Collectors.toList()));
	}

	@Value
	private static class Counted
	{
		TaskDefinition task;
		boolean repeatable;
		int timesDone;

		boolean isDone()
		{
			return timesDone > 0;
		}

		long pointsGiven()
		{
			return (long) task.getPoints() * (repeatable ? timesDone : Math.min(1, timesDone));
		}
	}

	// A drop is paid by its value and shows under the member's point categories, not as a task to tick
	private static List<TaskDefinition> listed(RemoteConfig config, String tier)
	{
		return config.tasksInTier(tier).stream()
			.filter(task -> !Names.same(task.getTrigger(), Triggers.DROP))
			.collect(Collectors.toList());
	}

	private static int timesDone(TaskDefinition task, List<MemberPanel.DoneTask> done)
	{
		return done.stream().filter(approved -> isSameTask(approved, task)).mapToInt(MemberPanel.DoneTask::timesApproved).sum();
	}

	private static boolean isSameTask(MemberPanel.DoneTask approved, TaskDefinition task)
	{
		return Names.same(approved.getTier(), task.getTier()) && Names.same(approved.getTask(), task.getName());
	}

	/**
	 * A detected task repeats unless the clan wrote "once" or its trigger can only fire once. A task the plugin
	 * only lists has no trigger to go by, so it repeats only when the clan wrote "once": false, and one from a
	 * config that says nothing counts as one-time.
	 */
	private static boolean repeats(TaskDefinition task)
	{
		if (isDetected(task))
		{
			return !endsAfterOneCompletion(task);
		}
		return isWrittenAsRepeatable(task);
	}

	private static boolean isWrittenAsRepeatable(TaskDefinition task)
	{
		return task.isOnceWritten() && !task.isOnce();
	}

	private static boolean isDetected(TaskDefinition task)
	{
		return Triggers.isDetectable(task.getTrigger()) && !task.isHandledByBot();
	}

	private static boolean endsAfterOneCompletion(TaskDefinition task)
	{
		return task.isOnce() || isThreshold(task.getTrigger());
	}

	// The plugin posts these at most once, whatever the clan wrote
	private static boolean isThreshold(String trigger)
	{
		return Names.same(trigger, Triggers.EQUIP) || Names.same(trigger, Triggers.HOLD)
			|| Names.same(trigger, Triggers.CLOG_COUNT) || experienceSkill(trigger).isPresent();
	}

	private static String summary(List<Counted> tasks)
	{
		String points = Numbers.whole(tasks.stream().mapToLong(Counted::pointsGiven).sum()) + " points";
		List<Counted> oneTime = tasks.stream().filter(task -> !task.isRepeatable()).collect(Collectors.toList());
		if (oneTime.isEmpty())
		{
			return "Done " + Numbers.whole(tasks.stream().mapToInt(Counted::getTimesDone).sum()) + " times" + PanelText.SEPARATOR + points;
		}
		return oneTime.stream().filter(Counted::isDone).count() + " of " + oneTime.size() + " done" + PanelText.SEPARATOR + points;
	}

	private static Row row(Counted counted, GameProgress game)
	{
		TaskDefinition task = counted.getTask();
		String points = Numbers.whole(task.getPoints());
		String description = PanelText.trimmed(task.getDescription());
		Row.RowBuilder row = Row.builder().name(PanelText.trimmed(task.getName())).done(counted.isDone()).best(best(task, game).orElse(null));
		if (counted.isRepeatable())
		{
			return row.description(joined(description, points + " each"))
				.trailing(counted.isDone() ? "×" + counted.getTimesDone() : points).repeatable(true).build();
		}
		return row.description(description).trailing(points).goal(goalKindOf(task).orElse(null))
			.bar(counted.isDone() ? null : bar(task, game).orElse(null)).build();
	}

	private static String joined(String description, String each)
	{
		return description.isEmpty() ? each : description + PanelText.SEPARATOR + each;
	}

	private static boolean hasTimeLimit(TaskDefinition task)
	{
		return TimeParser.parseSeconds(task.getMaxTime()).isPresent();
	}

	private static Optional<GoalKind> goalKindOf(TaskDefinition task)
	{
		return goalOf(task).map(Goal::getKind).or(() -> hasTimeLimit(task) ? Optional.of(GoalKind.TIME) : Optional.empty());
	}

	@Value
	private static class Goal
	{
		GoalKind kind;
		String skill;
		long need;
	}

	private static Optional<Goal> goalOf(TaskDefinition task)
	{
		Optional<String> skill = experienceSkill(task.getTrigger());
		if (skill.isPresent())
		{
			return task.getMinXp() > 0 ? Optional.of(new Goal(GoalKind.EXPERIENCE, skill.get(), task.getMinXp())) : Optional.empty();
		}
		if (Names.same(task.getTrigger(), Triggers.CLOG_COUNT))
		{
			return task.getMinCount() > 0 ? Optional.of(new Goal(GoalKind.LOG_SLOTS, null, task.getMinCount())) : Optional.empty();
		}
		return needsSeveralLogItems(task) ? Optional.of(new Goal(GoalKind.LOG_ITEMS, null, task.getRequired())) : Optional.empty();
	}

	private static Optional<Bar> bar(TaskDefinition task, GameProgress game)
	{
		return goalOf(task).flatMap(goal -> bar(goal, task, game));
	}

	private static Optional<Bar> bar(Goal goal, TaskDefinition task, GameProgress game)
	{
		switch (goal.getKind())
		{
			case EXPERIENCE:
				return progress(game.experienceIn(goal.getSkill()), goal.getNeed(), Numbers::compact, Numbers.compact(goal.getNeed()) + " " + goal.getSkill() + " xp");
			case LOG_SLOTS:
				return progress(game.getCollectionLogSlots(), goal.getNeed(), Numbers::whole, Numbers.whole(goal.getNeed()) + " slots");
			default:
				return loggedItemsBar(goal.getNeed(), game.loggedItems(task.getId()));
		}
	}

	private static Optional<Bar> loggedItemsBar(long need, OptionalInt logged)
	{
		if (logged.isEmpty())
		{
			return Optional.empty();
		}
		long have = Math.min(need, logged.getAsInt());
		return Optional.of(new Bar(Numbers.fraction(have, need), Numbers.whole(have), Numbers.whole(need) + " items"));
	}

	private static Optional<Bar> progress(long have, long need, DoubleFunction<String> format, String needText)
	{
		return measured(have, need) ? Optional.of(new Bar(Numbers.fraction(have, need), format.apply(have), needText)) : Optional.empty();
	}

	// The game reports 0 for a number it has not sent yet, which is not a member at 0
	private static boolean measured(long have, long need)
	{
		return have > 0 && need > 0;
	}

	private static boolean needsSeveralLogItems(TaskDefinition task)
	{
		return Names.same(task.getTrigger(), Triggers.CLOG) && task.getRequired() > 1;
	}

	private static Optional<String> experienceSkill(String trigger)
	{
		if (trigger == null)
		{
			return Optional.empty();
		}
		return Triggers.alternatives(trigger).stream()
			.filter(alternative -> alternative.toUpperCase(Locale.ROOT).startsWith(Triggers.XP_PREFIX))
			.map(alternative -> alternative.substring(Triggers.XP_PREFIX.length()).trim())
			.findFirst();
	}

	private static Optional<Best> best(TaskDefinition task, GameProgress game)
	{
		if (task.getTrigger() == null)
		{
			return Optional.empty();
		}
		OptionalDouble limit = TimeParser.parseSeconds(task.getMaxTime());
		if (limit.isEmpty())
		{
			return Optional.empty();
		}
		OptionalDouble fastest = game.getBests().stream()
			.map(StoredBestRun::of)
			.filter(run -> isARunOfTheTask(run, task))
			.mapToDouble(run -> run.getTime().getSeconds())
			.min();
		if (fastest.isEmpty())
		{
			return Optional.of(new Best("no time yet", false, 0, "limit " + TimeFormat.of(limit.getAsDouble())));
		}
		return Optional.of(new Best("best " + TimeFormat.of(fastest.getAsDouble()), fastest.getAsDouble() <= limit.getAsDouble(),
			Numbers.fraction(limit.getAsDouble(), fastest.getAsDouble()), "limit " + TimeFormat.of(limit.getAsDouble())));
	}

	private static boolean isARunOfTheTask(StoredBestRun run, TaskDefinition task)
	{
		return isForTheTasksContent(run, task) && hasTheTeamSize(run, task) && isTheTimeTheTaskAsksFor(run.getTime().getKind(), task);
	}

	private static boolean isForTheTasksContent(StoredBestRun run, TaskDefinition task)
	{
		return Triggers.alternatives(task.getTrigger()).stream().anyMatch(alternative -> Names.matches(alternative, run.getTrigger()));
	}

	private static boolean hasTheTeamSize(StoredBestRun run, TaskDefinition task)
	{
		return task.getTeamSize() <= 0 || task.getTeamSize() == run.getTeamSize();
	}

	// The same choice the live judgement makes: the asked-for raid time, or the only time the content prints
	private static boolean isTheTimeTheTaskAsksFor(TimedLine.Kind kind, TaskDefinition task)
	{
		TimedLine.Kind asked = CHALLENGE_TIME_TYPE.equalsIgnoreCase(task.getTimeType()) ? TimedLine.Kind.CHALLENGE : TimedLine.Kind.TOTAL;
		return kind == asked || kind == TimedLine.Kind.SINGLE;
	}
}
