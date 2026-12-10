package com.slayclan.panel;

import com.slayclan.task.Names;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.Value;

/**
 * Where the member's points come from. The categories that gave points are shown, largest first, with the
 * points staff awarded by hand last since few members have them; the rest wait behind "Show all".
 */
@Value
public class PointCategories
{
	private static final String MANUAL_LABEL = "Manual awards";

	List<Line> earning;
	List<Line> empty;

	@Value
	public static class Line
	{
		String name;
		String points;
		boolean manual;
	}

	/** @param manualCategory the bot's name for the points staff award by hand, from the clan config */
	public static PointCategories of(List<MemberPanel.Category> categories, String manualCategory)
	{
		List<Line> earning = categories.stream()
			.filter(category -> category.getPoints() > 0)
			.sorted(Comparator.comparing((MemberPanel.Category category) -> Names.same(category.getName(), manualCategory))
				.thenComparing(Comparator.comparingDouble(MemberPanel.Category::getPoints).reversed()))
			.map(category -> line(category, manualCategory))
			.collect(Collectors.toList());
		List<Line> empty = categories.stream()
			.filter(category -> category.getPoints() <= 0)
			.map(category -> line(category, manualCategory))
			.collect(Collectors.toList());
		return new PointCategories(earning, empty);
	}

	public String showAllText()
	{
		return "Show all " + (earning.size() + empty.size()) + " categories";
	}

	private static Line line(MemberPanel.Category category, String manualCategory)
	{
		boolean manual = Names.same(category.getName(), manualCategory);
		return new Line(manual ? MANUAL_LABEL : PanelText.trimmed(category.getName()), Numbers.whole(category.getPoints()), manual);
	}
}
