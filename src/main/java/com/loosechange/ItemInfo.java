package com.loosechange;

import java.util.ArrayList;
import java.util.List;

/** The lines shown when hovering an item, in the bank view and the sidebar. */
final class ItemInfo
{
	/** Bosses named before "and N more". */
	static final int MAX_SOURCES = 4;

	private ItemInfo()
	{
	}

	static List<String> lines(SellList.Row row, boolean ironman, boolean showAlch)
	{
		List<String> lines = new ArrayList<>(5);
		lines.add(row.getName());
		lines.add("Sell " + Gp.exact(row.getSellQuantity()) + ": " + Gp.format(row.sellValue())
			+ (ironman ? " high alch" : " after tax")
			+ " (" + Gp.exact(row.getUnitValue()) + " each)");
		if (row.getKeptQuantity() > 0)
		{
			lines.add("Keeping " + Gp.exact(row.getKeptQuantity()));
		}
		if (showAlch && row.isAlchBetter())
		{
			lines.add("Worth more alched than sold");
		}
		lines.add("Dropped by " + sources(row.getSources()));
		return lines;
	}

	/**
	 * Whole bank mode: what the stack is worth before tax, and who drops it
	 * when it's also on the sellable list ({@code sellable} may be null).
	 */
	static List<String> worthLines(BankWorth.Row row, SellList.Row sellable)
	{
		List<String> lines = new ArrayList<>(3);
		lines.add(row.getName());
		lines.add(Gp.exact(row.getQuantity()) + " worth " + Gp.format(row.value())
			+ " (" + Gp.exact(row.getPrice()) + " each)");
		if (sellable != null)
		{
			lines.add("Dropped by " + sources(sellable.getSources()));
		}
		return lines;
	}

	/** "Vorkath, Zulrah and Duke Sucellus", or the first few "and 3 more". */
	static String sources(List<String> sources)
	{
		if (sources.isEmpty())
		{
			return "";
		}
		if (sources.size() == 1)
		{
			return sources.get(0);
		}
		if (sources.size() <= MAX_SOURCES)
		{
			return String.join(", ", sources.subList(0, sources.size() - 1)) + " and " + sources.get(sources.size() - 1);
		}
		return String.join(", ", sources.subList(0, MAX_SOURCES)) + " and " + (sources.size() - MAX_SOURCES) + " more";
	}
}
