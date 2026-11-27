package com.loosechange;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.Value;

/**
 * The bundled list of what bosses and raids drop (boss-drops.json, built by
 * a build script from the OSRS Wiki). Read once at startup.
 */
final class BossDrops
{
	static final String RESOURCE = "boss-drops.json";

	/** One boss (or raid) that drops an item. */
	@Value
	static class Source
	{
		String name;
		/** The drop rate as 1 in N; 0 when the wiki gives none. */
		int oneIn;
		/**
		 * A unique: in that boss's collection log and not dropped in stacks
		 * at 1 in 100 or more often. Listed only with Uniques unticked under Hide Drops.
		 */
		boolean rare;
	}

	/**
	 * A group of supplies a player can hide, in settings order. Gear and a
	 * boss's own loot (any collection log item) belong to none, except its
	 * teleport scrolls (Teleports) and seeds (Seeds). The names
	 * here are the keys in boss-drops.json, so never rename a constant.
	 */
	public enum Category
	{
		HERBS("Herbs"),
		SEEDS("Seeds"),
		POTIONS("Potions"),
		SECONDARIES("Herblore Secondaries"),
		RUNES("Runes"),
		AMMO("Ammo"),
		TIPS("Arrow and Bolt Tips"),
		FOOD("Food"),
		TELEPORTS("Teleports"),
		SKILLING("Skilling Materials");

		private final String label;

		Category(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	/** Most common drop first, unknown rates last, then by name. */
	private static final Comparator<Source> MOST_COMMON_FIRST = Comparator
		.comparing((Source s) -> s.getOneIn() == 0)
		.thenComparingInt(Source::getOneIn)
		.thenComparing(Source::getName);

	private final Map<Integer, List<Source>> byItem;
	private final Map<Integer, Category> categories;
	private final int sourceCount;

	private BossDrops(Map<Integer, List<Source>> byItem, Map<Integer, Category> categories, int sourceCount)
	{
		this.byItem = byItem;
		this.categories = categories;
		this.sourceCount = sourceCount;
	}

	static BossDrops load(Gson gson) throws IOException
	{
		try (InputStream in = BossDrops.class.getResourceAsStream(RESOURCE))
		{
			if (in == null)
			{
				throw new IOException(RESOURCE + " is missing");
			}
			return parse(new InputStreamReader(in, StandardCharsets.UTF_8), gson);
		}
	}

	static BossDrops parse(Reader reader, Gson gson)
	{
		JsonObject root = gson.fromJson(reader, JsonObject.class);
		Map<Integer, List<Source>> byItem = new HashMap<>();
		JsonObject sources = root.getAsJsonObject("sources");
		for (Map.Entry<String, JsonElement> e : sources.entrySet())
		{
			JsonObject s = e.getValue().getAsJsonObject();
			add(byItem, e.getKey(), s.getAsJsonArray("n"), false);
			add(byItem, e.getKey(), s.getAsJsonArray("r"), true);
		}
		for (List<Source> list : byItem.values())
		{
			list.sort(MOST_COMMON_FIRST);
		}


		Map<Integer, Category> categories = new HashMap<>();
		JsonObject groups = root.getAsJsonObject("categories");
		if (groups != null)
		{
			for (Category c : Category.values())
			{
				JsonArray ids = groups.getAsJsonArray(c.name());
				if (ids != null)
				{
					ids.forEach(id -> categories.put(id.getAsInt(), c));
				}
			}
		}
		return new BossDrops(byItem, categories, sources.size());
	}

	private static void add(Map<Integer, List<Source>> byItem, String source, JsonArray drops, boolean rare)
	{
		if (drops == null)
		{
			return;
		}
		for (JsonElement d : drops)
		{
			JsonArray pair = d.getAsJsonArray();
			int itemId = pair.get(0).getAsInt();
			int oneIn = pair.get(1).getAsInt();
			byItem.computeIfAbsent(itemId, k -> new ArrayList<>(2)).add(new Source(source, oneIn, rare));
		}
	}

	/**
	 * The bosses that drop the item, most common drop first. Without rare
	 * drops, only bosses that drop it outside their collection log count.
	 * Empty when no boss counts.
	 */
	List<Source> sourcesOf(int itemId, boolean includeRare)
	{
		List<Source> all = byItem.get(itemId);
		if (all == null)
		{
			return Collections.emptyList();
		}
		if (includeRare)
		{
			return all;
		}
		List<Source> normal = new ArrayList<>(all.size());
		for (Source s : all)
		{
			if (!s.isRare())
			{
				normal.add(s);
			}
		}
		return normal;
	}

	/** Some boss drops it (rare drops included), so a setting could list it. */
	boolean has(int itemId)
	{
		return byItem.containsKey(itemId);
	}

	/** Every item some boss drops. */
	Set<Integer> itemIds()
	{
		return Collections.unmodifiableSet(byItem.keySet());
	}

	/** The supply group the item belongs to, or null for gear, boss loot and anything else. */
	Category categoryOf(int itemId)
	{
		return categories.get(itemId);
	}

	int itemCount()
	{
		return byItem.size();
	}

	int sourceCount()
	{
		return sourceCount;
	}
}
