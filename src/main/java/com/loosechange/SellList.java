package com.loosechange;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import lombok.Builder;
import lombok.Value;

/**
 * Works out what in the bank could be sold: boss and raid drops that are
 * tradeable, worth at least the threshold after GE tax, and not kept.
 * Pure: item facts come in through {@link Item}, so it runs in unit tests.
 */
final class SellList
{
	/** What the plugin knows about an item (from ItemManager in game). */
	@Value
	static class Item
	{
		String name;
		boolean tradeable;
		/** RuneLite's GE price. */
		long gePrice;
		/** High Level Alchemy value. */
		int alchPrice;
	}

	@Value
	@Builder
	static class Settings
	{
		boolean includeRare;
		/** Supply groups left out (ticked under Hide Drops). */
		@Builder.Default
		Set<BossDrops.Category> hidden = Collections.emptySet();
		/** Stacks worth less than this (before tax) are left out. */
		long hideUnder;
		/** Items worth more than this each (before tax) are left out; 0 leaves none out. */
		long hideOver;
		/** Ironmen can't use the GE, so items are valued at high alch. */
		boolean ironman;
		@Builder.Default
		SortBy sort = SortBy.STACK_VALUE;
	}

	/** One bank stack that's up for sale or kept (Keep keeps the whole stack). */
	@Value
	static class Row
	{
		int itemId;
		String name;
		/** The whole stack in the bank. */
		int quantity;
		int sellQuantity;
		int keptQuantity;
		/** One item's worth: after GE tax, or high alch for ironmen. */
		long unitValue;
		/** The bosses that drop it, most common drop first. */
		List<String> sources;
		/** High alch beats selling on the GE after tax. */
		boolean alchBetter;
		/** Its Hide Drops group, or null for boss loot (gear, uniques, anything else). */
		BossDrops.Category category;

		long sellValue()
		{
			return unitValue * sellQuantity;
		}

		/** Selling it frees a bank slot (nothing of it is kept). */
		boolean freesSlot()
		{
			return keptQuantity == 0;
		}

		String topSource()
		{
			return sources.isEmpty() ? "" : sources.get(0);
		}
	}

	/** A titled group of sellable items: a boss and what it drops, or a type of item. */
	@Value
	static class Group
	{
		String title;
		List<Row> rows;
		long value;
	}

	/** The title of the type group for items in no Hide Drops group. */
	static final String BOSS_LOOT = "Boss loot";

	@Value
	static class Result
	{
		/** For sale, in the Sort By order. */
		List<Row> sellable;
		/** Every stack with something kept, in the Sort By order (by the whole stack's value). */
		List<Row> kept;
		long totalValue;
		int slotsFreed;
		boolean ironman;

		static final Result EMPTY = new Result(Collections.emptyList(), Collections.emptyList(), 0, 0, false);

		/**
		 * The sellable items in groups, items in the list's order, each item
		 * in one group, so the groups add up to {@link #getTotalValue()}. By
		 * type, its Hide Drops group (or boss loot); by boss, the boss that
		 * {@code shared} picks. Groups with the most to sell come first.
		 *
		 * @param by BOSS or TYPE
		 */
		List<Group> groups(GroupBy by, SharedItems shared)
		{
			Map<String, List<Row>> groups = new LinkedHashMap<>();
			for (Row row : sellable)
			{
				if (by == GroupBy.TYPE)
				{
					add(groups, row.getCategory() == null ? BOSS_LOOT : row.getCategory().toString(), row);
				}
				else if (shared == SharedItems.MOST_COMMON)
				{
					add(groups, row.topSource(), row);
				}
				else
				{
					for (String source : row.getSources())
					{
						add(groups, source, row);
					}
				}
			}
			List<Group> out = toGroups(groups);
			if (by == GroupBy.BOSS && shared == SharedItems.BIGGEST_GROUP)
			{
				out.sort(GROUPS_BY_VALUE);
				out = onePlaceEach(out);
			}
			out.sort(GROUPS_BY_VALUE);
			return out;
		}

		private static void add(Map<String, List<Row>> groups, String title, Row row)
		{
			groups.computeIfAbsent(title, k -> new ArrayList<>()).add(row);
		}
	}

	private static List<Group> toGroups(Map<String, List<Row>> groups)
	{
		List<Group> out = new ArrayList<>(groups.size());
		for (Map.Entry<String, List<Row>> e : groups.entrySet())
		{
			out.add(new Group(e.getKey(), e.getValue(), valueOf(e.getValue())));
		}
		return out;
	}

	private static long valueOf(List<Row> rows)
	{
		long value = 0;
		for (Row row : rows)
		{
			value += row.sellValue();
		}
		return value;
	}

	/**
	 * Each item under the first group that lists it (biggest first); groups
	 * left empty are dropped, the rest valued by what's left under them.
	 */
	static List<Group> onePlaceEach(List<Group> groups)
	{
		Set<Integer> placed = new HashSet<>();
		List<Group> out = new ArrayList<>();
		for (Group group : groups)
		{
			List<Row> rows = new ArrayList<>();
			for (Row row : group.getRows())
			{
				if (placed.add(row.getItemId()))
				{
					rows.add(row);
				}
			}
			if (!rows.isEmpty())
			{
				out.add(new Group(group.getTitle(), rows, valueOf(rows)));
			}
		}
		return out;
	}

	private static final Comparator<Row> BY_SELL_VALUE = Comparator
		.comparingLong(Row::sellValue).reversed()
		.thenComparing(Row::getName);
	private static final Comparator<Row> BY_STACK_VALUE = Comparator
		.comparingLong((Row r) -> r.getUnitValue() * r.getQuantity()).reversed()
		.thenComparing(Row::getName);
	private static final Comparator<Row> BY_UNIT_VALUE = Comparator
		.comparingLong(Row::getUnitValue).reversed()
		.thenComparing(Row::getName);
	/** Groups with the most to sell first. */
	private static final Comparator<Group> GROUPS_BY_VALUE = Comparator
		.comparingLong(Group::getValue).reversed()
		.thenComparing(Group::getTitle);

	private static Comparator<Row> sellOrder(SortBy sort)
	{
		return sort == SortBy.ITEM_VALUE ? BY_UNIT_VALUE : BY_SELL_VALUE;
	}

	private static Comparator<Row> keptOrder(SortBy sort)
	{
		return sort == SortBy.ITEM_VALUE ? BY_UNIT_VALUE : BY_STACK_VALUE;
	}

	private SellList()
	{
	}

	/**
	 * @param bank  item id to quantity, already canonical (unnoted, no placeholders)
	 * @param items item facts by id; null when unknown
	 */
	static Result compute(Map<Integer, Integer> bank, BossDrops drops, IntFunction<Item> items, KeepList keep, Settings settings)
	{
		List<Row> sellable = new ArrayList<>();
		List<Row> kept = new ArrayList<>();
		long total = 0;
		int slots = 0;

		for (Map.Entry<Integer, Integer> e : bank.entrySet())
		{
			int id = e.getKey();
			int quantity = e.getValue();
			if (quantity <= 0)
			{
				continue;
			}
			List<BossDrops.Source> sources = drops.sourcesOf(id, settings.isIncludeRare());
			if (sources.isEmpty() || settings.getHidden().contains(drops.categoryOf(id)))
			{
				continue;
			}
			Item item = items.apply(id);
			if (item == null || !item.isTradeable())
			{
				continue;
			}

			long geValue = GeTax.afterTax(id, item.getGePrice());
			long unit = settings.isIronman() ? item.getAlchPrice() : geValue;
			if (unit <= 0)
			{
				continue;
			}

			int keptQuantity = keep.keptOf(id, quantity);
			List<String> names = new ArrayList<>(sources.size());
			for (BossDrops.Source s : sources)
			{
				names.add(s.getName());
			}
			Row row = new Row(id, item.getName(), quantity, quantity - keptQuantity, keptQuantity, unit,
				Collections.unmodifiableList(names), !settings.isIronman() && item.getAlchPrice() > geValue, drops.categoryOf(id));

			if (keptQuantity > 0)
			{
				kept.add(row);
			}
			// The filters go by what players see the item worth: GE price before tax (high alch for ironmen).
			long price = settings.isIronman() ? item.getAlchPrice() : item.getGePrice();
			boolean tooValuable = settings.getHideOver() > 0 && price > settings.getHideOver();
			boolean tooSmall = price * row.getSellQuantity() < settings.getHideUnder();
			if (row.getSellQuantity() > 0 && !tooSmall && !tooValuable)
			{
				sellable.add(row);
				total += row.sellValue();
				if (row.freesSlot())
				{
					slots++;
				}
			}
		}

		sellable.sort(sellOrder(settings.getSort()));
		kept.sort(keptOrder(settings.getSort()));
		return new Result(Collections.unmodifiableList(sellable), Collections.unmodifiableList(kept), total, slots, settings.isIronman());
	}
}
