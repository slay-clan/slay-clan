package com.slayclan.trigger;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.runelite.client.util.Text;

public class ContractFulfilledDetector
{
	private static final Pattern FULFILLED_PATTERN = Pattern.compile("^Contract of (.+), fulfilled\\.?(?: \\(\\d+\\))?$", Pattern.CASE_INSENSITIVE);
	private static final String SMALL_WORD = "of";

	public Optional<String> detect(String chatMessage)
	{
		if (chatMessage == null)
		{
			return Optional.empty();
		}
		Matcher matcher = FULFILLED_PATTERN.matcher(Text.removeTags(chatMessage).trim());
		return matcher.find() ? Optional.of(Triggers.contract(itemName(matcher.group(1)))) : Optional.empty();
	}

	private static String itemName(String chatName)
	{
		return "Contract of " + Arrays.stream(chatName.split(" "))
			.map(ContractFulfilledDetector::capitalized)
			.collect(Collectors.joining(" "));
	}

	private static String capitalized(String word)
	{
		if (staysLowerCase(word))
		{
			return word.toLowerCase(Locale.ROOT);
		}
		return Character.toUpperCase(word.charAt(0)) + word.substring(1).toLowerCase(Locale.ROOT);
	}

	private static boolean staysLowerCase(String word)
	{
		return word.isEmpty() || SMALL_WORD.equalsIgnoreCase(word);
	}
}
