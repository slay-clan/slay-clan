package com.slayclan.panel;

import java.util.Optional;
import lombok.RequiredArgsConstructor;

/**
 * An event kind such as "botw" as the letters of the words it stands for, "Boss of the Week". It ties the two
 * together without either being written in the plugin: the clan names its ranks and Wise Old Man titles, and
 * the bot names the kinds.
 */
@RequiredArgsConstructor(staticName = "of")
public final class Initialism
{
	private final String letters;

	public boolean isSpelledBy(Words phrase)
	{
		return !letters.isEmpty() && phrase.initials().equalsIgnoreCase(letters);
	}

	/**
	 * What is left of the title once the kind is taken out, written as the letters or as the words they stand
	 * for. Empty when the title does not name the kind, so the caller keeps the title as it was written.
	 */
	public Optional<String> takenOutOf(Words title)
	{
		if (letters.isEmpty())
		{
			return Optional.empty();
		}
		return title.cutsFor(this).stream()
			.filter(cut -> names(cut.getRun()))
			.map(cut -> cut.getRest().withoutLooseEnds())
			.findFirst();
	}

	int length()
	{
		return letters.length();
	}

	private boolean names(Words run)
	{
		return isWrittenAs(run) || isSpelledOutBy(run);
	}

	private boolean isWrittenAs(Words run)
	{
		return run.count() == 1 && run.letters().equalsIgnoreCase(letters);
	}

	private boolean isSpelledOutBy(Words run)
	{
		return run.count() == letters.length() && run.initials().equalsIgnoreCase(letters);
	}
}
