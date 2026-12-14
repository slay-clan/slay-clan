package com.slayclan.panel;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import javax.swing.Icon;

/**
 * The design's small signs, drawn instead of typed: RuneLite's fonts have no star, fold arrows, link arrow,
 * ellipsis or check mark, and what a missing sign falls back to differs per computer.
 */
final class PanelIcons
{
	private static final int TROPHY_SIZE = 12;

	private PanelIcons()
	{
	}

	static Icon star(Color color)
	{
		return new Drawn(10, color, painter ->
		{
			Path2D star = new Path2D.Double();
			for (int point = 0; point < 10; point++)
			{
				double radius = point % 2 == 0 ? 5 : 2.1;
				double angle = Math.PI * point / 5 - Math.PI / 2;
				double x = 5 + radius * Math.cos(angle);
				double y = 5.4 + radius * Math.sin(angle);
				if (point == 0)
				{
					star.moveTo(x, y);
				}
				else
				{
					star.lineTo(x, y);
				}
			}
			star.closePath();
			painter.fill(star);
		});
	}

	static Icon trophy(Color color)
	{
		return trophy(color, TROPHY_SIZE);
	}

	static Icon trophy(Color color, int size)
	{
		double scale = (double) size / TROPHY_SIZE;
		return new Drawn(size, color, painter ->
		{
			painter.scale(scale, scale);
			drawTrophy(painter);
		});
	}

	private static void drawTrophy(Graphics2D painter)
	{
		Path2D cup = new Path2D.Double();
		cup.moveTo(3, 1);
		cup.lineTo(9, 1);
		cup.lineTo(9, 4.5);
		cup.curveTo(9, 7, 7.5, 7.8, 6, 7.8);
		cup.curveTo(4.5, 7.8, 3, 7, 3, 4.5);
		cup.closePath();
		painter.fill(cup);
		painter.fill(new Rectangle2D.Double(5.2, 7.5, 1.6, 2));
		painter.fill(new Rectangle2D.Double(3.5, 9.5, 5, 1.5));
		painter.setStroke(new BasicStroke(1.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		painter.draw(new Arc2D.Double(0.8, 1.6, 3.4, 3.6, 90, 180, Arc2D.OPEN));
		painter.draw(new Arc2D.Double(7.8, 1.6, 3.4, 3.6, 90, -180, Arc2D.OPEN));
	}

	static Icon fold(boolean open, Color color)
	{
		return new Drawn(9, color, painter ->
		{
			Path2D arrow = new Path2D.Double();
			arrow.moveTo(1, open ? 6.5 : 2.5);
			arrow.lineTo(8, open ? 6.5 : 2.5);
			arrow.lineTo(4.5, open ? 2.5 : 6.5);
			arrow.closePath();
			painter.fill(arrow);
		});
	}

	static Icon opensInBrowser(Color color)
	{
		return new Drawn(9, color, painter ->
		{
			painter.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			Path2D arrow = new Path2D.Double();
			arrow.moveTo(1.5, 7.5);
			arrow.lineTo(7.5, 1.5);
			arrow.moveTo(3.5, 1.5);
			arrow.lineTo(7.5, 1.5);
			arrow.lineTo(7.5, 5.5);
			painter.draw(arrow);
		});
	}

	static Icon placesLeftOut(Color color)
	{
		return new Drawn(13, color, painter ->
		{
			for (int dot = 0; dot < 3; dot++)
			{
				painter.fillOval(1 + dot * 4, 5, 2, 2);
			}
		});
	}

	static Icon check(Color color)
	{
		return new Drawn(10, color, PanelIcons::drawCheck);
	}

	static Icon cross(Color color)
	{
		return new Drawn(10, color, PanelIcons::drawCross);
	}

	static Icon readyTick(Color circle, Color mark)
	{
		return new Drawn(16, circle, painter ->
		{
			painter.fillOval(0, 0, 16, 16);
			painter.setColor(mark);
			painter.translate(3, 3);
			drawCheck(painter);
		});
	}

	private static final int EYE_SIZE = 16;
	private static final int WAITING_DOT_SIZE = 7;

	static Icon eye(Color color)
	{
		return new Drawn(EYE_SIZE, color, PanelIcons::drawEye);
	}

	static Icon eyeSlashed(Color color)
	{
		return new Drawn(EYE_SIZE, color, painter ->
		{
			drawEye(painter);
			painter.draw(new Line2D.Double(3, 14, 13, 2));
		});
	}

	/** A copy of the picture with the yellow dot of something waiting in its top right corner, ringed so it stands off the picture. */
	/** The gap around the dot is cleared, not painted, since the sidebar behind it changes colour on hover and selection. */
	static BufferedImage withWaitingDot(BufferedImage picture)
	{
		BufferedImage dotted = new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D painter = dotted.createGraphics();
		painter.drawImage(picture, 0, 0, null);
		painter.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		int left = picture.getWidth() - WAITING_DOT_SIZE;
		painter.setComposite(AlphaComposite.Clear);
		painter.fillOval(left - 1, -1, WAITING_DOT_SIZE + 2, WAITING_DOT_SIZE + 2);
		painter.setComposite(AlphaComposite.SrcOver);
		painter.setColor(PanelColors.WAIT_YELLOW);
		painter.fillOval(left, 0, WAITING_DOT_SIZE, WAITING_DOT_SIZE);
		painter.dispose();
		return dotted;
	}

	static int widthAtHeight(BufferedImage image, int height)
	{
		return Math.max(1, image.getWidth() * height / image.getHeight());
	}

	private static void drawEye(Graphics2D painter)
	{
		painter.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		Path2D outline = new Path2D.Double();
		outline.moveTo(1, 8);
		outline.curveTo(3.5, 2, 12.5, 2, 15, 8);
		outline.curveTo(12.5, 14, 3.5, 14, 1, 8);
		painter.draw(outline);
		painter.fill(new Ellipse2D.Double(5.6, 5.6, 4.8, 4.8));
	}

	private static void drawCheck(Graphics2D painter)
	{
		painter.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		Path2D check = new Path2D.Double();
		check.moveTo(1.5, 5.5);
		check.lineTo(4, 8);
		check.lineTo(8.5, 2.5);
		painter.draw(check);
	}

	private static void drawCross(Graphics2D painter)
	{
		painter.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		painter.draw(new Line2D.Double(2, 2, 8, 8));
		painter.draw(new Line2D.Double(8, 2, 2, 8));
	}

	private static class Drawn implements Icon
	{
		private final int size;
		private final Color color;
		private final Consumer<Graphics2D> drawing;

		Drawn(int size, Color color, Consumer<Graphics2D> drawing)
		{
			this.size = size;
			this.color = color;
			this.drawing = drawing;
		}

		@Override
		public void paintIcon(Component component, Graphics graphics, int x, int y)
		{
			Graphics2D painter = (Graphics2D) graphics.create();
			painter.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			painter.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			painter.translate(x, y);
			painter.setColor(color);
			drawing.accept(painter);
			painter.dispose();
		}

		@Override
		public int getIconWidth()
		{
			return size;
		}

		@Override
		public int getIconHeight()
		{
			return size;
		}
	}
}
