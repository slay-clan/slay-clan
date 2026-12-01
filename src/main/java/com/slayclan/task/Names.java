package com.slayclan.task;

import java.util.Optional;

/**
 * Compares task triggers and item names the way players type them: apostrophes cannot be typed in the
 * game chat, so they are ignored along with case.
 */
public final class Names
{
	private static final String WILDCARD = "*";

	private Names()
	{
	}

	public static boolean same(String a, String b)
	{
		return a != null && b != null && normalize(a).equals(normalize(b));
	}

	/**
	 * Like {@link #same}, except that a pattern ending in {@code *} matches every name starting with the rest.
	 */
	public static boolean matches(String pattern, String name)
	{
		if (pattern == null || name == null)
		{
			return false;
		}
		return wildcardPrefix(pattern)
			.map(prefix -> normalize(name).startsWith(normalize(prefix)))
			.orElseGet(() -> same(pattern, name));
	}

	public static Optional<String> wildcardPrefix(String pattern)
	{
		String trimmed = pattern.trim();
		if (!trimmed.endsWith(WILDCARD))
		{
			return Optional.empty();
		}
		return Optional.of(trimmed.substring(0, trimmed.length() - WILDCARD.length()));
	}

	public static String normalize(String name)
	{
		return name.replaceAll("['’`]", "").trim().toLowerCase();
	}
}
