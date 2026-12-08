package com.slayclan.discord;

import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Value;
import lombok.With;

/**
 * A post as the clan bot reads it: the kind, a nonce that makes a retry safe, the account it was made on and
 * the fields of that kind. Snapshots carry their entries inline. Field names are the bot's contract. A feed
 * post is bookkeeping the member did not cause right now, so its receipt stays out of the chat. The task the
 * post completes, if any, is not sent; it lets the bot's answer settle the task.
 */
@Value
@With
public class PostPayload
{
	String kind;
	String nonce;
	String account;
	String accountHash;
	String at;
	Map<String, String> fields;
	List<?> entries;
	@With(AccessLevel.NONE)
	transient String taskId;

	// Lombok's generated wither compares the string by reference, which code scanning flags
	public PostPayload withTaskId(String taskId)
	{
		return new PostPayload(kind, nonce, account, accountHash, at, fields, entries, taskId);
	}

	public boolean isReceiptQuiet()
	{
		// A post of a kind this version does not know is kept from a newer one, and its answer must still settle it
		return PostKind.find(kind).map(PostKind::isFeed).orElse(false);
	}
}
