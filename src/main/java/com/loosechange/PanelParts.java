package com.loosechange;

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.annotation.Nullable;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;

/**
 * The sidebar's stateless pieces: cards that stand where the list goes, the
 * plain box, small labels and helpers. Swing thread.
 */
final class PanelParts
{
	/** Card text width: Swing's HTML widths run wide, so this is less than the 189 px there is. */
	private static final int CARD_TEXT_WIDTH = 125;
	/** Getting Started: the step number's column, and the text beside it. */
	private static final int STEP_NUMBER_WIDTH = 10;
	private static final int STEP_TEXT_WIDTH = 134;

	private PanelParts()
	{
	}

	/** An icon, a bold line and one sentence, in a tile where the list goes. */
	static JComponent card(@Nullable BufferedImage icon, String title, String text)
	{
		JPanel c = new JPanel();
		c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
		c.setBackground(PanelStyle.BOX);
		c.setBorder(new EmptyBorder(14, 10, 13, 10));
		if (icon != null)
		{
			JLabel i = new JLabel(new ImageIcon(icon));
			i.setAlignmentX(Component.CENTER_ALIGNMENT);
			i.setBorder(new EmptyBorder(0, 0, 6, 0));
			c.add(i);
		}
		JLabel t = new JLabel(title);
		t.setFont(PanelStyle.BOLD);
		t.setForeground(Color.WHITE);
		t.setAlignmentX(Component.CENTER_ALIGNMENT);
		t.setBorder(new EmptyBorder(0, 0, 6, 0));
		c.add(t);
		JLabel body = new JLabel("<html><div style='text-align:center;width:" + CARD_TEXT_WIDTH + "px'>" + RowTooltip.escape(text) + "</div></html>");
		body.setFont(PanelStyle.REGULAR);
		body.setForeground(PanelStyle.LABEL);
		body.setAlignmentX(Component.CENTER_ALIGNMENT);
		c.add(body);
		return c;
	}

	/**
	 * Before any bank is seen: "Getting Started" and numbered steps,
	 * hairlines between. The first step, the one to do now, is white; the
	 * rest say what follows, in grey.
	 */
	static JComponent gettingStarted(String... steps)
	{
		JPanel c = new JPanel(new DynamicGridLayout(0, 1, 0, 0));
		c.setBackground(PanelStyle.BOX);
		c.setBorder(new EmptyBorder(10, 8, 4, 8));
		JLabel title = new JLabel("Getting Started");
		title.setFont(PanelStyle.TITLE_FONT);
		title.setForeground(Color.WHITE);
		title.setBorder(new EmptyBorder(0, 0, 9, 0));
		c.add(title);
		for (int i = 0; i < steps.length; i++)
		{
			JPanel step = new JPanel(new BorderLayout(8, 0));
			step.setOpaque(false);
			step.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, PanelStyle.RULE),
				new EmptyBorder(8, 0, 8, 0)));
			JLabel n = new JLabel(String.valueOf(i + 1));
			n.setFont(PanelStyle.BOLD);
			n.setForeground(PanelStyle.ACCENT);
			n.setVerticalAlignment(SwingConstants.TOP);
			n.setPreferredSize(new Dimension(STEP_NUMBER_WIDTH, n.getPreferredSize().height));
			step.add(n, BorderLayout.WEST);
			JLabel text = new JLabel("<html><div style='width:" + STEP_TEXT_WIDTH + "px'>" + RowTooltip.escape(steps[i]) + "</div></html>");
			text.setFont(PanelStyle.REGULAR);
			text.setForeground(i == 0 ? Color.WHITE : PanelStyle.LABEL);
			text.setVerticalAlignment(SwingConstants.TOP);
			step.add(text, BorderLayout.CENTER);
			c.add(step);
		}
		return c;
	}

	/** A box with no title bar, for a list the Sell / Keep strip titles. */
	static JPanel plainBox()
	{
		JPanel box = new JPanel(new DynamicGridLayout(0, 1, 0, 0));
		box.setBackground(PanelStyle.BOX);
		box.setBorder(new EmptyBorder(5, 8, 8, 8));
		return box;
	}

	/** A box title's count, in grey. */
	static JLabel count(int n)
	{
		JLabel l = new JLabel(Gp.exact(n));
		l.setFont(PanelStyle.REGULAR);
		l.setForeground(PanelStyle.LABEL);
		return l;
	}

	/**
	 * Empties a container quickly. RuneLite's window holds the game as a
	 * heavyweight canvas, so AWT works out the window's visible shape again
	 * for every component taken out of it, walking the neighbours each time:
	 * emptying Entire Bank's few thousand components that way froze the client
	 * for about 10 seconds. AWT skips that work for a component whose container
	 * is already marked invalid, so everything is marked first (top down, so
	 * each mark stops at its parent), then removed. The list is laid out again
	 * right after anyway.
	 */
	static void clear(JPanel container)
	{
		invalidateTree(container);
		container.removeAll();
	}

	private static void invalidateTree(Container c)
	{
		c.invalidate();
		for (Component child : c.getComponents())
		{
			if (child instanceof Container)
			{
				invalidateTree((Container) child);
			}
		}
	}

	static BufferedImage faded(BufferedImage image, float alpha)
	{
		BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
		g.drawImage(image, 0, 0, null);
		g.dispose();
		return out;
	}

	static JMenuItem item(String text, Runnable action)
	{
		JMenuItem i = new JMenuItem(text);
		i.addActionListener(e -> action.run());
		return i;
	}
}
