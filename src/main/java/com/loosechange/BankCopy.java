package com.loosechange;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;

/**
 * The last bank seen, kept per account so the sidebar works with the bank
 * closed and after a restart: the whole bank, since Entire Bank lists every
 * stack. Saved as "id:quantity" pairs.
 */
final class BankCopy
{
	private BankCopy()
	{
	}

	/**
	 * Merges a bank's stacks under their canonical ids (unnoted), and drops
	 * empty slots and placeholders. A placeholder is told by its item
	 * definition, not its quantity: the bank can report one with a quantity,
	 * which would list an item the player doesn't have.
	 */
	static Map<Integer, Integer> canonical(int[] ids, int[] quantities, IntUnaryOperator canonicalize, IntPredicate isPlaceholder)
	{
		Map<Integer, Integer> bank = new LinkedHashMap<>();
		for (int i = 0; i < ids.length; i++)
		{
			if (ids[i] <= 0 || quantities[i] <= 0)
			{
				continue;
			}
			if (isPlaceholder.test(ids[i]))
			{
				continue;
			}
			bank.merge(canonicalize.applyAsInt(ids[i]), quantities[i], BankCopy::addCapped);
		}
		return bank;
	}

	private static int addCapped(int a, int b)
	{
		long sum = (long) a + b;
		return sum > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sum;
	}

	static String encode(Map<Integer, Integer> bank)
	{
		StringBuilder sb = new StringBuilder(bank.size() * 10);
		for (Map.Entry<Integer, Integer> e : bank.entrySet())
		{
			if (sb.length() > 0)
			{
				sb.append(',');
			}
			sb.append(e.getKey()).append(':').append(e.getValue());
		}
		return sb.toString();
	}

	/** Null when nothing was saved. Bad entries are skipped. */
	static Map<Integer, Integer> decode(String saved)
	{
		if (saved == null || saved.isEmpty())
		{
			return null;
		}
		Map<Integer, Integer> bank = new LinkedHashMap<>();
		for (String entry : saved.split(","))
		{
			int colon = entry.indexOf(':');
			if (colon <= 0)
			{
				continue;
			}
			try
			{
				int id = Integer.parseInt(entry.substring(0, colon));
				int quantity = Integer.parseInt(entry.substring(colon + 1));
				if (quantity > 0)
				{
					bank.put(id, quantity);
				}
			}
			catch (NumberFormatException ignored)
			{
				// skip it
			}
		}
		return bank;
	}
}
