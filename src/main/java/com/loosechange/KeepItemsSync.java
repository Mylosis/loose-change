package com.loosechange;

import lombok.Value;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigProfile;

/**
 * Keeps the Keep Items setting in step with the Keep lists. The setting
 * belongs to the RuneLite profile and the lists to accounts (RS profiles),
 * so the setting is a copy of one account's list: {@link Names#KEY_KEEP_ITEMS_ACCOUNT}
 * names that account, so an edit made while logged out still goes to the
 * list it shows, and the account is written before the text, so another
 * client on the same profile reading both applies the text to the right
 * account. This plugin's own writes are told from the player's edits by the
 * text last written ({@link #shown}). Each RuneLite profile holds its own
 * copy while the lists are shared, so a profile switch refreshes the copy
 * and never saves it. Text typed before any account has logged in goes to
 * the first one. Pure apart from {@link Store}, so it's unit tested.
 */
final class KeepItemsSync
{
	/** Where the setting and the lists are saved: RuneLite's config in the plugin. */
	interface Store
	{
		/** A setting of the RuneLite profile in use. */
		String get(String key);

		void set(String key, String value);

		/** An account's saved value. */
		String get(String account, String key);

		void set(String account, String key, String value);

		void unset(String account, String key);

		/** The RuneLite profile in use, by id. */
		long profileId();

		static Store of(ConfigManager config)
		{
			return new Store()
			{
				@Override
				public String get(String key)
				{
					return config.getConfiguration(Names.CONFIG_GROUP, key);
				}

				@Override
				public void set(String key, String value)
				{
					config.setConfiguration(Names.CONFIG_GROUP, key, value);
				}

				@Override
				public String get(String account, String key)
				{
					return config.getConfiguration(Names.CONFIG_GROUP, account, key);
				}

				@Override
				public void set(String account, String key, String value)
				{
					config.setConfiguration(Names.CONFIG_GROUP, account, key, value);
				}

				@Override
				public void unset(String account, String key)
				{
					config.unsetConfiguration(Names.CONFIG_GROUP, account, key);
				}

				@Override
				public long profileId()
				{
					ConfigProfile profile = config.getProfile();
					return profile == null ? -1 : profile.getId();
				}
			};
		}
	}

	/** An account's list as saved, to decode; {@code save} when it must be saved again (taken over, or in the old id form). */
	@Value
	static class Loaded
	{
		String saved;
		boolean save;
	}

	private final Store store;
	/** The Keep Items text this plugin last wrote or took in, so its own writes aren't read as edits. */
	private volatile String shown;
	/**
	 * The RuneLite profile whose Keep Items setting this is in step with. A
	 * switch reports the next profile's text as a change before
	 * ProfileChanged comes, which must never be taken as an edit.
	 */
	private volatile long profile;

	KeepItemsSync(Store store)
	{
		this.store = store;
		this.profile = store.profileId();
	}

	/** At startup and on ProfileChanged: from here on a Keep Items change is the player's again. */
	void profileChanged()
	{
		profile = store.profileId();
	}

	/**
	 * Whether a Keep Items change can be the player's edit: false while a
	 * RuneLite profile switch is reporting the next profile's copy, which may
	 * be empty or old and, taken as an edit, would replace the account's list.
	 * Ask on the thread the change came on, before {@link #profileChanged}.
	 */
	boolean mayBeEdit()
	{
		return store.profileId() == profile;
	}

	/**
	 * The account's saved list. With none saved and the setting standing for
	 * no account so far, the first account takes what was typed into it.
	 */
	Loaded load(String account)
	{
		String saved = account == null ? null : store.get(account, Names.KEY_KEEP);
		boolean save = false;
		if (account != null && saved == null && store.get(Names.KEY_KEEP_ITEMS_ACCOUNT) == null)
		{
			saved = KeepList.normalize(store.get(Names.KEY_KEEP_ITEMS));
			save = !saved.isEmpty();
		}
		// Lists saved before names were item ids; save them as names.
		save |= KeepList.isOldForm(saved);
		return new Loaded(saved, save);
	}

	/** Saves an account's list ({@link KeepList#encode}); an empty one is removed. */
	void save(String account, String encoded)
	{
		if (account == null)
		{
			return;
		}
		if (encoded == null || encoded.isEmpty())
		{
			store.unset(account, Names.KEY_KEEP);
		}
		else
		{
			store.set(account, Names.KEY_KEEP, encoded);
		}
	}

	/** Puts the account's list ({@link KeepList#text}) in the setting. Logged out (null), the setting keeps the last account's. */
	void show(String account, String text)
	{
		if (account == null)
		{
			return;
		}
		if (!account.equals(store.get(Names.KEY_KEEP_ITEMS_ACCOUNT)))
		{
			store.set(Names.KEY_KEEP_ITEMS_ACCOUNT, account);
		}
		write(text);
	}

	/**
	 * After a RuneLite profile switch: the new profile's setting shows the
	 * list it stands for, not the copy it held from its last use.
	 *
	 * @param account the logged-in account, or null
	 * @param text    that account's list ({@link KeepList#text}), when logged in
	 */
	void showAfterProfileSwitch(String account, String text)
	{
		if (account != null)
		{
			show(account, text);
			return;
		}
		// Logged out: the setting stands for the account it names.
		String named = store.get(Names.KEY_KEEP_ITEMS_ACCOUNT);
		if (named == null)
		{
			return;
		}
		String saved = store.get(named, Names.KEY_KEEP);
		if (KeepList.isOldForm(saved))
		{
			// Turned into names when that account next logs in.
			return;
		}
		write(KeepList.normalize(saved));
	}

	/**
	 * The setting changed to {@code value}: unless it's this plugin's own
	 * write, the player edited it. Saves it under the account the setting
	 * stands for (the one it names, else the logged-in one).
	 *
	 * @param loaded the logged-in account, or null
	 * @return the new list text when it's the logged-in account's, to show
	 *         now; null when nothing changed or another account's list did
	 */
	String edited(String value, String loaded)
	{
		String text = value == null ? "" : value;
		if (text.equals(shown))
		{
			return null;
		}
		shown = text;
		String account = store.get(Names.KEY_KEEP_ITEMS_ACCOUNT);
		if (account == null)
		{
			account = loaded;
		}
		if (account == null)
		{
			// No account seen yet: the first one to log in takes it (load).
			return null;
		}
		String saved = KeepList.normalize(text);
		save(account, saved);
		return account.equals(loaded) ? saved : null;
	}

	private void write(String text)
	{
		shown = text;
		store.set(Names.KEY_KEEP_ITEMS, text);
	}
}
