package com.slayclan;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum PbAnswersInChat
{
	ALL("All"),
	// The constant keeps the name profiles store, while the label says what the choice shows
	SENT_FOR_REVIEW_ONLY("All except too slow"),
	NONE("None");

	private final String text;

	@Override
	public String toString()
	{
		return text;
	}
}
