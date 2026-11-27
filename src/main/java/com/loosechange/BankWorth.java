package com.loosechange;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import lombok.Value;

/**
 * The whole bank by what it's worth (Whole bank mode): every stack with a GE
 * price, before tax, whatever drops it. Coins and platinum tokens count.
 * Items with no price (most untradeables) are left out. Pure, so it runs in
 * unit tests.
 */
final class BankWorth
{
	@Value
	static class Row
	{
		int itemId;
		String name;
		int quantity;
		/** One item's GE price, before tax. */
		long price;

		long value()
		{
			return price * quantity;
		}
	}

	@Value
	static class Result
	{
		/** In the Sort By order. */
		List<Row> rows;
		long totalValue;

		static final Result EMPTY = new Result(Collections.emptyList(), 0);
	}

	private static final Comparator<Row> BY_VALUE = Comparator
		.comparingLong(Row::value).reversed()
		.thenComparing(Row::getName);
	private static final Comparator<Row> BY_PRICE = Comparator
		.comparingLong(Row::getPrice).reversed()
		.thenComparing(Row::getName);

	private BankWorth()
	{
	}

	/**
	 * @param bank  item id to quantity, already canonical (unnoted, no placeholders)
	 * @param items item facts by id; null when unknown
	 */
	static Result compute(Map<Integer, Integer> bank, IntFunction<SellList.Item> items, SortBy sort)
	{
		List<Row> rows = new ArrayList<>();
		long total = 0;
		for (Map.Entry<Integer, Integer> e : bank.entrySet())
		{
			int quantity = e.getValue();
			SellList.Item item = quantity > 0 ? items.apply(e.getKey()) : null;
			if (item == null || item.getGePrice() <= 0)
			{
				continue;
			}
			Row row = new Row(e.getKey(), item.getName(), quantity, item.getGePrice());
			rows.add(row);
			total += row.value();
		}
		rows.sort(sort == SortBy.ITEM_VALUE ? BY_PRICE : BY_VALUE);
		return new Result(Collections.unmodifiableList(rows), total);
	}
}
