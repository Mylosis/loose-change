package com.loosechange;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.annotation.Nullable;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * The Show in Bank tile: a box that lightens under the mouse, its icon
 * centred above a small label. The tooltip and the mouse handling are the
 * tile's alone: a Swing label with a tooltip of its own takes every mouse
 * event over it, so the click and the hover never reached the tile (the Show
 * in Bank that "did nothing"). Swing thread.
 */
final class FlatButton extends JPanel
{
	private final JLabel label = new JLabel("", SwingConstants.CENTER);

	FlatButton(Runnable onClick)
	{
		super(new BorderLayout());
		setBackground(PanelStyle.BOX);
		setBorder(new EmptyBorder(6, 4, 6, 4));
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		label.setFont(PanelStyle.SMALL);
		label.setHorizontalTextPosition(SwingConstants.CENTER);
		label.setVerticalTextPosition(SwingConstants.BOTTOM);
		label.setIconTextGap(4);
		add(label, BorderLayout.CENTER);
		addMouseListener(new MouseAdapter()
		{
			// On press, as a click is lost if the mouse moves between press and release.
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					onClick.run();
				}
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				setBackground(PanelStyle.BUTTON_HOVER);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				setBackground(PanelStyle.BOX);
			}
		});
	}

	/** Sets what the tile says, its colour, icon and hover text. */
	void show(String text, Color color, @Nullable BufferedImage icon, String tip)
	{
		label.setText(text);
		label.setForeground(color);
		label.setIcon(icon == null ? null : new ImageIcon(icon));
		setToolTipText(tip);
	}
}
