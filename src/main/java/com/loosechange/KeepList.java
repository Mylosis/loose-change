package com.loosechange;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;
import java.util.regex.Pattern;

/**
 * Items the player keeps instead of selling, per account: a list of item
 * names, as typed in the Keep Items setting or added by Keep on the bank
 * menu. A kept item keeps its whole stack.
 * <p>
 * A name stands for the item's family (every potion dose, charged and
 * uncharged forms), so keeping Saradomin brew(4) also keeps brew(3). A line
 * with a {@code *} is a wildcard, as in Ground Items: {@code *} stands for
 * any run of characters, so {@code Rune*} keeps every item whose name starts
 * with "Rune". Lines that match no item stay on the list, so the player can
 * see and fix them.
 */
final class KeepList
{
	/** The id form saved before names: "565:all,11237:1000". */
	private static final Pattern OLD_FORM = Pattern.compile("\\s*\\d+:[^,]*(,\\s*\\d+:[^,]*)*");

	private final IntUnaryOperator family;
	/** Every item name the list can match, lower-cased, to an item id. */
	private Map<String, Integer> index = Collections.emptyMap();
	/** Lower-cased line to the line as written, in list order; one entry per line. */
	private final Map<String, String> lines = new LinkedHashMap<>();
	/** Lower-cased line to the families it stands for (none when it matches nothing). */
	private final Map<String, Set<Integer>> families = new HashMap<>();
	private final Set<Integer> kept = new HashSet<>();

	/**
	 * @param family maps an item to the id its family is stored under
	 *               (in the plugin, ItemVariationMapping::map)
	 */
	KeepList(IntUnaryOperator family)
	{
		this.family = family;
	}

	/**
	 * Sets the names lines are matched against, and matches the list again.
	 *
	 * @param index every item name the list can match, lower-cased, to an
	 *              item id ({@link #index(Iterable, IntFunction)})
	 */
	void setIndex(Map<String, Integer> index)
	{
		this.index = index;
		matchAll();
	}

	private void matchAll()
	{
		families.clear();
		kept.clear();
		for (String key : lines.keySet())
		{
			match(key);
		}
	}

	private void match(String key)
	{
		Set<Integer> found = new HashSet<>();
		if (isWildcard(key))
		{
			Pattern p = wildcard(key);
			for (Map.Entry<String, Integer> e : index.entrySet())
			{
				if (p.matcher(e.getKey()).matches())
				{
					found.add(family.applyAsInt(e.getValue()));
				}
			}
		}
		else
		{
			Integer id = index.get(key);
			if (id != null)
			{
				found.add(family.applyAsInt(id));
			}
		}
		families.put(key, found);
		kept.addAll(found);
	}

	boolean has(int itemId)
	{
		return kept.contains(family.applyAsInt(itemId));
	}

	/** How many of a stack of {@code quantity} are kept: all of it, or none. */
	int keptOf(int itemId, int quantity)
	{
		return has(itemId) ? quantity : 0;
	}

	/** Keep: adds the item under {@code name} (its name in game), unless it's kept already. */
	void keep(int itemId, String name)
	{
		String clean = name.trim();
		if (has(itemId) || clean.isEmpty() || isWildcard(clean))
		{
			return;
		}
		String key = key(clean);
		lines.remove(key);
		lines.put(key, clean);
		int f = family.applyAsInt(itemId);
		families.put(key, new HashSet<>(Collections.singleton(f)));
		kept.add(f);
	}

	/**
	 * Keep from a search: adds a wildcard line ("*rune*"), which keeps every
	 * drop it fits, now and later. Nothing if the line (any case) is there.
	 */
	void keepWildcard(String line)
	{
		String clean = line.trim();
		String key = key(clean);
		if (!isWildcard(clean) || lines.containsKey(key))
		{
			return;
		}
		lines.put(key, clean);
		match(key);
	}

	/**
	 * Sell anyway: removes every name line for the item. Wildcard lines stay,
	 * so an item a wildcard also covers stays kept ({@link #wildcardsFor}).
	 */
	void sellAnyway(int itemId)
	{
		int f = family.applyAsInt(itemId);
		lines.keySet().removeIf(key -> !isWildcard(key) && families.get(key).contains(f));
		families.keySet().retainAll(lines.keySet());
		kept.clear();
		for (Set<Integer> s : families.values())
		{
			kept.addAll(s);
		}
	}

	/** The wildcard lines that keep the item, as written. */
	List<String> wildcardsFor(int itemId)
	{
		int f = family.applyAsInt(itemId);
		List<String> out = new ArrayList<>();
		for (Map.Entry<String, String> e : lines.entrySet())
		{
			if (isWildcard(e.getKey()) && families.get(e.getKey()).contains(f))
			{
				out.add(e.getValue());
			}
		}
		return out;
	}

	boolean isEmpty()
	{
		return lines.isEmpty();
	}

	/**
	 * The lines that match no item, as written: misspelled names, and
	 * wildcards nothing on the drop list fits (the index is every drop, not
	 * just the bank, so those never match).
	 */
	List<String> unknown()
	{
		List<String> out = new ArrayList<>();
		for (Map.Entry<String, String> e : lines.entrySet())
		{
			if (families.get(e.getKey()).isEmpty())
			{
				out.add(e.getValue());
			}
		}
		return out;
	}

	/** The list as the Keep Items setting shows it: one line per name or wildcard. */
	String text()
	{
		return String.join("\n", lines.values());
	}

	/** Replaces the list with {@code text}: names one per line (commas also split). */
	void setText(String text)
	{
		lines.clear();
		for (String line : parse(text))
		{
			lines.put(key(line), line);
		}
		matchAll();
	}

	/** Saved form: the same as {@link #text()}. */
	String encode()
	{
		return text();
	}

	/**
	 * Replaces the list with a saved one. Reads the id form saved before
	 * names too ("565:all,11237:1000"), naming each item with {@code nameOf};
	 * a Keep X amount there becomes keeping the whole stack.
	 */
	void decode(String saved, IntFunction<String> nameOf)
	{
		if (isOldForm(saved))
		{
			List<String> converted = new ArrayList<>();
			for (String entry : saved.split(","))
			{
				String id = entry.substring(0, entry.indexOf(':')).trim();
				String name = nameOf.apply(Integer.parseInt(id));
				if (name != null && !name.trim().isEmpty() && !name.equalsIgnoreCase("null"))
				{
					converted.add(name);
				}
			}
			setText(String.join("\n", converted));
		}
		else
		{
			setText(saved);
		}
	}

	static boolean isOldForm(String saved)
	{
		return saved != null && !saved.trim().isEmpty() && OLD_FORM.matcher(saved).matches();
	}

	static boolean isWildcard(String line)
	{
		return line.indexOf('*') >= 0;
	}

	/** A wildcard line as a pattern over lower-cased names: {@code *} is any run of characters, the rest literal. */
	static Pattern wildcard(String line)
	{
		StringBuilder regex = new StringBuilder();
		String[] parts = key(line).split("\\*", -1);
		for (int i = 0; i < parts.length; i++)
		{
			if (i > 0)
			{
				regex.append(".*");
			}
			if (!parts[i].isEmpty())
			{
				regex.append(Pattern.quote(parts[i]));
			}
		}
		return Pattern.compile(regex.toString(), Pattern.DOTALL);
	}

	/** {@code text} as the list would save it: trimmed, blank lines and repeats (any case) dropped. */
	static String normalize(String text)
	{
		return String.join("\n", parse(text));
	}

	/** The lines in {@code text}: one per line or comma, trimmed, first spelling of each kept. */
	static List<String> parse(String text)
	{
		if (text == null || text.trim().isEmpty())
		{
			return Collections.emptyList();
		}
		Map<String, String> out = new LinkedHashMap<>();
		for (String part : text.split("[\\r\\n,]+"))
		{
			String name = part.trim();
			if (!name.isEmpty())
			{
				out.putIfAbsent(key(name), name);
			}
		}
		return new ArrayList<>(out.values());
	}

	/**
	 * Every item name to an item id, lower-cased, for {@link #setIndex}. The
	 * first id given a name keeps it, so pass the main items before their
	 * other forms.
	 */
	static Map<String, Integer> index(Iterable<Integer> ids, IntFunction<String> nameOf)
	{
		Map<String, Integer> out = new HashMap<>();
		for (int id : ids)
		{
			String name = nameOf.apply(id);
			if (name != null && !name.trim().isEmpty() && !name.equalsIgnoreCase("null"))
			{
				out.putIfAbsent(key(name.trim()), id);
			}
		}
		return out;
	}

	static String key(String name)
	{
		return name.trim().toLowerCase(Locale.ROOT);
	}
}
