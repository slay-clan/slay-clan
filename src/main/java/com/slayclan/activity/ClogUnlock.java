package com.slayclan.activity;

import lombok.Value;

@Value
public class ClogUnlock
{
	public enum IdSource
	{
		RECEIVED("received"),
		NAME("name");

		private final String fieldValue;

		IdSource(String fieldValue)
		{
			this.fieldValue = fieldValue;
		}

		public String fieldValue()
		{
			return fieldValue;
		}
	}

	String name;
	int itemId;
	IdSource idSource;
}
