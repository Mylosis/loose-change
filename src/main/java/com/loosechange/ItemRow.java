package com.loosechange;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.annotation.Nullable;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import net.runelite.client.util.AsyncBufferedImage;

/**
 * One item in a box: the game's item image with its stack number, the
 * name over a second line (the boss), and on the right the value in bold
 * over the price each. Without a second line, or a price each, that side is
 * one line centred beside the image. The Alch Tag sits before the value on its line.
 * Rows after the first get a hairline above. Kept rows look the same: the
 * Keep view is theirs alone. Swing thread.
 */
final class ItemRow extends JPanel
{
	static final int ICON_W = 36;
	static final int ICON_H = 32;

	/** What sits before the value: the Alch Tag icon, its word, or nothing. */
	static final class Alch
	{
		@Nullable
		final BufferedImage icon;
		final boolean word;

		Alch(@Nullable BufferedImage icon, boolean word)
		{
			this.icon = icon;
			this.word = word;
		}
	}

	/**
	 * @param second  the line under the name ("" for none)
	 * @param each    the price each, under the value ("" for none)
	 * @param alch    the Alch Tag before the value, or null
	 * @param first   the box's first row (no hairline above)
	 */
	ItemRow(AsyncBufferedImage image, String name, String second, String value, String each,
		@Nullable Alch alch, boolean first)
	{
		super(new BorderLayout(6, 0));
		setOpaque(false);
		setBackground(PanelStyle.ROW_HOVER);
		EmptyBorder pad = new EmptyBorder(3, 0, 3, 0);
		setBorder(first ? pad : new CompoundBorder(new MatteBorder(1, 0, 0, 0, PanelStyle.RULE), pad));

		JLabel icon = new JLabel();
		image.addTo(icon);
		icon.setPreferredSize(new Dimension(ICON_W, ICON_H));
		add(icon, BorderLayout.WEST);

		// Each side is two lines, or one centred up and down when its second is empty
		// (Entire Bank's single items, and the Show Drop Source setting off).
		JPanel text = new JPanel(new GridLayout(second.isEmpty() ? 1 : 2, 1, 0, 1));
		text.setOpaque(false);
		text.add(label(name, PanelStyle.REGULAR, Color.WHITE, SwingConstants.LEFT));
		if (!second.isEmpty())
		{
			text.add(label(second, PanelStyle.SMALL, PanelStyle.LABEL, SwingConstants.LEFT));
		}
		// Lets a long name end in "..." instead of pushing the value out.
		text.setMinimumSize(new Dimension(0, 0));
		text.setPreferredSize(new Dimension(0, ICON_H));
		add(text, BorderLayout.CENTER);

		JPanel right = new JPanel(new GridLayout(each.isEmpty() ? 1 : 2, 1, 0, 1));
		right.setOpaque(false);
		JPanel valueLine = new JPanel();
		valueLine.setLayout(new BoxLayout(valueLine, BoxLayout.X_AXIS));
		valueLine.setOpaque(false);
		valueLine.add(Box.createHorizontalGlue());
		if (alch != null)
		{
			JLabel tag = alch.word
				? label("Alch", PanelStyle.SMALL, ViewOverlay.ALCH_COLOR, SwingConstants.RIGHT)
				: new JLabel(alch.icon == null ? null : new ImageIcon(alch.icon));
			tag.setBorder(new EmptyBorder(0, 0, 0, 4));
			valueLine.add(tag);
		}
		valueLine.add(label(value, PanelStyle.BOLD, PanelStyle.VALUE, SwingConstants.RIGHT));
		right.add(valueLine);
		if (!each.isEmpty())
		{
			right.add(label(each, PanelStyle.SMALL, PanelStyle.QUIET, SwingConstants.RIGHT));
		}
		add(right, BorderLayout.EAST);

		setAlignmentX(LEFT_ALIGNMENT);
		inheritPopup(this);
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				setOpaque(true);
				repaint();
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				setOpaque(false);
				repaint();
			}
		});
	}

	private static void inheritPopup(JComponent parent)
	{
		for (Component c : parent.getComponents())
		{
			if (c instanceof JComponent)
			{
				((JComponent) c).setInheritsPopupMenu(true);
				inheritPopup((JComponent) c);
			}
		}
	}

	private static JLabel label(String text, Font font, Color color, int align)
	{
		JLabel l = new JLabel(text, align);
		l.setFont(font);
		l.setForeground(color);
		return l;
	}

	/** Rows are as tall as the item image and their padding, never stretched. */
	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}
}
