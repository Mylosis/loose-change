package com.loosechange;

import lombok.RequiredArgsConstructor;

/**
 * By boss, which boss an item several bosses drop goes under (Shared Drops).
 * Each item shows once, in the sidebar and the bank view alike. Saved by
 * name, so never rename a constant.
 */
@RequiredArgsConstructor
public enum SharedItems
{
	/** The boss with the most to sell, counting every item it drops. First, as it's the default. */
	BIGGEST_GROUP("Most Loot"),
	/** The boss most likely to have dropped it: its best drop rate, the first boss its hover names. */
	MOST_COMMON("Drop Rate");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
