package com.loosechange;

import lombok.RequiredArgsConstructor;

/**
 * What the sidebar and the bank view list: the sidebar's Sellable / Entire
 * Bank tabs and the Show setting. Saved by name, so never rename a constant
 * (Entire Bank is WHOLE_BANK, its earlier name).
 */
@RequiredArgsConstructor
public enum ListMode
{
	/** Boss drops you could sell, after GE tax. */
	SELLABLE("Sellable"),
	/** Every stack in the bank by its GE value, before tax. */
	WHOLE_BANK("Entire Bank");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
