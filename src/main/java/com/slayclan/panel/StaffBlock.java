package com.slayclan.panel;

import java.util.List;
import lombok.Data;

/**
 * What the clan bot adds to its answer for a member with the Bot control role. Field names are the bot's contract,
 * and every one of them may be missing, so nothing here is read without a check.
 */
@Data
public class StaffBlock
{
	/** The owner's own clan cash in gp, which decides whether a gp trade is asked about as clan cash. */
	private Double clanCashHeld;
	private BuyIns buyIns;
	private ClanCash clanCash;
	private List<OpenList> lists;
	private List<Waiting> waiting;

	@Data
	public static class BuyIns
	{
		private List<Holding> holding;
		/** Only the rows the owner has not paid yet. */
		private List<ToPay> toPay;
	}

	@Data
	public static class Holding
	{
		private String event;
		private Double gp;
	}

	@Data
	public static class ToPay
	{
		private String event;
		private String member;
		private Double gp;
	}

	@Data
	public static class ClanCash
	{
		private Double total;
		private List<Holder> holders;
	}

	@Data
	public static class Holder
	{
		private String name;
		private Double gp;
		private boolean you;
	}

	@Data
	public static class OpenList
	{
		private String kind;
		private String title;
		private String state;
		private Double pot;
		private String summary;
		private List<String> warnings;
		private String link;
		private List<Row> rows;
		private List<Holder> holdings;
		private Double total;
		private List<String> payLines;
		private List<Holder> after;
	}

	@Data
	public static class Row
	{
		private Integer number;
		private String text;
		/** Missing on a buy-in row. */
		private Double gp;
		private Boolean paid;
		/** An ISO time with offset, missing on a row of an older bot. */
		private String recordedAt;
		/** The member's name as stored, missing on a row of an older bot. */
		private String payer;
	}

	@Data
	public static class Waiting
	{
		private String kind;
		/** Every waiting post, also those past the ones listed. */
		private Integer count;
		/** Oldest first. */
		private List<Post> posts;
	}

	@Data
	public static class Post
	{
		private String who;
		private String what;
		private String postedAt;
		private String link;
	}
}
