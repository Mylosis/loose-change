package com.loosechange;

import java.util.Locale;

/**
 * Gp amounts as RuneLite shows them: in full up to 10,000
 * (6,204), then 37.2K, 387K, 1.0M, 4.8M, 48.5M. Billions keep four figures
 * (2.147B, 21.47B, 214.7B), so an Entire Bank total never reads "2B" for
 * anything from 2 to 2.1 billion.
 */
final class Gp
{
	private Gp()
	{
	}

	static String format(long gp)
	{
		long abs = Math.abs(gp);
		if (abs < 10_000)
		{
			return exact(gp);
		}
		if (abs < 1_000_000)
		{
			return withSuffix(gp, 1_000, "K");
		}
		if (abs < 1_000_000_000)
		{
			return withSuffix(gp, 1_000_000, "M");
		}
		return billions(gp);
	}

	/** Four figures, cut rather than rounded, zeros kept: 2.000B, 2.147B, 21.47B, 214.7B, 2147B. */
	private static String billions(long gp)
	{
		long abs = Math.abs(gp);
		int decimals = abs < 10_000_000_000L ? 3 : abs < 100_000_000_000L ? 2 : abs < 1_000_000_000_000L ? 1 : 0;
		long scale = 1;
		for (int i = 0; i < decimals; i++)
		{
			scale *= 10;
		}
		long parts = abs / (1_000_000_000L / scale);
		String sign = gp < 0 ? "-" : "";
		if (decimals == 0)
		{
			return sign + parts + "B";
		}
		String fraction = String.format(Locale.ROOT, "%0" + decimals + "d", parts % scale);
		return sign + (parts / scale) + "." + fraction + "B";
	}

	/**
	 * One decimal below 100 of the unit (4.8M), none above (387K), cut rather
	 * than rounded. Always two figures at least: 1.0M, not "1M", which read as
	 * anything up to 1.9M; a ".0" from 10 up goes (37K).
	 */
	private static String withSuffix(long gp, long unit, String suffix)
	{
		long tenths = gp * 10 / unit;
		if (Math.abs(tenths) >= 1_000 || tenths % 10 == 0 && Math.abs(tenths) >= 100)
		{
			return (tenths / 10) + suffix;
		}
		return (tenths / 10) + "." + Math.abs(tenths % 10) + suffix;
	}

	/** A whole number with thousands separators: 1,580,000. */
	static String exact(long n)
	{
		return String.format(Locale.ROOT, "%,d", n);
	}
}
