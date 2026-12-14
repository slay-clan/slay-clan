package com.slayclan.activity;

import java.time.Instant;
import lombok.Value;

@Value
public class ClogLineArrival
{
	Account account;
	Instant at;
	int logSlots;
}
