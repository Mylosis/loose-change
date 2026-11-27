package com.loosechange;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

/**
 * The sidebar's two top tiles, the total and Show in Bank, side by side,
 * 4 px apart, widths 1.3 : 1 whatever they hold, both as tall as the taller.
 */
final class TileLayout implements LayoutManager
{
	private static final int GAP = 4;
	private static final double LEFT = 1.3 / 2.3;

	@Override
	public void layoutContainer(Container parent)
	{
		Insets in = parent.getInsets();
		int w = parent.getWidth() - in.left - in.right - GAP;
		int h = parent.getHeight() - in.top - in.bottom;
		int left = (int) Math.round(w * LEFT);
		Component[] c = parent.getComponents();
		c[0].setBounds(in.left, in.top, left, h);
		c[1].setBounds(in.left + left + GAP, in.top, w - left, h);
	}

	@Override
	public Dimension preferredLayoutSize(Container parent)
	{
		Insets in = parent.getInsets();
		int w = GAP;
		int h = 0;
		for (Component c : parent.getComponents())
		{
			Dimension d = c.getPreferredSize();
			w += d.width;
			h = Math.max(h, d.height);
		}
		return new Dimension(w + in.left + in.right, h + in.top + in.bottom);
	}

	@Override
	public Dimension minimumLayoutSize(Container parent)
	{
		return preferredLayoutSize(parent);
	}

	@Override
	public void addLayoutComponent(String name, Component comp)
	{
	}

	@Override
	public void removeLayoutComponent(Component comp)
	{
	}
}
