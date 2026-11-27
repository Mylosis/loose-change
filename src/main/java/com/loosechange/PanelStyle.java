package com.loosechange;

import java.awt.Color;
import java.awt.Font;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/**
 * The sidebar's look in one place:
 * Grand Exchange green for box titles, the grouping tabs' underline and
 * every gp value; dark greys for boxes and tiles; a
 * lighter grey fill for the selected half of a view switch.
 */
final class PanelStyle
{
	/** Box titles and the grouping tab's underline, the panel's only accent line. */
	static final Color ACCENT = ColorScheme.GRAND_EXCHANGE_PRICE;
	/** Gp values: the total, group totals and rows. */
	static final Color VALUE = ColorScheme.GRAND_EXCHANGE_PRICE;
	/** Labels under values, counts, second lines. */
	static final Color LABEL = ColorScheme.LIGHT_GRAY_COLOR;
	/** Quieter than labels: the price each, empty values, kept details. */
	static final Color QUIET = new Color(122, 122, 122);
	/** Boxes and tiles on the panel. */
	static final Color BOX = ColorScheme.DARKER_GRAY_COLOR;
	/** A row under the mouse, inside a box. */
	static final Color ROW_HOVER = new Color(38, 38, 38);
	/** The selected half of a view switch. */
	static final Color SELECTED = new Color(51, 51, 51);
	/** The button under the mouse. */
	static final Color BUTTON_HOVER = new Color(42, 42, 42);
	/** The hairline between rows in a box. */
	static final Color RULE = ColorScheme.DARK_GRAY_COLOR;

	static final Font TOTAL_FONT = FontManager.getRunescapeBoldFont().deriveFont(24f);
	static final Font TILE_FONT = FontManager.getRunescapeBoldFont().deriveFont(20f);
	static final Font TITLE_FONT = FontManager.getRunescapeBoldFont().deriveFont(18f);
	static final Font BOLD = FontManager.getRunescapeBoldFont();
	static final Font REGULAR = FontManager.getRunescapeFont();
	static final Font SMALL = FontManager.getRunescapeSmallFont();

	private PanelStyle()
	{
	}

	/** A group's title as shown, in Title Case like the rest of the panel:"Boss loot" reads "Boss Loot". */
	static String groupTitle(String title)
	{
		return SellList.BOSS_LOOT.equals(title) ? "Boss Loot" : title;
	}
}
