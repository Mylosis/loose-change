package com.loosechange;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;

/**
 * A titled box whose title folds it away: an arrow, the title in the box's colour and something at the title's
 * right (a total or a count). The fold is saved through {@link PanelFolds}.
 */
final class FoldingBox extends JPanel
{
	private static final Font ARROW_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

	private final String id;
	private final PanelFolds folds;
	private final JLabel arrow = new JLabel();
	private final JPanel body = new JPanel(new DynamicGridLayout(0, 1, 0, 0));

	/**
	 * @param right the title bar's right side, or null
	 */
	FoldingBox(String id, String title, Color titleColor, JComponent right, PanelFolds folds)
	{
		this.id = id;
		this.folds = folds;
		setLayout(new BorderLayout(0, 6));
		setBackground(PanelStyle.BOX);
		setBorder(new EmptyBorder(8, 8, 8, 8));

		JPanel bar = new JPanel(new BorderLayout(5, 0));
		bar.setOpaque(false);
		bar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		bar.setToolTipText("Click to fold or unfold");
		arrow.setFont(ARROW_FONT);
		arrow.setForeground(PanelStyle.LABEL);
		JLabel name = new JLabel(title);
		name.setFont(PanelStyle.TITLE_FONT);
		name.setForeground(titleColor);
		// Long names end in "..." rather than pushing the total out.
		name.setMinimumSize(new Dimension(0, 0));
		bar.add(arrow, BorderLayout.WEST);
		bar.add(name, BorderLayout.CENTER);
		if (right != null)
		{
			bar.add(right, BorderLayout.EAST);
		}
		MouseAdapter fold = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					folds.toggle(FoldingBox.this.id);
					updateFold();
				}
			}
		};
		bar.addMouseListener(fold);
		// A total with its own hover text takes the mouse over it, so it folds the box too.
		if (right != null)
		{
			right.addMouseListener(fold);
			right.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		body.setOpaque(false);
		add(bar, BorderLayout.NORTH);
		add(body, BorderLayout.CENTER);
		updateFold();
	}

	/** Adds a line to the box's body. */
	void addContent(JComponent c)
	{
		body.add(c);
	}

	private void updateFold()
	{
		boolean open = folds.isOpen(id);
		arrow.setText(open ? "▼" : "▶");
		body.setVisible(open);
		revalidate();
		repaint();
	}
}
