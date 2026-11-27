package com.loosechange;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.Value;

/**
 * The bank view's slot order, as a Bank Tags layout: item ids by slot, -1
 * for an empty slot. Items for sale come first, in the Sort By order. By
 * boss or by type, each group gets a titled row and its items below. Kept
 * items follow under a "Keep" title. A title takes one empty row; the plugin
 * draws its text.
 *
 * Each item takes one slot: a bank item can only be drawn once, and Bank
 * Tags shows any repeat as a faded placeholder. So by boss, an item goes
 * under the one boss Shared Drops picks (as in the sidebar), and a part-kept
 * stack stays with the items for sale rather than showing again under Kept.
 */
final class BankLayout
{
	/** Items per bank row. */
	static final int ROW = 8;

	/** A title row's {@link Header#getValue()} when it has no total (Kept). */
	static final long NO_VALUE = -1;

	/** A titled empty row: where it starts (slot index), its title, and the group's total or {@link #NO_VALUE}. */
	@Value
	static class Header
	{
		int slot;
		String text;
		long value;
	}

	@Value
	static class Plan
	{
		int[] slots;
		List<Header> headers;
	}

	private BankLayout()
	{
	}

	/**
	 * @param maxSlots the bank's item slots; Bank Tags fails on a longer
	 *                 layout. Groups fall back to the plain list when they
	 *                 don't fit, and anything still past the end is cut.
	 */
	static Plan build(SellList.Result result, GroupBy by, SharedItems shared, int maxSlots)
	{
		boolean grouped = by != GroupBy.NONE;
		Plan plan = grouped ? grouped(result, by, shared) : list(result);
		if (grouped && plan.getSlots().length > maxSlots)
		{
			plan = list(result);
		}
		return plan.getSlots().length > maxSlots ? cut(plan, maxSlots) : plan;
	}

	/** Whole bank mode: every priced stack in one list, no titles, cut at the bank's item slots. */
	static Plan whole(BankWorth.Result worth, int maxSlots)
	{
		List<Integer> slots = new ArrayList<>();
		for (BankWorth.Row row : worth.getRows())
		{
			slots.add(row.getItemId());
		}
		while (slots.size() % ROW != 0)
		{
			slots.add(-1);
		}
		Plan plan = plan(slots, new ArrayList<>());
		return plan.getSlots().length > maxSlots ? cut(plan, maxSlots) : plan;
	}

	private static Plan list(SellList.Result result)
	{
		List<Integer> slots = new ArrayList<>();
		List<Header> headers = new ArrayList<>();
		addRows(slots, result.getSellable());
		addKept(slots, headers, result);
		return plan(slots, headers);
	}

	private static Plan grouped(SellList.Result result, GroupBy by, SharedItems shared)
	{
		List<Integer> slots = new ArrayList<>();
		List<Header> headers = new ArrayList<>();
		for (SellList.Group group : result.groups(by, shared))
		{
			header(slots, headers, PanelStyle.groupTitle(group.getTitle()), group.getValue());
			addRows(slots, group.getRows());
		}
		addKept(slots, headers, result);
		return plan(slots, headers);
	}

	/** Fully kept stacks; part-kept ones are already listed for sale. */
	private static void addKept(List<Integer> slots, List<Header> headers, SellList.Result result)
	{
		Set<Integer> listed = new HashSet<>();
		for (SellList.Row row : result.getSellable())
		{
			listed.add(row.getItemId());
		}
		List<SellList.Row> kept = new ArrayList<>();
		for (SellList.Row row : result.getKept())
		{
			if (!listed.contains(row.getItemId()))
			{
				kept.add(row);
			}
		}
		if (!kept.isEmpty())
		{
			header(slots, headers, "Keep (" + kept.size() + ")", NO_VALUE);
			addRows(slots, kept);
		}
	}

	/** The first {@code max} slots, and the titles whose rows are still in them. */
	private static Plan cut(Plan plan, int max)
	{
		int[] slots = new int[Math.max(0, max)];
		System.arraycopy(plan.getSlots(), 0, slots, 0, slots.length);
		List<Header> headers = new ArrayList<>();
		for (Header h : plan.getHeaders())
		{
			if (h.getSlot() + ROW <= slots.length)
			{
				headers.add(h);
			}
		}
		return new Plan(slots, Collections.unmodifiableList(headers));
	}

	private static Plan plan(List<Integer> slots, List<Header> headers)
	{
		int[] layout = new int[slots.size()];
		for (int i = 0; i < layout.length; i++)
		{
			layout[i] = slots.get(i);
		}
		return new Plan(layout, Collections.unmodifiableList(headers));
	}

	/** One empty row whose slot the title is drawn over. */
	private static void header(List<Integer> slots, List<Header> headers, String text, long value)
	{
		headers.add(new Header(slots.size(), text, value));
		for (int i = 0; i < ROW; i++)
		{
			slots.add(-1);
		}
	}

	/** The items from {@code rows}, then empty slots to the end of the row. */
	private static void addRows(List<Integer> slots, List<SellList.Row> rows)
	{
		for (SellList.Row row : rows)
		{
			slots.add(row.getItemId());
		}
		while (slots.size() % ROW != 0)
		{
			slots.add(-1);
		}
	}
}
