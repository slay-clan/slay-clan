package com.slayclan.discord;

import com.slayclan.clan.ClanTeam;
import com.slayclan.config.TaskDefinition;
import com.slayclan.drop.ValuableDrop;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MessageFormatterTest
{
	private static final Instant COMPLETED_AT = Instant.parse("2026-10-10T18:00:00Z");

	private final MessageFormatter formatter = new MessageFormatter();

	@Test
	public void taskPostCarriesTheTaskFieldsTheAccountAndTheTime()
	{
		PostPayload post = formatter.build("Clanmate", clanRaid(), COMPLETED_AT);

		assertEquals("task", post.getKind());
		assertEquals("Clanmate", post.getAccount());
		assertEquals("2026-10-10T18:00:00Z", post.getAt());
		assertEquals(List.of("Task", "Tier", "Points"), List.copyOf(post.getFields().keySet()));
		assertEquals(Map.of("Task", "Clan Raid", "Tier", "Repeatable", "Points", "10"), post.getFields());
		assertNull(post.getEntries());
	}

	@Test
	public void teamTaskNamesTheClanMembersInTheParty()
	{
		PostPayload post = formatter.build("Clanmate", clanRaid(), List.of("Clanmate", "Raidbuddy", "Third"), COMPLETED_AT);

		assertEquals("Clanmate, Raidbuddy, Third", post.getFields().get("Party"));
	}

	@Test
	public void soloTaskHasNoPartyField()
	{
		PostPayload post = formatter.build("Clanmate", clanRaid(), List.of("Clanmate"), COMPLETED_AT);

		assertFalse(post.getFields().containsKey("Party"));
	}

	@Test
	public void dropPostCarriesItemValueInMillionsPointsAndSource()
	{
		ValuableDrop drop = new ValuableDrop("Arcane prayer scroll", 1, 4_000_000, 4);

		PostPayload post = formatter.buildDrop("Clanmate", drop, unknownTeamAt("Great Olm"), COMPLETED_AT);

		assertEquals("drop", post.getKind());
		assertEquals(Map.of("Item", "Arcane prayer scroll", "Value in M", "4", "Points", "4", "Source", "Great Olm"), post.getFields());
	}

	@Test
	public void roundsValueToWholeMillions()
	{
		assertEquals("4", valueInMillions(4_400_000));
		assertEquals("5", valueInMillions(4_500_000));
		assertEquals("5", valueInMillions(4_800_000));
	}

	private String valueInMillions(long value)
	{
		ValuableDrop drop = new ValuableDrop("Dragon warhammer", 1, value, 0);
		return formatter.buildDrop("Clanmate", drop, unknownTeamAt("Lizardman shaman"), COMPLETED_AT).getFields().get("Value in M");
	}

	@Test
	public void showsQuantityForStackDrop()
	{
		ValuableDrop drop = new ValuableDrop("Zulrah's scales", 500, 75_000, 7);

		PostPayload post = formatter.buildDrop("Clanmate", drop, unknownTeamAt("Zulrah"), COMPLETED_AT);

		assertEquals("Zulrah's scales x500", post.getFields().get("Item"));
	}

	@Test
	public void addsItemAndSourceToItemTask()
	{
		TaskDefinition task = task("Jar Collector", "Repeatable", 30);

		PostPayload post = formatter.buildItemTask("Clanmate", task, "Jar of sand", "Kalphite Queen", COMPLETED_AT);

		assertEquals("Jar of sand", post.getFields().get("Item"));
		assertEquals("Kalphite Queen", post.getFields().get("Source"));
	}

	@Test
	public void omitsSourceWhenUnknown()
	{
		TaskDefinition task = task("New Pet, New Boss", "Repeatable", 200);

		PostPayload post = formatter.buildItemTask("Clanmate", task, "Vorki", null, COMPLETED_AT);

		assertEquals("Vorki", post.getFields().get("Item"));
		assertFalse(post.getFields().containsKey("Source"));
	}

	@Test
	public void lootTaskDoneWithClanMatesNamesThemInTheParty()
	{
		TaskDefinition task = task("Clan Purple", "Repeatable", 20);

		PostPayload post = formatter.buildItemTask("Clanmate", task, "Twisted bow", "Chambers of Xeric", List.of("Clanmate", "Raidbuddy"), COMPLETED_AT);

		assertEquals("Twisted bow", post.getFields().get("Item"));
		assertEquals("Chambers of Xeric", post.getFields().get("Source"));
		assertEquals("Clanmate, Raidbuddy", post.getFields().get("Party"));
	}

	@Test
	public void lootTaskDoneAloneHasNoPartyField()
	{
		TaskDefinition task = task("Clan Purple", "Repeatable", 20);

		PostPayload post = formatter.buildItemTask("Clanmate", task, "Tanzanite fang", "Zulrah", List.of("Clanmate"), COMPLETED_AT);

		assertFalse(post.getFields().containsKey("Party"));
	}

	@Test
	public void dropFromAWholeClanTeamNamesTheTeamAndSaysItWasAClanTeam()
	{
		PostPayload post = teamDrop("Chambers of Xeric", new ClanTeam(List.of("Clanmate", "Raidbuddy"), true), Optional.empty());

		assertEquals("Clanmate, Raidbuddy", post.getFields().get("Party"));
		assertEquals("yes", post.getFields().get("Clan team"));
		assertEquals("Twisted bow", post.getFields().get("Item"));
	}

	@Test
	public void dropFromAMemberAloneStillNamesTheMember()
	{
		PostPayload post = teamDrop("Zulrah", new ClanTeam(List.of("Clanmate"), true), Optional.empty());

		assertEquals("Clanmate", post.getFields().get("Party"));
		assertEquals("yes", post.getFields().get("Clan team"));
	}

	@Test
	public void dropFromATeamWithoutKnownClanMembersSaysItWasNoClanTeamAndNamesNobody()
	{
		PostPayload post = teamDrop("Theatre of Blood", new ClanTeam(List.of(), false), Optional.empty());

		assertFalse(post.getFields().containsKey("Party"));
		assertEquals("no", post.getFields().get("Clan team"));
	}

	@Test
	public void dropFromAnInstanceWithoutClanMembersSaysSo()
	{
		assertEquals("yes", dropWithoutClanMembers(Optional.of(true)).get("Without clan members"));
	}

	@Test
	public void dropFromAnInstanceWithAClanMemberSaysOneWasThere()
	{
		assertEquals("no", dropWithoutClanMembers(Optional.of(false)).get("Without clan members"));
	}

	@Test
	public void dropWhereTheClanMembersAroundCannotBeToldLeavesItOut()
	{
		assertFalse(dropWithoutClanMembers(Optional.empty()).containsKey("Without clan members"));
	}

	private Map<String, String> dropWithoutClanMembers(Optional<Boolean> withoutClanMembers)
	{
		return teamDrop("Artio", new ClanTeam(List.of("Clanmate"), true), withoutClanMembers).getFields();
	}

	private PostPayload teamDrop(String source, ClanTeam team, Optional<Boolean> withoutClanMembers)
	{
		return formatter.buildDrop("Clanmate", twistedBow(), new DropOrigin(source, Optional.of(team), withoutClanMembers), COMPLETED_AT);
	}

	private static DropOrigin unknownTeamAt(String source)
	{
		return new DropOrigin(source, Optional.empty(), Optional.empty());
	}

	private static ValuableDrop twistedBow()
	{
		return new ValuableDrop("Twisted bow", 1, 1_000_000_000L, 1000);
	}

	@Test
	public void twoPostsGetDifferentNonces()
	{
		String first = formatter.build("Clanmate", clanRaid(), COMPLETED_AT).getNonce();
		String second = formatter.build("Clanmate", clanRaid(), COMPLETED_AT).getNonce();

		assertTrue(first.matches("[0-9a-f]{16}"));
		assertFalse(first.equals(second));
	}

	private static TaskDefinition clanRaid()
	{
		return task("Clan Raid", "Repeatable", 10);
	}

	private static TaskDefinition task(String name, String tier, int points)
	{
		TaskDefinition task = new TaskDefinition();
		task.setName(name);
		task.setTier(tier);
		task.setPoints(points);
		return task;
	}
}
