package com.slayclan.clan;

import java.util.OptionalInt;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import org.junit.Before;
import org.junit.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ClanTitleIconsTest
{
	private static final int SERENIST = 64;
	private static final int PALADIN = 201;
	private static final int TITLE_WITHOUT_ICON = 300;

	private final Client client = mock(Client.class);
	private final ClanTitleIcons icons = new ClanTitleIcons(client);

	@Before
	public void gameKnowsThreeClanTitles()
	{
		EnumComposition names = mock(EnumComposition.class);
		when(names.getKeys()).thenReturn(new int[]{SERENIST, PALADIN, TITLE_WITHOUT_ICON});
		when(names.getStringValue(SERENIST)).thenReturn("Serenist");
		when(names.getStringValue(PALADIN)).thenReturn("Paladin");
		when(names.getStringValue(TITLE_WITHOUT_ICON)).thenReturn("Ghost");
		EnumComposition graphics = mock(EnumComposition.class);
		when(graphics.getIntValue(SERENIST)).thenReturn(3164);
		when(graphics.getIntValue(PALADIN)).thenReturn(3301);
		when(graphics.getIntValue(TITLE_WITHOUT_ICON)).thenReturn(-1);
		when(client.getEnum(EnumID.CLAN_RANK_NAME)).thenReturn(names);
		when(client.getEnum(EnumID.CLAN_RANK_GRAPHIC)).thenReturn(graphics);
	}

	@Test
	public void findsTheGameSpriteOfAClanTitleByItsName()
	{
		assertEquals(OptionalInt.of(3164), icons.spriteId("Serenist"));
		assertEquals(OptionalInt.of(3301), icons.spriteId("Paladin"));
	}

	@Test
	public void findsTheTitleHoweverTheClanWroteItsCase()
	{
		assertEquals(OptionalInt.of(3164), icons.spriteId(" serenist "));
	}

	@Test
	public void aTitleTheGameDoesNotHaveGivesNoIcon()
	{
		assertFalse(icons.spriteId("Retired").isPresent());
		assertFalse(icons.spriteId(null).isPresent());
	}

	@Test
	public void aTitleTheGameHasNoPictureForGivesNoIcon()
	{
		assertFalse(icons.spriteId("Ghost").isPresent());
	}

	@Test
	public void givesNoIconWhileTheGameHasNotLoadedItsClanTitles()
	{
		when(client.getEnum(EnumID.CLAN_RANK_NAME)).thenReturn(null);

		assertFalse(icons.spriteId("Serenist").isPresent());
	}

	@Test
	public void givesNoIconWhileTheGameHasNotLoadedItsClanTitlePictures()
	{
		when(client.getEnum(EnumID.CLAN_RANK_GRAPHIC)).thenReturn(null);

		assertFalse(icons.spriteId("Serenist").isPresent());
	}

	@Test
	public void whenTwoTitlesShareANameTheFirstOneWithAPictureIsUsed()
	{
		EnumComposition names = mock(EnumComposition.class);
		when(names.getKeys()).thenReturn(new int[]{TITLE_WITHOUT_ICON, PALADIN, SERENIST});
		when(names.getStringValue(TITLE_WITHOUT_ICON)).thenReturn("Guardian");
		when(names.getStringValue(PALADIN)).thenReturn("Guardian");
		when(names.getStringValue(SERENIST)).thenReturn("Guardian");
		when(client.getEnum(EnumID.CLAN_RANK_NAME)).thenReturn(names);

		assertEquals(OptionalInt.of(3301), icons.spriteId("Guardian"));
	}
}
