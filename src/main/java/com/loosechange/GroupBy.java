package com.loosechange;

import lombok.RequiredArgsConstructor;

/**
 * How the list is split into titled groups: the Group By setting and the
 * sidebar's Default / By boss / By type buttons. Saved by name, so never rename
 * a constant.
 */
@RequiredArgsConstructor
public enum GroupBy
{
	/** One list. */
	NONE("None"),
	/** A group for each boss that drops the items. */
	BOSS("Boss"),
	/** A group for each Hide Drops group, and one for boss loot. */
	TYPE("Type");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
