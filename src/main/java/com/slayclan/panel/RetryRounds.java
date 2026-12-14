package com.slayclan.panel;

public interface RetryRounds
{
	/** Negative when the plugin has no retry planned. */
	long secondsUntilNext();

	/** Counts rounds whose kept posts have all been sent or kept again, so a change means the kept posts changed. */
	long finished();
}
