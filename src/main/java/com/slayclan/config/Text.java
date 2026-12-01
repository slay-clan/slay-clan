package com.slayclan.config;

final class Text
{
	private Text()
	{
	}

	static boolean isBlank(String value)
	{
		return value == null || value.trim().isEmpty();
	}
}
