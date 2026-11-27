package com.loosechange;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;

/**
 * The sidebar search's matching, shared
 * by the sidebar and, with Search Bank View on, the bank view. A query is
 * trimmed and lower-cased ({@link #normalize}); "" matches all. Pure, so it's
 * unit tested.
 */
final class Search
{
	private Search()
	{
	}

	static String normalize(String text)
	{
		return text == null ? "" : KeepList.key(text);
	}

	/**
	 * Whether an item matches: its name, or the boss it's listed under,
	 * contains the query in any case. Only that one boss, the one the player
	 * sees: Rune kiteshield came up for "dragon" through King Black Dragon,
	 * one of 26 bosses that drop it, while its line said Fortis Colosseum. A
	 * {@code *} works as in Keep Items, on the name, so what's listed is what
	 * Keep would keep.
	 *
	 * @param boss the boss it's listed under ("" or null for none)
	 */
	static boolean matches(String query, String name, @Nullable String boss)
	{
		if (query.isEmpty())
		{
			return true;
		}
		String key = KeepList.key(name);
		if (KeepList.isWildcard(query))
		{
			return KeepList.wildcard(query).matcher(key).matches();
		}
		return key.contains(query) || boss != null && KeepList.key(boss).contains(query);
	}

	/**
	 * The boss each row is listed under: its boss line, or with Group By Boss
	 * its box. They differ only when Shared Drops is Most Loot, which can put
	 * a shared drop under a boss other than its likeliest; the box title is
	 * then the only boss shown, so a search for it finds the whole box.
	 */
	static Function<SellList.Row, String> listedBoss(SellList.Result r, GroupBy by, SharedItems shared)
	{
		if (by != GroupBy.BOSS || shared != SharedItems.BIGGEST_GROUP)
		{
			return SellList.Row::topSource;
		}
		Map<Integer, String> boss = new HashMap<>();
		for (SellList.Group g : r.groups(by, shared))
		{
			for (SellList.Row row : g.getRows())
			{
				boss.put(row.getItemId(), g.getTitle());
			}
		}
		// Kept rows aren't grouped: their boss line.
		return row -> boss.getOrDefault(row.getItemId(), row.topSource());
	}

	/** The rows the query matches, in their order; the same list when it's "". */
	static List<SellList.Row> rows(String query, List<SellList.Row> rows, Function<SellList.Row, String> bossOf)
	{
		if (query.isEmpty())
		{
			return rows;
		}
		List<SellList.Row> out = new ArrayList<>();
		for (SellList.Row row : rows)
		{
			if (matches(query, row.getName(), bossOf.apply(row)))
			{
				out.add(row);
			}
		}
		return out;
	}

	/** {@link #rows(String, List, Function)} with each row's boss line. */
	static List<SellList.Row> rows(String query, List<SellList.Row> rows)
	{
		return rows(query, rows, SellList.Row::topSource);
	}

	/** The sell list cut to the matches, for sale and kept. Its totals stay the whole list's. */
	static SellList.Result filter(String query, SellList.Result r, Function<SellList.Row, String> bossOf)
	{
		if (query.isEmpty())
		{
			return r;
		}
		return new SellList.Result(rows(query, r.getSellable(), bossOf), rows(query, r.getKept(), bossOf), r.getTotalValue(),
			r.getSlotsFreed(), r.isIronman());
	}

	/** {@link #filter(String, SellList.Result, Function)} with each row's boss line. */
	static SellList.Result filter(String query, SellList.Result r)
	{
		return filter(query, r, SellList.Row::topSource);
	}

	/**
	 * The whole bank cut to the matches. A stack's boss comes from the drop
	 * list ({@code drops}, for sale or kept); anything else matches by name.
	 */
	static BankWorth.Result filter(String query, BankWorth.Result w, SellList.Result drops)
	{
		if (query.isEmpty())
		{
			return w;
		}
		Map<Integer, SellList.Row> byId = byId(drops);
		List<BankWorth.Row> out = new ArrayList<>();
		for (BankWorth.Row row : w.getRows())
		{
			SellList.Row drop = byId.get(row.getItemId());
			if (matches(query, row.getName(), drop == null ? null : drop.topSource()))
			{
				out.add(row);
			}
		}
		return new BankWorth.Result(out, w.getTotalValue());
	}

	/** Every drop list row by item id, for sale or kept (an item is never both). */
	static Map<Integer, SellList.Row> byId(SellList.Result drops)
	{
		Map<Integer, SellList.Row> byId = new HashMap<>();
		for (SellList.Row row : drops.getKept())
		{
			byId.put(row.getItemId(), row);
		}
		for (SellList.Row row : drops.getSellable())
		{
			byId.put(row.getItemId(), row);
		}
		return byId;
	}
}
