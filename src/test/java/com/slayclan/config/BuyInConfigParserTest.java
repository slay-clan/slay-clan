package com.slayclan.config;

import com.google.gson.Gson;
import com.slayclan.buyin.BuyInSettings;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BuyInConfigParserTest
{
	private final RemoteConfigParser parser = new RemoteConfigParser(new Gson());

	@Test
	public void buyInRanksInTheClanConfigSwitchBuyInsOnForThoseRanks()
	{
		BuyInSettings buyIns = withBuyIns("{\"ranks\":[\"Captain\",\"General\"],\"minimum\":5000000}");

		assertTrue(buyIns.isOn());
		assertEquals(List.of("Captain", "General"), buyIns.getRanks());
	}

	@Test
	public void theBuyInMinimumComesFromTheClanConfig()
	{
		assertEquals(5_000_000L, withBuyIns("{\"ranks\":[\"Captain\"],\"minimum\":5000000}").getMinimum());
	}

	@Test
	public void aClanConfigWithoutBuyInsLeavesBuyInsOff()
	{
		RemoteConfig config = parser.parse(TestConfigs.VALID_JSON).orElseThrow();

		assertFalse(config.getBuyIns().isOn());
	}

	@Test
	public void anEmptyListOfBuyInRanksLeavesBuyInsOff()
	{
		assertFalse(withBuyIns("{\"ranks\":[],\"minimum\":1}").isOn());
	}

	@Test
	public void aBuyInMinimumThatIsNotANumberAsksAboutEveryTradeAndTheTasksKeepWorking()
	{
		RemoteConfig config = with("\"buyIns\":{\"ranks\":[\"Captain\"],\"minimum\":\"lots\"}");

		assertEquals(0L, config.getBuyIns().getMinimum());
		assertEquals(1, config.getTasks().size());
	}

	@Test
	public void theExampleConfigShipsBuyInsSwitchedOff() throws Exception
	{
		RemoteConfig config = parser.parse(Files.readString(Path.of("docs/example-config.json"))).orElseThrow();

		assertFalse(config.getBuyIns().isOn());
	}

	private BuyInSettings withBuyIns(String buyIns)
	{
		return with("\"buyIns\":" + buyIns).getBuyIns();
	}

	private RemoteConfig with(String topLevelField)
	{
		return parser.parse(TestConfigs.VALID_JSON.replace("\"tasks\"", topLevelField + ",\"tasks\"")).orElseThrow();
	}
}
