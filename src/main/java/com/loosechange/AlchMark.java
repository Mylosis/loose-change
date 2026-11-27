package com.loosechange;

import lombok.RequiredArgsConstructor;

/** How items worth more alched than sold are marked (Alch Tag). */
@RequiredArgsConstructor
public enum AlchMark
{
	OFF("Off"),
	ICON("Icon"),
	LABEL("Text");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
