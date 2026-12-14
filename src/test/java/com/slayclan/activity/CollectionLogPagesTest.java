package com.slayclan.activity;

import java.util.Set;
import net.runelite.api.Client;
import net.runelite.client.game.ItemManager;
import static org.junit.Assert.assertEquals;
import org.junit.Before;
import org.junit.Test;
import static org.mockito.Mockito.mock;

public class CollectionLogPagesTest
{
	private static final int MASTER_WAND = 6914;
	private static final int DRAGON_PICKAXE = 11920;

	private Client client;
	private CollectionLogCacheMock cache;

	@Before
	public void setUp()
	{
		client = mock(Client.class);
		cache = new CollectionLogCacheMock(client, mock(ItemManager.class));
	}

	@Test
	public void anItemIsFoundOnTheLogPageThatListsIt()
	{
		cache.logPages(new int[]{MASTER_WAND}, new int[]{DRAGON_PICKAXE});
		cache.pageNames("Magic Training Arena", "Callisto and Artio");

		assertEquals(Set.of("Magic Training Arena"), CollectionLogPages.read(client).namesFor(MASTER_WAND));
	}

	@Test
	public void anItemListedOnTwoLogPagesIsFoundOnBoth()
	{
		cache.logPages(new int[]{DRAGON_PICKAXE}, new int[]{DRAGON_PICKAXE});
		cache.pageNames("Callisto and Artio", "Venenatis and Spindel");

		assertEquals(Set.of("Callisto and Artio", "Venenatis and Spindel"), CollectionLogPages.read(client).namesFor(DRAGON_PICKAXE));
	}

	@Test
	public void anItemTheLogShowsUnderAnotherIdIsFoundOnThatPageUnderBothIds()
	{
		cache.logPages(new int[]{25});
		cache.pageNames("Last Man Standing");
		cache.replacement(25, 24219);

		CollectionLogPages pages = CollectionLogPages.read(client);

		assertEquals(Set.of("Last Man Standing"), pages.namesFor(24219));
		assertEquals(Set.of("Last Man Standing"), pages.namesFor(25));
	}

	@Test
	public void anItemOnNoLogPageHasNoPage()
	{
		cache.logPages(new int[]{MASTER_WAND});
		cache.pageNames("Magic Training Arena");

		assertEquals(Set.of(), CollectionLogPages.read(client).namesFor(DRAGON_PICKAXE));
	}

	@Test
	public void withoutTheLogInTheCacheNoItemHasAPage()
	{
		assertEquals(Set.of(), CollectionLogPages.read(client).namesFor(MASTER_WAND));
	}
}
