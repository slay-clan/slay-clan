package com.slayclan.panel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.Value;

/** A title or rank name as its words, so it can be compared with the letters an event kind is written in. */
final class Words
{
	private static final String SEPARATORS = "[\\s\\-:–—·|,]+";
	private static final Pattern NOT_A_LETTER_OR_DIGIT = Pattern.compile("[^\\p{L}\\p{N}]");
	private static final UnaryOperator<String> LETTERS_ONLY = word -> NOT_A_LETTER_OR_DIGIT.matcher(word).replaceAll("");

	private final List<String> words;

	private Words(List<String> words)
	{
		this.words = words;
	}

	/** A missing text has no words. */
	static Words in(String text)
	{
		return new Words(Arrays.stream(PanelText.trimmed(text).split("\\s+")).filter(word -> !word.isEmpty()).collect(Collectors.toList()));
	}

	/** A run of words in a row, with the words left around it. */
	@Value
	static class Cut
	{
		Words run;
		Words rest;
	}

	/**
	 * Every way to cut the kind out, from the left: at each word first that word alone, where the kind may stand
	 * as its letters, then as many words as the kind has letters, where it may be spelled out.
	 */
	List<Cut> cutsFor(Initialism kind)
	{
		List<Cut> cuts = new ArrayList<>();
		for (int start = 0; start < words.size(); start++)
		{
			for (int length : new int[]{1, kind.length()})
			{
				int end = start + length;
				if (end <= words.size())
				{
					cuts.add(cut(words.subList(start, end), words.subList(0, start), words.subList(end, words.size())));
				}
			}
		}
		return cuts;
	}

	private static Cut cut(List<String> run, List<String> before, List<String> after)
	{
		List<String> rest = new ArrayList<>(before);
		rest.addAll(after);
		return new Cut(new Words(run), new Words(rest));
	}

	int count()
	{
		return words.size();
	}

	String initials()
	{
		return words.stream().map(LETTERS_ONLY).filter(word -> !word.isEmpty())
			.map(word -> word.substring(0, 1)).collect(Collectors.joining());
	}

	String letters()
	{
		return words.stream().map(LETTERS_ONLY).collect(Collectors.joining());
	}

	/** Joined again, without the dashes and colons a cut leaves hanging at either end. */
	String withoutLooseEnds()
	{
		return String.join(" ", words).replaceAll("^" + SEPARATORS + "|" + SEPARATORS + "$", "");
	}
}
