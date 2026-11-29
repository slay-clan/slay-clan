package com.slayclan.panel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Ties an event kind such as "botw" to the words it stands for, "Boss of the Week", without either being
 * written in the plugin: the clan names its ranks and Wise Old Man titles, and the bot names the kinds.
 */
public final class Initialism
{
	private static final String SEPARATORS = "[\\s\\-:–—·|,]+";

	private Initialism()
	{
	}

	public static boolean spells(String phrase, String letters)
	{
		if (isBlank(letters))
		{
			return false;
		}
		return phrase != null && initials(words(phrase)).equalsIgnoreCase(letters.trim());
	}

	/** The title with the kind taken out, written as the letters or as the words they stand for. */
	public static String without(String title, String kind)
	{
		if (title == null)
		{
			return "";
		}
		List<String> words = words(title);
		if (isBlank(kind))
		{
			return title.trim();
		}
		String letters = kind.trim();
		for (int start = 0; start < words.size(); start++)
		{
			if (lettersOnly(words.get(start)).equalsIgnoreCase(letters))
			{
				return joined(words, start, start + 1);
			}
			if (isSpelledOutFrom(words, start, letters))
			{
				return joined(words, start, start + letters.length());
			}
		}
		return title.trim();
	}

	private static boolean isSpelledOutFrom(List<String> words, int start, String letters)
	{
		int end = start + letters.length();
		return end <= words.size() && initials(words.subList(start, end)).equalsIgnoreCase(letters);
	}

	private static String joined(List<String> words, int cutFrom, int cutTo)
	{
		List<String> kept = new ArrayList<>(words.subList(0, cutFrom));
		kept.addAll(words.subList(cutTo, words.size()));
		return String.join(" ", kept).replaceAll("^" + SEPARATORS + "|" + SEPARATORS + "$", "");
	}

	private static String initials(List<String> words)
	{
		return words.stream().map(Initialism::lettersOnly).filter(word -> !word.isEmpty())
			.map(word -> word.substring(0, 1)).collect(Collectors.joining());
	}

	private static String lettersOnly(String word)
	{
		return word.replaceAll("[^\\p{L}\\p{N}]", "");
	}

	private static List<String> words(String text)
	{
		return Arrays.stream(text.trim().split("\\s+")).filter(word -> !word.isEmpty()).collect(Collectors.toList());
	}

	private static boolean isBlank(String text)
	{
		return text == null || text.trim().isEmpty();
	}
}
