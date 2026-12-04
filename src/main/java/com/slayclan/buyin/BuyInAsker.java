package com.slayclan.buyin;

import java.util.function.Consumer;

public interface BuyInAsker
{
	/** Called on the Swing thread; {@code answered} is called there too, once. */
	void ask(BuyInQuestion question, Consumer<BuyInAnswer> answered);

	/** Closes every open question without an answer, when the plugin is turned off. */
	void closeAll();
}
