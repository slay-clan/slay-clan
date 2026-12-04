package com.slayclan.panel;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.Set;
import lombok.Data;

public class PanelReplyParser
{
	private static final String STATUS_OK = "ok";
	private static final String STATUS_REFUSED = "refused";

	private final Gson gson;

	@Data
	private static class Reply
	{
		private String status;
		private String message;
		private String reason;
		private MemberPanel panel;
	}

	public PanelReplyParser(Gson gson)
	{
		this.gson = gson;
	}

	public PanelFetch parse(String body)
	{
		JsonElement tree;
		Reply reply;
		try
		{
			tree = gson.fromJson(body, JsonElement.class);
			reply = gson.fromJson(tree, Reply.class);
		}
		catch (JsonParseException e)
		{
			return PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE);
		}
		if (reply == null)
		{
			return PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE);
		}
		if (STATUS_REFUSED.equals(reply.getStatus()))
		{
			return PanelFetch.refused(reply.getReason() == null ? PanelText.trimmed(reply.getMessage()) : reply.getReason());
		}
		if (carriesThePanel(reply))
		{
			reply.getPanel().setSentKeys(sentKeys(tree));
			return PanelFetch.loaded(reply.getPanel().withoutGaps());
		}
		return PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE);
	}

	private static boolean carriesThePanel(Reply reply)
	{
		return STATUS_OK.equals(reply.getStatus()) && reply.getPanel() != null;
	}

	private static Set<String> sentKeys(JsonElement tree)
	{
		return Set.copyOf(tree.getAsJsonObject().getAsJsonObject("panel").keySet());
	}
}
