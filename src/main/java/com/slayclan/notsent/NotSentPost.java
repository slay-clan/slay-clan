package com.slayclan.notsent;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Value;

@Value
@AllArgsConstructor
public class NotSentPost
{
	String what;
	NotSentReason reason;
	/** Null when not known. Left out of equality so a row skipped again counts as the same row. */
	@EqualsAndHashCode.Exclude
	Instant at;

	public NotSentPost(String what, NotSentReason reason)
	{
		this(what, reason, null);
	}
}
