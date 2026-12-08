package com.slayclan.trigger;

import java.util.Locale;
import java.util.Optional;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class ContractFulfilledDetectorTest
{
	private final ContractFulfilledDetector detector = new ContractFulfilledDetector();

	@Test
	public void turnsFulfilledLineIntoContractNamedLikeTheInventoryItem()
	{
		assertEquals(Optional.of("CONTRACT:Contract of Glyphic Attenuation"),
			detector.detect("Contract of glyphic attenuation, fulfilled."));
	}

	@Test
	public void colouredFulfilledLinePostsTheContract()
	{
		assertEquals(Optional.of("CONTRACT:Contract of Oathplate Acquisition"),
			detector.detect("<col=ef1020>Contract of oathplate acquisition, fulfilled.</col>"));
	}

	@Test
	public void aFulfilledLineWithARepeatCounterStillPostsTheContract()
	{
		assertEquals(Optional.of("CONTRACT:Contract of Sensory Clouding"),
			detector.detect("Contract of sensory clouding, fulfilled (2)"));
	}

	@Test
	public void otherGameMessagesPostNoContract()
	{
		assertEquals(Optional.empty(), detector.detect("Your Yama success count is: 12."));
		assertEquals(Optional.empty(), detector.detect(null));
	}

	@Test
	public void keepsSmallWordsLowerCaseLikeTheItemName()
	{
		assertEquals(Optional.of("CONTRACT:Contract of Breath of Forfeit"),
			detector.detect("Contract of breath of forfeit, fulfilled."));
	}

	@Test
	public void anUpperCaseFulfilledLinePostsTheSameContractOnATurkishLanguageComputer()
	{
		Locale computerLanguage = Locale.getDefault();
		Locale.setDefault(Locale.forLanguageTag("tr"));
		try
		{
			assertEquals(Optional.of("CONTRACT:Contract of Shard Acquisition"),
				detector.detect("CONTRACT OF SHARD ACQUISITION, FULFILLED."));
		}
		finally
		{
			Locale.setDefault(computerLanguage);
		}
	}
}
