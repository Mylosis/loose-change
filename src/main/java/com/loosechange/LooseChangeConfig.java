package com.loosechange;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Units;

/**
 * The settings page, in four sections that all start open: General (the
 * plugin-wide switches), Layout, Filters (what to leave out), and Hide Drops
 * last, where a tick leaves a kind of drop out. Names are Title Case; tooltips say what a setting does in the fewest
 * words, sentence case, no full stop, and narrower than the sidebar: RuneLite
 * shows "Name:" and the tooltip on one line that never wraps, so each stays
 * under about 260 px in the game font (the longest, Bank Button, is 271).
 * Child rows are indented with four spaces. Keys never change, as that
 * would reset players' settings; names, positions and sections can.
 */
@ConfigGroup(Names.CONFIG_GROUP)
public interface LooseChangeConfig extends Config
{
	@ConfigSection(
		name = "General",
		description = "The plugin-wide switches",
		position = 0
	)
	String general = "general";

	@ConfigItem(
		keyName = Names.KEY_LIST_MODE,
		name = "Show",
		description = "Boss drops to sell, or your entire bank",
		section = general,
		position = 1
	)
	default ListMode listMode()
	{
		return ListMode.SELLABLE;
	}

	@ConfigItem(
		keyName = "bankButton",
		name = "Bank Button",
		description = "A button on the bank that shows the list there",
		section = general,
		position = 2
	)
	default boolean bankButton()
	{
		return true;
	}

	@ConfigItem(
		keyName = Names.KEY_REMEMBER_BANK_VIEW,
		name = "Remember Bank View",
		description = "Reopen the view if the bank closed on it",
		section = general,
		position = 3
	)
	default boolean rememberBankView()
	{
		return true;
	}

	@ConfigItem(
		keyName = "searchBankView",
		name = "Search Bank View",
		description = "The sidebar search filters the bank view too",
		section = general,
		position = 4
	)
	default boolean searchBankView()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hidePlaceholders",
		name = "Hide Placeholders",
		description = "Blank out placeholders in the bank view",
		section = general,
		position = 5
	)
	default boolean hidePlaceholders()
	{
		return true;
	}

	@ConfigSection(
		name = "Layout",
		description = "How the list is arranged",
		position = 10
	)
	String layout = "layout";

	@ConfigItem(
		keyName = Names.KEY_GROUP_BY,
		name = "Group By",
		description = "One list, or a group per boss or item type",
		section = layout,
		position = 11
	)
	default GroupBy groupBy()
	{
		return GroupBy.BOSS;
	}

	@ConfigItem(
		keyName = "sharedItems",
		name = "    Shared Drops",
		description = "Which boss a shared drop goes under",
		section = layout,
		position = 12
	)
	default SharedItems sharedItems()
	{
		return SharedItems.BIGGEST_GROUP;
	}

	@ConfigItem(
		keyName = "sortBy",
		name = "Sort By",
		description = "The order items are listed in",
		section = layout,
		position = 13
	)
	default SortBy sortBy()
	{
		return SortBy.STACK_VALUE;
	}

	@ConfigItem(
		keyName = "alchMark",
		name = "Alch Tag",
		description = "Mark items worth more alched than sold",
		section = layout,
		position = 14
	)
	default AlchMark alchMark()
	{
		return AlchMark.OFF;
	}

	@ConfigItem(
		keyName = Names.KEY_BOSS_LINE,
		name = "Show Drop Source",
		description = "The boss under each item, sidebar only",
		section = layout,
		position = 15
	)
	default boolean bossLine()
	{
		return false;
	}

	@ConfigSection(
		name = "Filters",
		description = "What to leave out",
		position = 20
	)
	String filters = "filters";

	@Units(" gp")
	@ConfigItem(
		keyName = "hideUnder",
		name = "Hide Stacks Under",
		description = "Leave out stacks worth less than this",
		section = filters,
		position = 21
	)
	default int hideUnder()
	{
		return 10_000;
	}

	@Units(" gp")
	@ConfigItem(
		keyName = "hideOver",
		name = "Hide Items Over",
		description = "Leave out items priced above this. 0 is off",
		section = filters,
		position = 22
	)
	default int hideOver()
	{
		return 0;
	}

	@ConfigItem(
		keyName = Names.KEY_KEEP_ITEMS,
		name = "Keep Items",
		description = "One per line. Rune* keeps all Rune items",
		section = filters,
		position = 23
	)
	default String keepItems()
	{
		return "";
	}

	@ConfigSection(
		name = "Hide Drops",
		description = "Kinds of drop to leave out",
		position = 30
	)
	String hideDrops = "hideDrops";

	@ConfigItem(
		keyName = "hideRare",
		name = "Uniques",
		description = "From each boss's collection log",
		section = hideDrops,
		position = 31
	)
	default boolean hideRare()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hidePotions",
		name = "Potions",
		description = "Potions of any dose",
		section = hideDrops,
		position = 32
	)
	default boolean hidePotions()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideRunes",
		name = "Runes",
		description = "Runes and spell sacks",
		section = hideDrops,
		position = 33
	)
	default boolean hideRunes()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideFood",
		name = "Food",
		description = "Food and drinks",
		section = hideDrops,
		position = 34
	)
	default boolean hideFood()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideTeleports",
		name = "Teleports",
		description = "Teleport tablets and scrolls",
		section = hideDrops,
		position = 35
	)
	default boolean hideTeleports()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideHerbs",
		name = "Herbs",
		description = "Grimy and clean herbs",
		section = hideDrops,
		position = 36
	)
	default boolean hideHerbs()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideSeeds",
		name = "Seeds",
		description = "Every kind of seed",
		section = hideDrops,
		position = 37
	)
	default boolean hideSeeds()
	{
		return false;
	}

	@ConfigItem(
		keyName = "hideSecondaries",
		name = "Herblore Secondaries",
		description = "Potion ingredients",
		section = hideDrops,
		position = 38
	)
	default boolean hideSecondaries()
	{
		return false;
	}

	@ConfigItem(
		keyName = "hideAmmo",
		name = "Ammo",
		description = "Arrows, bolts, darts and cannonballs",
		section = hideDrops,
		position = 39
	)
	default boolean hideAmmo()
	{
		return false;
	}

	@ConfigItem(
		keyName = "hideTips",
		name = "Arrow and Bolt Tips",
		description = "Tips, javelin heads and unfinished bolts",
		section = hideDrops,
		position = 40
	)
	default boolean hideTips()
	{
		return false;
	}

	@ConfigItem(
		keyName = "hideSkilling",
		name = "Skilling Materials",
		description = "Ores, bars, logs, gems, hides and bones",
		section = hideDrops,
		position = 41
	)
	default boolean hideSkilling()
	{
		return false;
	}
}
