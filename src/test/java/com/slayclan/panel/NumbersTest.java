package com.slayclan.panel;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class NumbersTest
{
	@Test
	public void pointsAreWrittenWithThousandsSeparators()
	{
		assertEquals("9,807", Numbers.whole(9807));
		assertEquals("0", Numbers.whole(0));
		assertEquals("127", Numbers.whole(127.4));
	}

	@Test
	public void largeEventGainsAreShortenedToThousandsAndMillions()
	{
		assertEquals("189", Numbers.compact(189));
		assertEquals("1,284", Numbers.compact(1284));
		assertEquals("312k", Numbers.compact(312_000));
		assertEquals("968k", Numbers.compact(968_900));
		assertEquals("1.33m", Numbers.compact(1_339_999));
		assertEquals("20m", Numbers.compact(20_000_000));
		assertEquals("14.2m", Numbers.compact(14_200_000));
	}

	@Test
	public void aGainJustUnderARoundNumberIsNeverShownAsReachingIt()
	{
		assertEquals("299k", Numbers.compact(299_999));
		assertEquals("999k", Numbers.compact(999_999));
	}

	@Test
	public void valuesFromOneBillionAreShortenedToBillions()
	{
		assertEquals("1.1b", Numbers.compact(1_100_000_000L));
		assertEquals("2b", Numbers.compact(2_000_000_000L));
		assertEquals("1.5b", Numbers.compact(1_500_000_000L));
	}

	@Test
	public void aValueJustUnderOneBillionStaysInMillions()
	{
		assertEquals("999.99m", Numbers.compact(999_999_999L));
	}

	@Test
	public void anAmountThatTheShortFormWouldCutShortIsWrittenInFullGp()
	{
		assertEquals("79,388,500", Numbers.tradeGp(79_388_500));
		assertEquals("1,620,001", Numbers.tradeGp(1_620_001));
		assertEquals("312,500", Numbers.tradeGp(312_500));
		assertEquals("1,100,000,001", Numbers.tradeGp(1_100_000_001L));
	}

	@Test
	public void anAmountThatTheShortFormShowsExactlyKeepsTheShortForm()
	{
		assertEquals("79.38m", Numbers.tradeGp(79_380_000));
		assertEquals("1.62m", Numbers.tradeGp(1_620_000));
		assertEquals("200m", Numbers.tradeGp(200_000_000));
		assertEquals("312k", Numbers.tradeGp(312_000));
		assertEquals("1.5b", Numbers.tradeGp(1_500_000_000L));
		assertEquals("50,000", Numbers.tradeGp(50_000));
	}
}
