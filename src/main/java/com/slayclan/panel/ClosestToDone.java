package com.slayclan.panel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.Value;

@Value
class ClosestToDone
{
	private static final int SHOWN = 3;

	List<Line> lines;
	/** Why the box has no line to show. NONE while it has lines. */
	Empty empty;

	enum Empty
	{
		NONE,
		TASKS_NOT_LOADED,
		NO_GOALS,
		NO_STORED_TIME,
		NO_PROGRESS_KNOWN,
		NO_LOG_PROGRESS_KNOWN,
		ONLY_TIMES_WITHIN_LIMIT,
		ALL_DONE
	}

	@Value
	static class Line
	{
		String name;
		double fraction;
		String have;
		String need;
	}

	static ClosestToDone of(Map<String, TaskList.Tier> tiers)
	{
		if (tiers.isEmpty())
		{
			return new ClosestToDone(List.of(), Empty.TASKS_NOT_LOADED);
		}
		List<TaskList.Row> rows = tiers.values().stream().flatMap(tier -> tier.getRows().stream()).collect(Collectors.toList());
		List<Line> lines = rows.stream()
			.map(ClosestToDone::lineOf)
			.filter(Optional::isPresent).map(Optional::get)
			.sorted(Comparator.comparingDouble(Line::getFraction).reversed())
			.limit(SHOWN)
			.collect(Collectors.toCollection(ArrayList::new));
		return new ClosestToDone(lines, lines.isEmpty() ? whyEmpty(rows) : Empty.NONE);
	}

	private static Optional<Line> lineOf(TaskList.Row row)
	{
		if (!isAGoalStillToDo(row))
		{
			return Optional.empty();
		}
		if (row.getBar() != null)
		{
			return Optional.of(new Line(row.getName(), row.getBar().getFraction(), row.getBar().getHave(), row.getBar().getNeed()));
		}
		return Optional.ofNullable(row.getBest()).filter(ClosestToDone::isAStoredTimeStillToBeat)
			.map(best -> new Line(row.getName(), best.getFraction(), best.getText(), best.getLimitText()));
	}

	// A stored time within the limit is a run the plugin has posted already or one that can never count, such as
	// a time from before the season or with a team the task does not allow, so playing on does not move it
	private static boolean isAStoredTimeStillToBeat(TaskList.Best best)
	{
		return best.getFraction() > 0 && !best.isWithinLimit();
	}

	private static boolean hasAStoredTimeWithinTheLimit(TaskList.Row row)
	{
		return row.getBar() == null && row.getBest() != null && row.getBest().isWithinLimit();
	}

	private static boolean isAGoalStillToDo(TaskList.Row row)
	{
		return row.isMeasurable() && !row.isDone();
	}

	private static Empty whyEmpty(List<TaskList.Row> rows)
	{
		List<TaskList.Row> goals = rows.stream().filter(TaskList.Row::isMeasurable).collect(Collectors.toList());
		List<TaskList.Row> toDo = goals.stream().filter(row -> !row.isDone()).collect(Collectors.toList());
		if (goals.isEmpty())
		{
			return Empty.NO_GOALS;
		}
		if (toDo.isEmpty())
		{
			return Empty.ALL_DONE;
		}
		List<TaskList.Row> open = toDo.stream().filter(row -> !hasAStoredTimeWithinTheLimit(row)).collect(Collectors.toList());
		if (open.isEmpty())
		{
			return Empty.ONLY_TIMES_WITHIN_LIMIT;
		}
		return whyNoProgressShows(open);
	}

	private static Empty whyNoProgressShows(List<TaskList.Row> open)
	{
		if (open.stream().allMatch(ClosestToDone::isATimedTaskWithoutAStoredTime))
		{
			return Empty.NO_STORED_TIME;
		}
		return open.stream().anyMatch(ClosestToDone::isACollectionLogGoal) ? Empty.NO_LOG_PROGRESS_KNOWN : Empty.NO_PROGRESS_KNOWN;
	}

	private static boolean isACollectionLogGoal(TaskList.Row row)
	{
		return row.getGoal() == TaskList.GoalKind.LOG_SLOTS || row.getGoal() == TaskList.GoalKind.LOG_ITEMS;
	}

	private static boolean isATimedTaskWithoutAStoredTime(TaskList.Row row)
	{
		return row.getBar() == null && row.getBest() != null;
	}
}
