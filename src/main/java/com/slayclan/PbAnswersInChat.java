package com.slayclan;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum PbAnswersInChat
{
	ALL("All"),
	SENT_FOR_REVIEW_ONLY("Sent for review only"),
	NONE("None");

	private final String text;

	@Override
	public String toString()
	{
		return text;
	}
}
