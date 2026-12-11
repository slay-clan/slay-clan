package com.slayclan.panel;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.Set;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PanelReplyParser
{
	private static final String STATUS_OK = "ok";
	private static final String STATUS_REFUSED = "refused";
	private static final String STAFF_KEY = "staff";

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
			JsonObject panel = tree.getAsJsonObject().getAsJsonObject("panel");
			reply.getPanel().setSentKeys(Set.copyOf(panel.keySet()));
			reply.getPanel().setStaff(staffIn(panel));
			return PanelFetch.loaded(reply.getPanel().withoutGaps());
		}
		return PanelFetch.failed(PanelFetch.Outcome.UNAVAILABLE);
	}

	private static boolean carriesThePanel(Reply reply)
	{
		return STATUS_OK.equals(reply.getStatus()) && reply.getPanel() != null;
	}

	private static boolean isAnObject(JsonElement element)
	{
		return element != null && element.isJsonObject();
	}

	private StaffBlock staffIn(JsonObject panel)
	{
		JsonElement staff = panel.get(STAFF_KEY);
		if (!isAnObject(staff))
		{
			return null;
		}
		try
		{
			return gson.fromJson(staff, StaffBlock.class);
		}
		catch (JsonParseException unreadable)
		{
			log.debug("The clan bot's staff block could not be read ({})", unreadable.getClass().getSimpleName());
			return null;
		}
	}
}
