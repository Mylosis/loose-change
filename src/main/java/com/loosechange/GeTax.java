package com.loosechange;

import java.util.Set;
import net.runelite.api.gameval.ItemID;

/**
 * The Grand Exchange's 2% tax on sales: rounded down, at most 5m per item,
 * nothing on items under 50 gp, and a short list of exempt items
 * (oldschool.runescape.wiki/w/Grand_Exchange#Convenience_fee).
 */
final class GeTax
{
	static final int MIN_TAXED_PRICE = 50;
	static final long MAX_TAX = 5_000_000;

	/** Items the GE doesn't tax (the wiki's list, checked 26 Nov 2026). */
	static final Set<Integer> EXEMPT = Set.of(
		ItemID.OSRS_BOND,
		// Energy potion, every dose
		ItemID._4DOSE1ENERGY, ItemID._3DOSE1ENERGY, ItemID._2DOSE1ENERGY, ItemID._1DOSE1ENERGY,
		// Low level combat supplies
		ItemID.BRONZE_ARROW, ItemID.BRONZE_DART, ItemID.IRON_ARROW, ItemID.IRON_DART,
		ItemID.MINDRUNE, ItemID.STEEL_ARROW, ItemID.STEEL_DART,
		// Low level food
		ItemID.BASS, ItemID.BREAD, ItemID.CAKE, ItemID.COOKED_CHICKEN, ItemID.COOKED_MEAT,
		ItemID.HERRING, ItemID.LOBSTER, ItemID.MACKEREL, ItemID.MEAT_PIE, ItemID.PIKE,
		ItemID.SALMON, ItemID.SHRIMP, ItemID.TUNA,
		// Teleports
		ItemID.POH_TABLET_ARDOUGNETELEPORT, ItemID.POH_TABLET_CAMELOTTELEPORT,
		ItemID.POH_TABLET_FORTISTELEPORT, ItemID.POH_TABLET_FALADORTELEPORT,
		ItemID.NECKLACE_OF_MINIGAMES_8, ItemID.POH_TABLET_KOURENDTELEPORT,
		ItemID.POH_TABLET_LUMBRIDGETELEPORT, ItemID.RING_OF_DUELING_8,
		ItemID.POH_TABLET_TELEPORTTOHOUSE, ItemID.POH_TABLET_VARROCKTELEPORT,
		// Tools
		ItemID.CHISEL, ItemID.GARDENING_TROWEL, ItemID.GLASSBLOWINGPIPE, ItemID.HAMMER,
		ItemID.NEEDLE, ItemID.PESTLE_AND_MORTAR, ItemID.RAKE, ItemID.POH_SAW,
		ItemID.SECATEURS, ItemID.DIBBER, ItemID.SHEARS, ItemID.SPADE, ItemID.WATERING_CAN_0
	);

	private GeTax()
	{
	}

	/** Tax on selling one item at {@code price}. */
	static long tax(int itemId, long price)
	{
		if (price < MIN_TAXED_PRICE || EXEMPT.contains(itemId))
		{
			return 0;
		}
		return Math.min(price * 2 / 100, MAX_TAX);
	}

	/** What one item brings in after tax. */
	static long afterTax(int itemId, long price)
	{
		return price - tax(itemId, price);
	}
}
