package com.loosechange;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Map;
import javax.swing.JLabel;

/**
 * A one-line label whose characters sit an even distance apart, for the big
 * total. The RuneScape bold font spaces its digits unevenly ("7" touches "4",
 * then a wide gap after the "4": 0 px and 3 px at its own 16 px, where the
 * rest are 2), and scaled up for the total the gap after a 4 reached 5 px.
 * Here each character's drawn edge is placed a set gap after
 * the one before, an eighth of the font size (2 px at 16). Text only, no
 * icon; left-aligned and centred up and down like a JLabel. Swing thread.
 */
final class EvenText extends JLabel
{
	/** How wide {@code text} draws in {@code font}, gaps evened out. */
	static float width(Font font, String text, FontRenderContext frc)
	{
		if (text == null || text.isEmpty())
		{
			return 0;
		}
		GlyphVector gv = spaced(font, text, frc);
		Rectangle2D first = gv.getGlyphVisualBounds(0).getBounds2D();
		Rectangle2D last = gv.getGlyphVisualBounds(text.length() - 1).getBounds2D();
		return (float) (last.getMaxX() - first.getMinX());
	}

	/** The text's glyphs moved so each starts a gap after the last one's drawn edge; the first's edge at x = 0. */
	private static GlyphVector spaced(Font font, String text, FontRenderContext frc)
	{
		GlyphVector gv = font.createGlyphVector(frc, text);
		float gap = font.getSize2D() / 8f;
		double edge = 0;
		for (int i = 0; i < gv.getNumGlyphs(); i++)
		{
			Point2D origin = gv.getGlyphPosition(i);
			Rectangle2D drawn = gv.getGlyphVisualBounds(i).getBounds2D();
			double bearing = drawn.getMinX() - origin.getX();
			// A blank glyph (a space) has no drawn edge: it keeps its own advance.
			double width = drawn.isEmpty() ? gv.getGlyphMetrics(i).getAdvance() : drawn.getWidth();
			gv.setGlyphPosition(i, new Point2D.Double(edge - bearing, origin.getY()));
			edge += width + gap;
		}
		return gv;
	}

	private FontRenderContext frc()
	{
		return getFontMetrics(getFont()).getFontRenderContext();
	}

	@Override
	public Dimension getPreferredSize()
	{
		Insets in = getInsets();
		FontMetrics fm = getFontMetrics(getFont());
		int w = (int) Math.ceil(width(getFont(), getText(), frc()));
		return new Dimension(w + in.left + in.right, fm.getHeight() + in.top + in.bottom);
	}

	@Override
	public Dimension getMinimumSize()
	{
		return getPreferredSize();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		String text = getText();
		if (text == null || text.isEmpty())
		{
			return;
		}
		Graphics2D g2 = (Graphics2D) g.create();
		// The same text smoothing Swing gives its labels.
		Map<?, ?> hints = (Map<?, ?>) Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
		if (hints != null)
		{
			g2.addRenderingHints(hints);
		}
		g2.setFont(getFont());
		g2.setColor(getForeground());
		Insets in = getInsets();
		FontMetrics fm = g2.getFontMetrics();
		int inner = getHeight() - in.top - in.bottom;
		int baseline = in.top + (inner - fm.getHeight()) / 2 + fm.getAscent();
		g2.drawGlyphVector(spaced(getFont(), text, g2.getFontRenderContext()), in.left, baseline);
		g2.dispose();
	}
}
