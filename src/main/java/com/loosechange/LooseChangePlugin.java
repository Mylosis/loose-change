package com.loosechange;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.ScriptID;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ClientShutdown;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemVariationMapping;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.banktags.BankTagsPlugin;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.LinkBrowser;

@Slf4j
@PluginDescriptor(
	name = Names.DISPLAY,
	description = "Bank full of boss loot? See what to sell, most gp first. Shown in your bank and the sidebar, with your whole bank's worth from anywhere; ironmen see high alch values",
	tags = {"bank", "sell", "ge", "grand exchange", "loot", "drops", "boss", "raid", "money", "gp", "value", "keep", "liquidate", "clean up", "bank space", "cox", "tob", "toa", "tfa", "ironman", "alch", "high alch"}
)
@PluginDependency(BankTagsPlugin.class)
public class LooseChangePlugin extends Plugin implements LooseChangePanel.Listener, BankView.Actions
{
	private static final String WIKI_ITEM = "https://oldschool.runescape.wiki/w/Special:Lookup?type=item&id=";

	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private ConfigManager configManager;
	@Inject
	private LooseChangeConfig config;
	@Inject
	private ItemManager itemManager;
	@Inject
	private SpriteManager spriteManager;
	@Inject
	private ChatMessageManager chatMessageManager;
	@Inject
	private ClientToolbar clientToolbar;
	@Inject
	private OverlayManager overlayManager;
	@Inject
	private Gson gson;
	@Inject
	private BankView bankView;
	@Inject
	private ViewOverlay viewOverlay;

	private BossDrops drops;
	private final KeepList keep = new KeepList(ItemVariationMapping::map);
	private LooseChangePanel panel;
	private ItemImages itemImages;
	private NavigationButton navButton;

	/** Between startUp and shutDown: callbacks queued before shutDown (a menu click, a deferred open) do nothing after it. */
	private volatile boolean running;

	// Client thread state (bank and bankChanged are also read at client shutdown)
	/**
	 * The RS profile whose Keep list and bank copy are loaded. Saves go under
	 * this key only: when the account changes RuneLite has already moved to
	 * the next key, and the last account's unsaved bank still belongs to it.
	 */
	private volatile String loadedKey;
	/** The last bank seen (canonical id to the whole stack, every item); null until one is seen for this account. */
	private volatile Map<Integer, Integer> bank;
	private volatile boolean bankChanged;
	/** The Keep Items setting kept in step with the Keep lists; made at startup. */
	private volatile KeepItemsSync keepSync;
	private boolean ironman;
	private volatile SellList.Result result = SellList.Result.EMPTY;
	/** Every priced stack in the bank (Whole bank mode). */
	private volatile BankWorth.Result worth = BankWorth.Result.EMPTY;
	/** {@link #result}'s items for sale by id: the bank menu asks on every hover. */
	private volatile Map<Integer, SellList.Row> sellableById = Collections.emptyMap();
	/** The sidebar's search, normalized; the bank view uses it with Search Bank View on. Client thread. */
	private String search = "";
	/** "Show in bank" was pressed with the bank closed. */
	private boolean openWithBank;
	/** The bank interface just opened and hasn't been drawn yet. */
	private boolean firstBuild;

	@Provides
	LooseChangeConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(LooseChangeConfig.class);
	}

	@Override
	protected void startUp() throws IOException
	{
		migrateByBoss();
		drops = BossDrops.load(gson);
		log.debug("{} items from {} bosses and raids", drops.itemCount(), drops.sourceCount());

		itemImages = new ItemImages(itemManager, clientThread);
		panel = new LooseChangePanel(LooseChangePanel.Images.of(itemImages, spriteManager), PanelFolds.of(configManager), this);
		panel.deferWhileHidden();
		BufferedImage icon = ImageUtil.loadImageResource(getClass(), "sidebar_icon.png");
		navButton = NavigationButton.builder()
			.tooltip(Names.DISPLAY)
			.icon(icon)
			.priority(7)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		overlayManager.add(viewOverlay);
		keepSync = new KeepItemsSync(KeepItemsSync.Store.of(configManager));
		running = true;

		clientThread.invoke(() ->
		{
			// The sidebar's search box starts empty, so the bank view's filter does too.
			search = "";
			bankView.startUp();
			clientThread.invoke((BooleanSupplier) this::loadItemNames);
			// By the RS profile, not the game state: turned on during a loading
			// screen or a hop, the account is known but not "logged in", and no
			// profile change follows to load it.
			loadAccount();
			// Turned on mid-session: the bank the client holds is newer than the saved copy.
			ItemContainer held = client.getItemContainer(InventoryID.BANK);
			if (loadedKey != null && held != null)
			{
				readBank(held);
			}
			// Turned on with the bank open: its button now, not at the bank's next redraw.
			if (bankView.isBankOpen())
			{
				bankView.setButtonShown(config.bankButton(), this::toggleBankView);
			}
		});
	}

	@Override
	protected void shutDown()
	{
		running = false;
		clientToolbar.removeNavigation(navButton);
		overlayManager.remove(viewOverlay);
		clientThread.invoke(() ->
		{
			saveBank();
			bankView.shutDown();
			bank = null;
			loadedKey = null;
			openWithBank = false;
			result = SellList.Result.EMPTY;
			sellableById = Collections.emptyMap();
		});
		panel = null;
		itemImages.clear();
	}

	/** The old List / By boss toggle becomes Group By, so By boss stays By boss. */
	private void migrateByBoss()
	{
		String old = configManager.getConfiguration(Names.CONFIG_GROUP, Names.KEY_BY_BOSS_OLD);
		if (old == null)
		{
			return;
		}
		if (Boolean.parseBoolean(old) && configManager.getConfiguration(Names.CONFIG_GROUP, Names.KEY_GROUP_BY) == null)
		{
			configManager.setConfiguration(Names.CONFIG_GROUP, Names.KEY_GROUP_BY, GroupBy.BOSS);
		}
		configManager.unsetConfiguration(Names.CONFIG_GROUP, Names.KEY_BY_BOSS_OLD);
	}

	// ---- Account state ----

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		clientThread.invoke(() ->
		{
			if (!running)
			{
				return;
			}
			// The last account's bank first, under its own key (logging out or
			// disconnecting with the bank open never closes it).
			saveBank();
			loadAccount();
		});
	}

	/**
	 * A RuneLite profile switch: the new profile needs this plugin's Bank Tag
	 * Layouts marker too, and its Keep Items setting the list shown.
	 */
	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		// From here on a Keep Items change is the player's again (onConfigChanged).
		keepSync.profileChanged();
		clientThread.invoke(() ->
		{
			if (running)
			{
				bankView.startUp();
				keepSync.showAfterProfileSwitch(loadedKey, keep.text());
			}
		});
		// The new profile's folded sidebar boxes.
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.reloadFolds();
			}
		});
	}

	/** The client is closing: plugins aren't shut down, and RuneLite writes settings to disk after this. */
	@Subscribe
	public void onClientShutdown(ClientShutdown event)
	{
		saveBank();
	}

	/** Loads the current RS profile's Keep list and bank copy; with no profile (logged out), empties them. */
	private void loadAccount()
	{
		String key = configManager.getRSProfileKey();
		loadedKey = key;
		loadKeep(key);
		// The whole bank, not just drop list items: Whole bank mode lists every stack.
		bank = key == null ? null : BankCopy.decode(configManager.getConfiguration(Names.CONFIG_GROUP, key, Names.KEY_BANK));
		bankChanged = false;
		if (openWithBank)
		{
			// "Show in bank" was for the last account's bank.
			openWithBank = false;
			setPending(false);
		}
		readIronman();
		refresh();
	}

	/** Loads the account's Keep list and shows it in the Keep Items setting. */
	private void loadKeep(String key)
	{
		KeepItemsSync.Loaded loaded = keepSync.load(key);
		keep.decode(loaded.getSaved(), id -> itemManager.getItemComposition(id).getName());
		if (loaded.isSave())
		{
			saveKeep();
		}
		keepSync.show(key, keep.text());
	}

	private void saveBank()
	{
		String key = loadedKey;
		Map<Integer, Integer> saved = bank;
		if (bankChanged && saved != null && key != null)
		{
			bankChanged = false;
			configManager.setConfiguration(Names.CONFIG_GROUP, key, Names.KEY_BANK, BankCopy.encode(saved));
		}
	}

	private void saveKeep()
	{
		keepSync.save(loadedKey, keep.isEmpty() ? "" : keep.encode());
	}

	private void readIronman()
	{
		if (client.getGameState() == GameState.LOGGED_IN)
		{
			// 0 is a normal account; every ironman kind (group ones too) can't sell on the GE.
			ironman = client.getVarbitValue(VarbitID.IRONMAN) != 0;
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			saveBank();
			// Logging out with the bank open never closes it (onWidgetClosed).
			forgetViewUnlessRemembered();
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() == VarbitID.IRONMAN)
		{
			boolean was = ironman;
			readIronman();
			if (was != ironman)
			{
				refresh();
			}
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!Names.CONFIG_GROUP.equals(event.getGroup()) || event.getProfile() != null)
		{
			return;
		}
		if (Names.KEY_KEEP_ITEMS.equals(event.getKey()))
		{
			if (!keepSync.mayBeEdit())
			{
				// A RuneLite profile switch, not an edit; onProfileChanged brings the copy up to date.
				return;
			}
			String value = event.getNewValue();
			clientThread.invoke(() ->
			{
				if (running)
				{
					keepItemsEdited(value);
				}
			});
		}
		else if (Names.KEY_REMEMBER_BANK_VIEW.equals(event.getKey()))
		{
			// Unticked with the bank closed on the view: the next bank opens normally.
			clientThread.invoke(this::forgetViewUnlessRemembered);
		}
		// The sidebar's folded boxes are saved here too, and change nothing listed.
		else if (!Names.KEY_KEEP_ITEMS_ACCOUNT.equals(event.getKey()) && !PanelFolds.KEY.equals(event.getKey()))
		{
			boolean sidebarOnly = Names.KEY_BOSS_LINE.equals(event.getKey());
			clientThread.invoke(() ->
			{
				refresh();
				// Settings change what's listed: lay the open view out again.
				if (bankView.isOpen() && !sidebarOnly)
				{
					openView();
				}
				if (bankView.isBankOpen())
				{
					bankView.setButtonShown(config.bankButton(), this::toggleBankView);
				}
			});
		}
	}

	// ---- Bank ----

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() == InventoryID.BANK)
		{
			readBank(event.getItemContainer());
		}
	}

	/** Takes in the bank's contents (its drop list items); works the list out again if they changed. */
	private void readBank(ItemContainer container)
	{
		Item[] items = container.getItems();
		int[] ids = new int[items.length];
		int[] quantities = new int[items.length];
		for (int i = 0; i < items.length; i++)
		{
			ids[i] = items[i].getId();
			quantities[i] = items[i].getQuantity();
		}
		Map<Integer, Integer> now = BankCopy.canonical(ids, quantities, itemManager::canonicalize, this::isPlaceholder);
		if (!now.equals(bank))
		{
			bank = now;
			bankChanged = true;
			refresh();
		}
	}

	/** A bank placeholder: the faded slot left when a stack is withdrawn. */
	private boolean isPlaceholder(int itemId)
	{
		return itemManager.getItemComposition(itemId).getPlaceholderTemplateId() != -1;
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		if (event.getGroupId() == InterfaceID.BANKMAIN)
		{
			bankView.onBankLoaded();
			firstBuild = true;
		}
	}

	@Subscribe
	public void onWidgetClosed(WidgetClosed event)
	{
		if (event.getGroupId() == InterfaceID.BANKMAIN)
		{
			saveBank();
			showViewOpen(false);
			forgetViewUnlessRemembered();
		}
	}

	/**
	 * Remember Bank View off: the next bank opens on the normal bank, though
	 * Bank Tags (its Remember last tag tab) would reopen the view it closed on.
	 */
	private void forgetViewUnlessRemembered()
	{
		if (running && !config.rememberBankView())
		{
			bankView.forgetLastTab();
		}
	}

	/** The sidebar's button says Close Bank View while the view shows in the open bank. */
	private void showViewOpen(boolean open)
	{
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.setViewOpen(open);
			}
		});
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		if (event.getScriptId() != ScriptID.BANKMAIN_FINISHBUILDING)
		{
			return;
		}
		bankView.onBankBuilt(viewTitle(config.listMode(), result, worth), config.hidePlaceholders(), config.bankButton(),
			this::toggleBankView);
		fitTitleLater();
		// Opening or closing the view rebuilds the bank, so this sees both,
		// including Bank Tags reopening it by itself.
		showViewOpen(bankView.isOpen());
		// Bank Tags can reopen the view itself when the bank opens ("remember
		// tab"); lay it out from the current bank then, not the last visit's.
		boolean stale = firstBuild && bankView.isOpen();
		firstBuild = false;
		if (stale && !openWithBank && !config.rememberBankView())
		{
			// Reopened by Bank Tags all the same (a close this plugin missed): the normal bank.
			clientThread.invokeLater(() -> bankView.close());
		}
		else if (openWithBank || stale)
		{
			openWithBank = false;
			setPending(false);
			// Not from inside the bank's own script: opening a tag rebuilds the bank.
			clientThread.invokeLater(() -> openView());
		}
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		bankView.onMenuEntryAdded(event, this);
	}

	/**
	 * Keeps the view's title clear of the bank button, once every plugin has
	 * written its part of the title (RuneLite's Bank plugin adds the value of
	 * what's shown after this plugin's title is set).
	 */
	private void fitTitleLater()
	{
		clientThread.invokeLater(() ->
		{
			if (running)
			{
				bankView.fitTitle();
			}
		});
	}

	/** Opens the bank view, or lays it out again. Needs the bank open. */
	private void openView()
	{
		// Not once turned off: it would open the unregistered tag and save its layout again.
		// Not with the bank closed either (Bank Tags keeps the tag active then): there
		// are no item slots to lay out, and the next bank open lays it out anyway.
		if (running && bankView.isBankOpen())
		{
			int slots = bankView.itemSlots();
			// Search Bank View: the sidebar's search cuts the view to its matches (the title's totals stay whole).
			String query = config.searchBankView() ? search : "";
			GroupBy by = config.groupBy();
			SharedItems shared = config.sharedItems();
			bankView.open(config.listMode() == ListMode.WHOLE_BANK
				? BankLayout.whole(Search.filter(query, worth, result), slots)
				: BankLayout.build(Search.filter(query, result, Search.listedBoss(result, by, shared)), by, shared, slots));
		}
	}

	private void toggleBankView()
	{
		if (!running)
		{
			return;
		}
		if (bankView.isOpen())
		{
			bankView.close();
		}
		else
		{
			openView();
		}
	}

	// ---- Working out the list ----

	/** Works the list out again and shows it. Client thread. */
	private void refresh()
	{
		if (drops == null)
		{
			return;
		}
		long started = System.nanoTime();
		SellList.Settings settings = SellList.Settings.builder()
			.includeRare(!config.hideRare())
			.hidden(hiddenGroups())
			.hideUnder(Math.max(0, config.hideUnder()))
			.hideOver(Math.max(0, config.hideOver()))
			.ironman(ironman)
			.sort(config.sortBy())
			.build();
		SellList.Result r = bank == null
			? SellList.Result.EMPTY
			: SellList.compute(bank, drops, this::itemFacts, keep, settings);
		BankWorth.Result w = bank == null
			? BankWorth.Result.EMPTY
			: BankWorth.compute(bank, this::itemFacts, config.sortBy());
		result = r;
		worth = w;

		Map<Integer, SellList.Row> rows = new HashMap<>();
		for (SellList.Row row : r.getSellable())
		{
			rows.put(row.getItemId(), row);
		}
		sellableById = rows;
		Map<Integer, BankWorth.Row> worthRows = new HashMap<>();
		for (BankWorth.Row row : w.getRows())
		{
			worthRows.put(row.getItemId(), row);
		}
		ListMode mode = config.listMode();
		AlchMark alchMark = config.alchMark();
		viewOverlay.update(rows, mode == ListMode.WHOLE_BANK ? worthRows : null, alchMark, r.isIronman());
		// Live: the open view's title follows every change.
		bankView.updateTitle(viewTitle(mode, r, w));
		// The sidebar button's words follow the view's real state, however it opened.
		showViewOpen(bankView.isBankOpen() && bankView.isOpen());

		LooseChangePanel.State state = LooseChangePanel.State.builder()
			.result(r)
			.worth(w)
			.bankKnown(bank != null)
			.mode(mode)
			.groupBy(config.groupBy())
			.shared(config.sharedItems())
			.alchMark(alchMark)
			.bossLine(config.bossLine())
			.build();
		log.debug("Worked out {} to sell and {} bank stacks in {} ms", r.getSellable().size(), w.getRows().size(),
			(System.nanoTime() - started) / 1_000_000);
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				long built = System.nanoTime();
				panel.update(state, viewOverlay.getAlchIcon());
				log.debug("Sidebar rebuilt in {} ms", (System.nanoTime() - built) / 1_000_000);
			}
		});
	}

	/** The supply groups ticked under Hide Drops. */
	private Set<BossDrops.Category> hiddenGroups()
	{
		Set<BossDrops.Category> hidden = EnumSet.noneOf(BossDrops.Category.class);
		addIf(hidden, config.hidePotions(), BossDrops.Category.POTIONS);
		addIf(hidden, config.hideRunes(), BossDrops.Category.RUNES);
		addIf(hidden, config.hideFood(), BossDrops.Category.FOOD);
		addIf(hidden, config.hideTeleports(), BossDrops.Category.TELEPORTS);
		addIf(hidden, config.hideHerbs(), BossDrops.Category.HERBS);
		addIf(hidden, config.hideSeeds(), BossDrops.Category.SEEDS);
		addIf(hidden, config.hideSecondaries(), BossDrops.Category.SECONDARIES);
		addIf(hidden, config.hideAmmo(), BossDrops.Category.AMMO);
		addIf(hidden, config.hideTips(), BossDrops.Category.TIPS);
		addIf(hidden, config.hideSkilling(), BossDrops.Category.SKILLING);
		return hidden;
	}

	private static void addIf(Set<BossDrops.Category> set, boolean on, BossDrops.Category c)
	{
		if (on)
		{
			set.add(c);
		}
	}

	private SellList.Item itemFacts(int itemId)
	{
		ItemComposition c = itemManager.getItemComposition(itemId);
		return new SellList.Item(c.getName(), c.isTradeable(), itemManager.getItemPrice(itemId), c.getHaPrice());
	}

	// ---- Keep ----

	@Override
	public boolean isSellable(int itemId)
	{
		// Keep belongs to the sellable list; the whole bank view has no Keep section.
		return config.listMode() == ListMode.SELLABLE && sellableById.containsKey(itemId);
	}

	@Override
	public boolean isKept(int itemId)
	{
		return config.listMode() == ListMode.SELLABLE && keep.has(itemId);
	}

	@Override
	public void keepAll(int itemId)
	{
		clientThread.invoke(() ->
		{
			if (canKeep(loadedKey))
			{
				keep.keep(itemId, itemManager.getItemComposition(itemId).getName());
				keepChanged();
			}
		});
	}

	@Override
	public void searchChanged(String query)
	{
		clientThread.invoke(() ->
		{
			search = query;
			if (running && config.searchBankView() && bankView.isOpen())
			{
				openView();
				bankView.updateTitle(viewTitle(config.listMode(), result, worth));
			}
		});
	}

	/** The bank view's title, naming the search while Search Bank View filters by it. */
	private String viewTitle(ListMode mode, SellList.Result r, BankWorth.Result w)
	{
		return BankView.title(mode, r, w, config.searchBankView() ? search : "");
	}

	@Override
	public void keepWildcard(String line)
	{
		clientThread.invoke(() ->
		{
			if (canKeep(loadedKey))
			{
				keep.keepWildcard(line);
				keepChanged();
			}
		});
	}

	@Override
	public void sellAnyway(int itemId)
	{
		clientThread.invoke(() ->
		{
			if (canKeep(loadedKey))
			{
				keep.sellAnyway(itemId);
				keepChanged();
				// A wildcard line still keeps it: say which, rather than seem to do nothing.
				List<String> wildcards = keep.wildcardsFor(itemId);
				if (!wildcards.isEmpty())
				{
					chat(itemManager.getItemComposition(itemId).getName() + " is still kept by "
						+ quoted(wildcards) + " in Keep Items. Edit that line in settings to sell it.");
				}
			}
		});
	}

	/** Keep changes save under the loaded account; none without one, or once turned off. */
	private boolean canKeep(String account)
	{
		return running && account != null && account.equals(loadedKey);
	}

	private void keepChanged()
	{
		saveKeep();
		keepSync.show(loadedKey, keep.text());
		keepShown();
	}

	/** Shows the Keep list as it is now: in the list, and in an open bank view. */
	private void keepShown()
	{
		refresh();
		if (bankView.isOpen())
		{
			openView();
		}
	}

	// ---- Keep Items setting ----
	// A copy of one account's Keep list, kept in step by KeepItemsSync.

	/** Builds the name lookup once item names can be read. Client thread; false means try again next tick. */
	private boolean loadItemNames()
	{
		if (!running)
		{
			return true;
		}
		if (client.getGameState().getState() < GameState.LOGIN_SCREEN.getState())
		{
			return false;
		}
		// Drop list items first, so their names win over other forms'.
		Set<Integer> ids = new LinkedHashSet<>(drops.itemIds());
		for (int id : drops.itemIds())
		{
			ids.addAll(ItemVariationMapping.getVariations(ItemVariationMapping.map(id)));
		}
		Map<String, Integer> index = KeepList.index(ids, id -> itemManager.getItemComposition(id).getName());
		keep.setIndex(index);
		log.debug("{} item names for Keep Items", index.size());
		refresh();
		return true;
	}

	/** The Keep Items setting changed: the player's edit, unless it's this plugin's own write. Client thread. */
	private void keepItemsEdited(String value)
	{
		String text = keepSync.edited(value, loadedKey);
		if (text != null)
		{
			keep.setText(text);
			reportUnknown();
			keepShown();
		}
	}

	/** Tells the player, in chat, which lines in Keep Items (names or wildcards) match no boss drop. */
	private void reportUnknown()
	{
		List<String> unknown = keep.unknown();
		if (!unknown.isEmpty())
		{
			chat("Keep Items has " + (unknown.size() == 1 ? "a line" : "lines")
				+ " that match no boss drop: " + quoted(unknown) + ". Check the spelling.");
		}
	}

	private static String quoted(List<String> lines)
	{
		return "\"" + String.join("\", \"", lines) + "\"";
	}

	/** A message from the plugin in the chatbox; none when logged out. */
	private void chat(String text)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		String message = new ChatMessageBuilder()
			.append(ChatColorType.HIGHLIGHT)
			.append(Names.DISPLAY + ": ")
			.append(ChatColorType.NORMAL)
			.append(text)
			.build();
		chatMessageManager.queue(QueuedMessage.builder()
			.type(ChatMessageType.CONSOLE)
			.runeLiteFormattedMessage(message)
			.build());
	}

	// ---- Sidebar ----

	@Override
	public void showInBank()
	{
		clientThread.invoke(() ->
		{
			if (bankView.isBankOpen())
			{
				// Goes by whether the view is really showing (Bank Tags' open tag),
				// not by the button's words: showing, it goes back to the normal bank,
				// even when Bank Tags reopened it itself ("remember tab").
				openWithBank = false;
				setPending(false);
				toggleBankView();
			}
			else
			{
				// Pressed again while waiting: stop waiting.
				openWithBank = !openWithBank;
				setPending(openWithBank);
			}
		});
	}

	private void setPending(boolean waiting)
	{
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.setPending(waiting);
			}
		});
	}

	@Override
	public void setListMode(ListMode mode)
	{
		configManager.setConfiguration(Names.CONFIG_GROUP, Names.KEY_LIST_MODE, mode);
	}

	@Override
	public void setGroupBy(GroupBy by)
	{
		configManager.setConfiguration(Names.CONFIG_GROUP, Names.KEY_GROUP_BY, by);
	}

	@Override
	public void openWiki(int itemId)
	{
		LinkBrowser.browse(WIKI_ITEM + itemId);
	}
}
