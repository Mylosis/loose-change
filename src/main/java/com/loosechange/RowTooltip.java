package com.loosechange;

import java.awt.Color;
import java.util.List;

/**
 * A sidebar row's hover: the name, then label and value lines that line
 * up, then the bosses that drop it, one a line. A Swing HTML table. The bank
 * view keeps the game tooltip's plain lines ({@link ItemInfo}).
 */
final class RowTooltip
{
	private static final String WHITE = "#ffffff";
	private static final String ALCH = hex(ViewOverlay.ALCH_COLOR);

	private RowTooltip()
	{
	}

	/** A row for sale (or part kept). */
	static String forSale(SellList.Row row, boolean ironman, boolean showAlch)
	{
		StringBuilder sb = start(row.getName());
		line(sb, "Sell", Gp.exact(row.getSellQuantity()) + " × " + Gp.exact(row.getUnitValue()), null);
		line(sb, ironman ? "High Alch" : "After GE Tax", Gp.format(row.sellValue()), hex(PanelStyle.VALUE));
		if (row.getKeptQuantity() > 0)
		{
			line(sb, "Keeping", Gp.exact(row.getKeptQuantity()), null);
		}
		if (showAlch && row.isAlchBetter())
		{
			whole(sb, "Worth more alched than sold", ALCH);
		}
		droppers(sb, row.getSources());
		return end(sb);
	}

	/** A row in the Keep list. */
	static String kept(SellList.Row row)
	{
		StringBuilder sb = start(row.getName());
		line(sb, "Keeping", Gp.exact(row.getKeptQuantity()), null);
		line(sb, "Worth", Gp.format(row.getUnitValue() * row.getKeptQuantity()), null);
		whole(sb, "In Keep Items (settings). Right-click:", hex(PanelStyle.QUIET));
		whole(sb, "Sell Anyway to list it again", hex(PanelStyle.QUIET));
		return end(sb);
	}

	/** An Entire Bank row: the stack at GE prices before tax, and who drops it when it's a sellable drop. */
	static String worth(BankWorth.Row row, SellList.Row sellable)
	{
		StringBuilder sb = start(row.getName());
		line(sb, "Stack", Gp.exact(row.getQuantity()) + " × " + Gp.exact(row.getPrice()), null);
		line(sb, "GE Value", Gp.format(row.value()), hex(PanelStyle.VALUE));
		if (sellable != null)
		{
			droppers(sb, sellable.getSources());
		}
		return end(sb);
	}

	private static StringBuilder start(String name)
	{
		StringBuilder sb = new StringBuilder("<html><table cellpadding=0 cellspacing=0>");
		whole(sb, name, WHITE);
		return sb;
	}

	private static String end(StringBuilder sb)
	{
		return sb.append("</table></html>").toString();
	}

	private static void droppers(StringBuilder sb, List<String> sources)
	{
		if (sources.isEmpty())
		{
			return;
		}
		sb.append("<tr><td colspan=3 style='padding-top:3px'><font color='").append(hex(PanelStyle.QUIET))
			.append("'>Dropped by</font></td></tr>");
		int shown = Math.min(sources.size(), ItemInfo.MAX_SOURCES);
		for (int i = 0; i < shown; i++)
		{
			whole(sb, sources.get(i), null);
		}
		if (sources.size() > shown)
		{
			whole(sb, "and " + (sources.size() - shown) + " more", hex(PanelStyle.QUIET));
		}
	}

	/** A label on the left and its value on the right. */
	private static void line(StringBuilder sb, String label, String value, String valueColor)
	{
		sb.append("<tr><td><font color='").append(hex(PanelStyle.LABEL)).append("'>").append(escape(label))
			.append("</font></td><td width=10></td><td align=right>");
		color(sb, value, valueColor);
		sb.append("</td></tr>");
	}

	/** A line across both columns. */
	private static void whole(StringBuilder sb, String text, String color)
	{
		sb.append("<tr><td colspan=3>");
		color(sb, text, color);
		sb.append("</td></tr>");
	}

	private static void color(StringBuilder sb, String text, String color)
	{
		if (color == null)
		{
			sb.append(escape(text));
		}
		else
		{
			sb.append("<font color='").append(color).append("'>").append(escape(text)).append("</font>");
		}
	}

	static String hex(Color c)
	{
		return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
	}

	static String escape(String s)
	{
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}
}
