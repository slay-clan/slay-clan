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
		NO_GOALS,
		NO_STORED_TIME,
		NO_PROGRESS_KNOWN,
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
		return Optional.ofNullable(row.getBest()).filter(best -> best.getFraction() > 0)
			.map(best -> new Line(row.getName(), best.getFraction(), best.getText(), best.getLimitText()));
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
		return toDo.stream().allMatch(ClosestToDone::isATimedTaskWithoutAStoredTime) ? Empty.NO_STORED_TIME : Empty.NO_PROGRESS_KNOWN;
	}

	private static boolean isATimedTaskWithoutAStoredTime(TaskList.Row row)
	{
		return row.getBar() == null && row.getBest() != null;
	}
}
