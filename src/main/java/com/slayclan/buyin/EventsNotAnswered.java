package com.slayclan.buyin;

import java.io.IOException;
import java.util.concurrent.CompletionException;
import lombok.Getter;

/** The bot gave no list of open events. Any other failure, such as a lost connection, counts as unreachable. */
public class EventsNotAnswered extends IOException
{
	public enum Why
	{
		UNREACHABLE("could not be reached"),
		TOKEN_REFUSED("did not accept your clan token"),
		BUSY("was busy");

		/** Follows "The clan bot " in the notices. */
		@Getter
		private final String said;

		Why(String said)
		{
			this.said = said;
		}
	}

	@Getter
	private final Why why;

	public EventsNotAnswered(Why why)
	{
		super("The clan bot " + why.getSaid());
		this.why = why;
	}

	public static Why whyOf(Throwable failure)
	{
		Throwable cause = unwrapped(failure);
		return cause instanceof EventsNotAnswered ? ((EventsNotAnswered) cause).getWhy() : Why.UNREACHABLE;
	}

	// A future made from the client's future with thenApply and the like hands on the failure wrapped
	private static Throwable unwrapped(Throwable failure)
	{
		return failure instanceof CompletionException ? failure.getCause() : failure;
	}
}
