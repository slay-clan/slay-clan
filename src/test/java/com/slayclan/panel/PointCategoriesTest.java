package com.slayclan.panel;

import java.util.List;
import java.util.stream.Collectors;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class PointCategoriesTest
{
	private final PointCategories categories = PointCategories.of(PanelJson.member().getPoints().getCategories(), "Manual");

	@Test
	public void categoriesThatGavePointsAreListedLargestFirstWithManualAwardsLast()
	{
		assertEquals(List.of("Clan Tasks 2,180", "Drop Submissions 127", "Manual awards 7,500"), lines(categories.getEarning()));
		assertTrue(categories.getEarning().get(2).isManual());
		assertFalse(categories.getEarning().get(0).isManual());
	}

	@Test
	public void categoriesWithoutPointsAreKeptForTheShowAllList()
	{
		assertEquals(List.of("Event Attendance 0"), lines(categories.getEmpty()));
	}

	@Test
	public void theShowAllLinkCountsEveryCategoryTheBotSent()
	{
		assertEquals("Show all 4 categories", categories.showAllText());
	}

	@Test
	public void thereIsNothingToUnfoldWhenEveryCategoryGavePoints()
	{
		PointCategories all = PointCategories.of(PanelJson.panel(
			PanelJson.MEMBER.replace("{\"name\":\"Event Attendance\",\"points\":0},", "")).getPoints().getCategories(), "Manual");

		assertTrue(all.getEmpty().isEmpty());
	}

	@Test
	public void theCategoryTheClanConfigNamesAsHandGivenIsTheOneShownLast()
	{
		PointCategories renamed = PointCategories.of(PanelJson.member().getPoints().getCategories(), "drop submissions");

		assertEquals(List.of("Manual 7,500", "Clan Tasks 2,180", "Manual awards 127"), lines(renamed.getEarning()));
	}

	private static List<String> lines(List<PointCategories.Line> lines)
	{
		return lines.stream().map(line -> line.getName() + " " + line.getPoints()).collect(Collectors.toList());
	}
}
