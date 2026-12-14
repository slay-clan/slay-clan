package com.slayclan.notsent;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;

/** Kept in memory only: the plugin records on the client thread and the side panel reads off it. */
@Singleton
public class NotSentPosts
{
	private static final int KEPT = 3;

	private final Deque<NotSentPost> newestFirst = new ArrayDeque<>();
	private final Clock clock;

	@Inject
	public NotSentPosts()
	{
		this(Clock.systemUTC());
	}

	NotSentPosts(Clock clock)
	{
		this.clock = clock;
	}

	/**
	 * A row already listed moves to the top instead of being listed twice, so the same skip over and over
	 * never pushes the other rows out.
	 *
	 * @return whether the list changed
	 */
	public synchronized boolean add(String what, NotSentReason reason)
	{
		NotSentPost post = new NotSentPost(what, reason, clock.instant());
		boolean alreadyOnTop = post.equals(newestFirst.peekFirst());
		newestFirst.remove(post);
		newestFirst.addFirst(post);
		if (alreadyOnTop)
		{
			return false;
		}
		while (newestFirst.size() > KEPT)
		{
			newestFirst.removeLast();
		}
		return true;
	}

	public synchronized List<NotSentPost> newestFirst()
	{
		return List.copyOf(newestFirst);
	}

	public synchronized void clear()
	{
		newestFirst.clear();
	}
}
