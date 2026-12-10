package com.slayclan.drop;

import java.util.List;
import lombok.Value;

@Value
public class LootRouting
{
	List<DropJudgement> judgements;
	List<LootMatch> lootMatches;
}
