package com.slayclan.panel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class PanelColorsTest
{
	private static final Path PANEL_SOURCES = Path.of("src/main/java/com/slayclan/panel");
	private static final Pattern A_COLOUR_OF_ITS_OWN = Pattern.compile("new Color\\(|\\bColor\\.[A-Za-z]|ColorScheme\\.");

	@Test
	public void everyColourThePanelDrawsWithIsNamedInThePalette() throws IOException
	{
		List<String> offenders;
		try (Stream<Path> sources = Files.list(PANEL_SOURCES))
		{
			offenders = sources
				.filter(source -> !source.getFileName().toString().equals("PanelColors.java"))
				.filter(PanelColorsTest::namesAColourOfItsOwn)
				.map(source -> source.getFileName().toString())
				.sorted()
				.collect(Collectors.toList());
		}

		assertEquals(List.of(), offenders);
	}

	@Test
	public void theColoursBorrowedFromRuneLiteAreStillTheOnesTheDesignUses()
	{
		assertEquals(0x1E1E1E, PanelColors.PANEL.getRGB() & 0xFFFFFF);
		assertEquals(0x282828, PanelColors.BOX.getRGB() & 0xFFFFFF);
		assertEquals(0xDC8A00, PanelColors.ACCENT.getRGB() & 0xFFFFFF);
	}

	private static boolean namesAColourOfItsOwn(Path source)
	{
		try
		{
			return A_COLOUR_OF_ITS_OWN.matcher(Files.readString(source)).find();
		}
		catch (IOException e)
		{
			throw new IllegalStateException(e);
		}
	}
}
