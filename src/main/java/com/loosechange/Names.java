package com.loosechange;

/**
 * Names in one place: the display name players read, and every name saved or
 * registered. Changing a saved name resets players' settings or Keep lists,
 * so once released it never changes without a migration of the old keys.
 */
final class Names
{
	/** The plugin's display name. Player-facing text only. */
	static final String DISPLAY = "Loose Change";

	/** Config group: settings, and per-account Keep list and bank copy. Never change. */
	static final String CONFIG_GROUP = "loosechange";
	/** The bank view's registered Bank Tags tag (and its layout key). Never change. */
	static final String BANK_TAG = "loosechange-sellable";

	/** Per-account (RS profile) config keys. Never change. */
	static final String KEY_KEEP = "keep";
	static final String KEY_BANK = "bank";
	/** Show: the setting, also set by the sidebar's Sellable / Whole bank switch. */
	static final String KEY_LIST_MODE = "listMode";
	/**
	 * The Keep Items setting: a copy of one account's Keep list (the {@link #KEY_KEEP}
	 * key), shown and edited in settings. Never change.
	 */
	static final String KEY_KEEP_ITEMS = "keepItems";
	/** Hidden setting: the RS profile whose Keep list {@link #KEY_KEEP_ITEMS} shows. Never change. */
	static final String KEY_KEEP_ITEMS_ACCOUNT = "keepItemsAccount";
	/** Group By: the setting, also set by the sidebar's Default / By boss / By type buttons. */
	static final String KEY_GROUP_BY = "groupBy";
	/** Show Drop Source: the sidebar rows' boss line. The sidebar alone, so a change doesn't lay the bank view out again. Never change. */
	static final String KEY_BOSS_LINE = "bossLine";
	/** Remember Bank View: off, the bank never opens on the view by itself. Lists nothing, so a change lays nothing out. Never change. */
	static final String KEY_REMEMBER_BANK_VIEW = "rememberBankView";
	/** The old List / By boss toggle (true = by boss), moved to {@link #KEY_GROUP_BY} once at startup. */
	static final String KEY_BY_BOSS_OLD = "byBoss";

	private Names()
	{
	}
}
