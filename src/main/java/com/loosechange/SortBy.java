package com.loosechange;

import lombok.RequiredArgsConstructor;

/** The order of the list and the bank view (Sort By). Saved by name, so never rename a constant. */
@RequiredArgsConstructor
public enum SortBy
{
	/** What the stack sells for, highest first. */
	STACK_VALUE("Stack Value"),
	/** What one item is worth, highest first. */
	ITEM_VALUE("Value Per");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
