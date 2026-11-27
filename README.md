# Loose Change

**Your bank is full of loose change. Find out how much.**

Every boss and raid drop you could sell, most valuable first, shown in your own bank and in the sidebar. Free up bank space and turn old loot into gold for your next upgrade, with almost no setup. And wherever you are in the game, see everything in your bank and what it's worth, without going near one.

![The bank showing only sellable drops, grouped by boss, with the total and the bank slots freed in the title; beside it the sidebar listing the same drops under each boss, with each one's value and price each](docs/screenshots/hero.png)

## The loot tab that sets itself up

Boss drops never land in one place. Dragon platelegs end up with your armour, onyx bolt tips with your ammo, runite ore with your skilling supplies, and the stack from a boss you killed once hides at the bottom of a tab you never open. To find what's worth selling, you scroll every tab, or you keep a loot tab and sort every trip into it by hand.

Loose Change is that loot tab, with no setup. It already knows what every boss and raid in the collection log drops, so your bank's boss drops show up in one place, most valuable first, wherever you've put them. Nothing to tag, nothing to keep tidy. The drop list is rebuilt from the OSRS Wiki for each update, so new bosses and changed drop tables arrive with the plugin.

## How it works

1. **Open your bank once.** Loose Change already knows what every boss and raid in the collection log drops, so it finds those drops in your bank straight away.
2. **Press the coin button** on the bank's title bar. Your bank now shows only the drops you could sell, most valuable first, with the total and the number of bank slots you'd free in the title.
3. **Keep what you want, withdraw the rest** and sell it on the Grand Exchange. It's your real bank, so withdrawing works as usual. Press the button again for your normal bank.

## Your bank, wherever you are

![The sidebar's Entire Bank tab: 53.7M in total, with coins first and every other stack by its GE value](docs/screenshots/entire-bank.png)

Mid-trip and wondering if you've still got those prayer potions? Planning an upgrade and need to know what you could put towards it? Loose Change remembers your bank, so the answer is in the sidebar, not a teleport away.

- **Switch the sidebar to Entire Bank** to see every stack you own, most valuable first, with your bank's total worth at the top.
- **Search it** for any item to see how many you have and what they're worth.
- **Always up to date:** it refreshes every time you open your bank, and each account's bank is kept, even after you log out or restart.
- Prices are GE values before tax; coins count, and items with no GE price are left out. At the bank, **Show in Bank** lays out your whole bank in this order.

## Clear out your bank

- **In the bank:** lay the list out as one list, a titled row for each boss, or a titled row for each type of item (herbs, runes, boss loot and so on), each title with its total.
- **In the sidebar:** the total after GE tax, then every item with its value and its price each (turn on **Show Drop Source** for the boss it comes from on a second line). Hover the total for the stacks to sell and the bank slots they'd free; hover an item for the bosses that drop it.
- **Group the sidebar** the same way, by boss or by type. Fold away any box you don't want to see, and it stays folded.
- **Show in Bank** in the sidebar opens the bank view, straight away or the next time you open your bank. Pressed while the view is showing, it brings your normal bank back.

![The sidebar grouped by boss, and grouped by type with the Alch Tag shown as text](docs/screenshots/group-by.png)

## Keep what you want

![Left: the Keep tab listing three kept items. Right: a search for "rune" with a Keep "*rune*" button](docs/screenshots/keep.png)

- **Right-click any item** in the bank view or the sidebar and pick **Keep**. Its whole stack stays off the list.
- Kept items move to a **Keep** row at the bottom of the bank view, and to the sidebar's **Keep** tab. Right-click one there and pick **Sell anyway** to put it back.
- **Keep Items** in the settings holds your list as item names, one per line. Use `*` for any text: `*rune*` keeps every drop with "rune" in its name, now and later. A name that matches no boss drop gets a chat message, so you can fix the spelling.
- **Search, then keep:** type in the sidebar's search and press its **Keep** button to add the search as a line like `*rune*`.
- Each account has its own list, and the setting shows the one you're logged in to. To copy a list to another account or a friend, copy the text out of the setting and paste it in there.
- Nothing is kept for you: you decide.

## Find anything

![The bank view filtered by the sidebar search "dragon", its title ending in "dragon"](docs/screenshots/bank-search.png)

- **Search the sidebar** by part of an item's name, or by a boss's name to list the drops it's the usual source of. It searches whichever list is showing, and the Sell and Keep tabs show how many match in each.
- **The same search filters the bank view too** (Search Bank View, on to start with). The title ends in your search, so you know it's filtered; clear the search to see everything again.

## Things you might miss

- **Middle-click** an item in the sidebar to open its OSRS Wiki page. Right-click it for **Wiki** too.
- **Hover an item in the bank view** for what its stack sells for after tax, its price each, and the bosses that drop it.
- **The sell list works away from the bank too**, so you can plan a trip to the Grand Exchange from anywhere.
- **Ironman? It's your alch list.** Ironman, hardcore, ultimate and group ironman accounts are recognised automatically and valued at High Level Alchemy, so the list shows every boss drop you could alch, most gp first, with the total.
- **Alch Tag** marks items worth more alched than sold on the GE, with the High Level Alchemy icon or the word Alch.
- **Hide Placeholders** blanks out placeholders and stacks you've just withdrawn, so nothing moves under your cursor while you clear out.
- **Shared drops** go under one boss when grouped by boss (the one you've got most to sell from, or the one that drops it most often), and the hover lists the others.

## How values work

- RuneLite's own GE prices, less the 2% GE tax: rounded down, at most 5m per item, nothing on items under 50 gp, and none on tax-free items.
- Ironman accounts of every kind use High Level Alchemy values, and Hide Stacks Under and Hide Items Over use them too.
- A drop counts as a unique when it's in that boss's collection log, unless it drops often and in stacks (Zulrah's scales, for example). Uniques are left out to start with; untick Hide Drops > Uniques to list them.

## Settings

<details>
<summary>All settings, with what each starts at</summary>

**General**

- **Show** (Sellable): Sellable, the boss drops you could sell, or Entire Bank, every stack by its GE value. The sidebar's tabs set it too.
- **Bank Button** (on): the coin button on the bank's title bar. Without it, the sidebar's Show in Bank opens the view.
- **Remember Bank View** (on): close the bank on the view and the next bank opens on it again (when Bank Tags' Remember last tag tab is on, as it starts). Untick it to always open on your normal bank.
- **Search Bank View** (on): the sidebar's search filters the bank view too.
- **Hide Placeholders** (on): leaves slots with nothing to withdraw blank in the bank view.

**Layout**

- **Group By** (Boss): one list, a group for each boss, or one for each type of item. The sidebar's tabs set it too.
- **Shared Drops** (Most Loot): grouped by boss, where a drop several bosses share goes: the boss with the most to sell (Most Loot) or the one that drops it most often (Drop Rate).
- **Sort By** (Stack Value): Stack Value, or Value Per to put single valuable items first. Groups go biggest first.
- **Alch Tag** (off): marks items worth more alched than sold on the GE, with the High Level Alchemy icon or the word Alch.
- **Show Drop Source** (off): the boss that drops it, under each item's name in the sidebar. Off, each item is one line; hover for its bosses either way.

**Filters**

- **Hide Stacks Under** (10k): leaves out smaller stacks. 0 lists everything.
- **Hide Items Over** (0, no limit): leaves out items priced above this each, such as big uniques.
- **Keep Items** (empty): items never listed for sale, one name per line, with `*` for any text. Each account has its own list.

**Hide Drops**: tick what to leave out.

- **Uniques** (ticked): each boss's collection log drops. Drops that come often and in stacks, such as Zulrah's scales, don't count as uniques.
- **Potions, Runes, Food, Teleports, Herbs** (ticked) and **Seeds, Herblore Secondaries, Ammo, Arrow and Bolt Tips, Skilling Materials** (unticked): each kind of drop. Boss teleport scrolls such as Zul-andra teleport count as Teleports. Everything else bosses drop is always listed.

</details>

## Using it with other plugins

- The bank view needs RuneLite's **Bank Tags** plugin turned on.
- **Bank Tag Layouts** leaves Loose Change's view alone, so its order stays most valuable first.
- Loose Change makes no network calls of its own: the drop list comes with the plugin, and prices are RuneLite's.

## Credits

Drop tables and collection log data come from the [Old School RuneScape Wiki](https://oldschool.runescape.wiki/), used under [CC BY-NC-SA 3.0](https://creativecommons.org/licenses/by-nc-sa/3.0/).
