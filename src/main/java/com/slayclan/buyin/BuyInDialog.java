package com.slayclan.buyin;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import net.runelite.api.Client;

/**
 * Not modal, so the game keeps running while the question is open and a player can keep trading. It never takes
 * the keyboard either: the player may be typing or pressing space in the game when it opens, which would
 * otherwise press the first event. Closing the window leaves the trade waiting in the side panel, which is also the
 * way out when no event is offered; a clan cash question is asked once and never kept. Event titles and names come
 * from the bot and other players, so no text here is read as HTML.
 */
@Singleton
public class BuyInDialog implements BuyInAsker
{
	static final String NO_EVENTS = "No event takes buy-ins right now.";
	private static final String NO_PAYOUT_EVENTS = "No event has an open payout list right now.";

	private final Client client;
	// Only touched on the Swing thread
	private final List<JDialog> open = new ArrayList<>();

	@Inject
	BuyInDialog(Client client)
	{
		this.client = client;
	}

	@Override
	public void ask(BuyInQuestion question, Consumer<BuyInAnswer> answered)
	{
		Window game = SwingUtilities.getWindowAncestor(client.getCanvas());
		JDialog dialog = new JDialog(game, title(question));
		AtomicBoolean done = new AtomicBoolean();
		Consumer<BuyInAnswer> answerOnce = answer ->
		{
			if (done.compareAndSet(false, true))
			{
				open.remove(dialog);
				dialog.dispose();
				answered.accept(answer);
			}
		};
		dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
		dialog.addWindowListener(new WindowAdapter()
		{
			@Override
			public void windowClosed(WindowEvent event)
			{
				answerOnce.accept(BuyInAnswer.CLOSED);
			}
		});
		dialog.setAutoRequestFocus(false);
		dialog.setFocusableWindowState(false);
		dialog.setContentPane(content(question, answerOnce));
		dialog.pack();
		dialog.setLocationRelativeTo(game);
		open.add(dialog);
		dialog.setVisible(true);
	}

	@Override
	public void closeAll()
	{
		new ArrayList<>(open).forEach(JDialog::dispose);
	}

	static String title(BuyInQuestion question)
	{
		return question.isAboutClanCash() ? "Slay Clan" : "Slay Clan " + question.subject();
	}

	static JPanel content(BuyInQuestion question, Consumer<BuyInAnswer> answer)
	{
		CompletedTrade trade = question.getTrade().getTrade().getTrade();
		JPanel choices = new JPanel(new GridLayout(0, 1, 0, 4));
		question.getChoices().forEach(choice -> choices.add(button(choice.getLabel(), () -> answer.accept(BuyInAnswer.chose(choice)))));
		choices.add(button(question.noLabel(), () -> answer.accept(BuyInAnswer.NO)));
		JPanel content = new JPanel(new BorderLayout(0, 10));
		content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
		JPanel asked = new JPanel(new GridLayout(0, 1, 0, 4));
		asked.add(plainText(new JLabel(question.asked())));
		if (question.offersNoEvent())
		{
			asked.add(plainText(new JLabel(trade.isGivenAway() ? NO_PAYOUT_EVENTS : NO_EVENTS)));
		}
		content.add(asked, BorderLayout.NORTH);
		content.add(choices, BorderLayout.CENTER);
		return content;
	}

	private static JButton button(String text, Runnable onClick)
	{
		JButton button = plainText(new JButton(text));
		button.setFocusable(false);
		button.addActionListener(event -> onClick.run());
		return button;
	}

	private static <T extends JComponent> T plainText(T component)
	{
		component.putClientProperty("html.disable", Boolean.TRUE);
		return component;
	}
}
