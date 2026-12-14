package com.slayclan.config;

import lombok.Data;

@Data
public class ClanRankDefinition
{
	private String name;
	/** Name of the in-game clan title whose picture the rank uses, such as "Serenist"; null when the clan gave none. */
	private String icon;
	/** The rank shown while the member is logged in on an alt. */
	private boolean alt;
}
