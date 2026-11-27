package com.loosechange;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.runelite.client.config.ConfigManager;

/**
 * Which sidebar boxes the player folded or unfolded, kept in a hidden key
 * so they stay that way after a restart. Every
 * box starts open; the key holds the folded ones. Ids are a box's kind and
 * title ("boss:Vorkath", "type:Runes", "whole"). Older ids may still be in
 * the key and match no box now, so they do nothing: "kept" (the folded Kept
 * box that was at the bottom), and "sell" and "keptView" (the To Sell and
 * Kept boxes, which became plain boxes under the Sell / Keep strip on
 * 27 Nov). They're left as saved. Swing thread.
 */
final class PanelFolds
{
	/** Hidden key in the plugin's config group; not a setting, so no change to it relays the bank view out. */
	static final String KEY = "panelFolds";
	private static final String SEPARATOR = "|";

	/** Reads the saved folds (null for none). */
	private final Supplier<String> load;
	/** Saves the folds; null removes the key. */
	private final Consumer<String> save;
	private final Set<String> flipped = new LinkedHashSet<>();

	PanelFolds(Supplier<String> load, Consumer<String> save)
	{
		this.load = load;
		this.save = save;
		reload();
	}

	/** Kept in the plugin's config group, under {@link #KEY}. */
	static PanelFolds of(ConfigManager configManager)
	{
		return new PanelFolds(() -> configManager.getConfiguration(Names.CONFIG_GROUP, KEY), value ->
		{
			if (value == null)
			{
				configManager.unsetConfiguration(Names.CONFIG_GROUP, KEY);
			}
			else
			{
				configManager.setConfiguration(Names.CONFIG_GROUP, KEY, value);
			}
		});
	}

	/** Reads the current RuneLite profile's folds, after a profile switch too. */
	void reload()
	{
		flipped.clear();
		String saved = load.get();
		if (saved != null && !saved.isEmpty())
		{
			flipped.addAll(Arrays.asList(saved.split("\\" + SEPARATOR)));
		}
	}

	boolean isOpen(String id)
	{
		// Every box starts open; the key holds the ones folded.
		return !flipped.contains(id);
	}

	void toggle(String id)
	{
		if (!flipped.remove(id))
		{
			flipped.add(id);
		}
		save.accept(flipped.isEmpty() ? null : String.join(SEPARATOR, flipped));
	}
}
