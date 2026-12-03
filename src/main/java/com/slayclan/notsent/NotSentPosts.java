package com.slayclan.notsent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import javax.inject.Singleton;

/** Kept in memory only: the plugin records on the client thread and the side panel reads off it. */
@Singleton
public class NotSentPosts
{
	private static final int KEPT = 3;

	private final Deque<NotSentPost> newestFirst = new ArrayDeque<>();

	public synchronized void add(String what, NotSentReason reason)
	{
		newestFirst.addFirst(new NotSentPost(what, reason));
		while (newestFirst.size() > KEPT)
		{
			newestFirst.removeLast();
		}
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
