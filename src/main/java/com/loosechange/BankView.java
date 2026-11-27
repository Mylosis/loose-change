package com.loosechange;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.FontID;
import net.runelite.api.FontTypeFace;
import net.runelite.api.MenuAction;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.JavaScriptCallback;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetPositionMode;
import net.runelite.api.widgets.WidgetTextAlignment;
import net.runelite.api.widgets.WidgetType;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.banktags.BankTagsService;
import net.runelite.client.plugins.banktags.TagManager;
import net.runelite.client.plugins.banktags.tabs.Layout;
import net.runelite.client.plugins.banktags.tabs.LayoutManager;
import net.runelite.client.util.ColorUtil;

/**
 * The sellable items (or, in Entire Bank mode, every priced stack) as a view
 * of the real bank, through the core Bank Tags plugin: a registered tag (no
 * tab, nothing written to the player's tags) opened from a small button on
 * the bank, laid out in the Sort By order. The only
 * thing saved is the layout of this plugin's own tag, removed on shutdown.
 * Everything here runs on the client thread.
 */
@Singleton
class BankView
{
	/** Space between the bank's tutorial button and ours. */
	private static final int BUTTON_GAP = 3;
	/** A title row's height: a bank slot's, less a little (see drawHeaders). */
	private static final int HEADER_HEIGHT = 30;
	/** A bank item slot's height. */
	private static final int ITEM_HEIGHT = 32;
	/** The bank's orange title text, and the dim rules either side of it. */
	private static final int HEADER_COLOR = 0xff981f;
	private static final int LINE_COLOR = 0x5a5245;
	/** The rules sit level with the middle of the title's capitals, this far below the row's top. */
	private static final int LINE_Y = 17;
	/** Space between a title and its rules. */
	private static final int LINE_GAP = 6;
	/** The bank button's see-through amount while the view is closed (0 = solid, 255 = gone). */
	private static final int BUTTON_DIM = 60;
	/**
	 * The Bank Tag Layouts hub plugin lays out every tag when its "Enable
	 * layout by default" is on, keeping its own slot for each item, which
	 * overrides this view's order. It leaves alone a tag whose key holds its
	 * "disabled" marker, the same as its own Disable layout menu.
	 */
	private static final String LAYOUTS_PLUGIN_GROUP = "banktaglayouts";
	private static final String LAYOUTS_PLUGIN_KEY = "layout_" + Names.BANK_TAG;
	private static final String LAYOUTS_PLUGIN_DISABLED = "DISABLED";
	/**
	 * Bank Tags saves the last tag opened here (BankTagsConfig.tab) and opens
	 * it with the bank when Remember last tag tab is on.
	 */
	private static final String BANK_TAGS_GROUP = "banktags";
	private static final String BANK_TAGS_LAST_TAB = "tab";
	/** How the view's title starts ({@link #title}); dropped when the title would run under the button. */
	private static final String TITLE_START = Names.DISPLAY + " · ";

	private final Client client;
	private final ItemManager itemManager;
	private final TagManager tagManager;
	private final BankTagsService bankTags;
	private final LayoutManager layoutManager;
	private final ConfigManager configManager;
	private final SpriteManager spriteManager;

	/** Canonical ids in the open view, fixed when it opens so withdrawing doesn't reshuffle it. */
	private volatile Set<Integer> shown = Set.of();
	/** The open view's titled rows. */
	private List<BankLayout.Header> headers = List.of();
	/** Title texts and lines drawn over the bank's item grid, reused between builds. */
	private final List<Widget> headerText = new ArrayList<>();
	private final List<Widget> headerLine = new ArrayList<>();
	private Widget button;
	/** The title's leading "Loose Change · " is dropped to clear the button ({@link #fitTitle}). */
	private boolean titleShortened;

	@Inject
	BankView(Client client, ItemManager itemManager, TagManager tagManager, BankTagsService bankTags, LayoutManager layoutManager,
		ConfigManager configManager, SpriteManager spriteManager)
	{
		this.client = client;
		this.itemManager = itemManager;
		this.tagManager = tagManager;
		this.bankTags = bankTags;
		this.layoutManager = layoutManager;
		this.configManager = configManager;
		this.spriteManager = spriteManager;
	}

	void startUp()
	{
		// The bank button's icon, as sprites of our own (again after a profile switch is harmless).
		spriteManager.addSpriteOverrides(BankButtonIcon.values());
		tagManager.registerTag(Names.BANK_TAG, itemId -> shown.contains(itemManager.canonicalize(itemId)));
		configManager.setConfiguration(LAYOUTS_PLUGIN_GROUP, LAYOUTS_PLUGIN_KEY, LAYOUTS_PLUGIN_DISABLED);
	}

	void shutDown()
	{
		if (isOpen())
		{
			bankTags.closeBankTag();
		}
		// Turned off with the bank closed on the view: Bank Tags would reopen this
		// tag with the next bank, empty once unregistered. The normal bank instead.
		forgetLastTab();
		tagManager.unregisterTag(Names.BANK_TAG);
		layoutManager.removeLayout(Names.BANK_TAG);
		configManager.unsetConfiguration(LAYOUTS_PLUGIN_GROUP, LAYOUTS_PLUGIN_KEY);
		removeWidgets();
		spriteManager.removeSpriteOverrides(BankButtonIcon.values());
	}

	/**
	 * The next bank opens on the normal bank, not the view: Bank Tags forgets
	 * the view as its last tag. A tag of the player's own is left alone.
	 */
	void forgetLastTab()
	{
		if (Names.BANK_TAG.equals(configManager.getConfiguration(BANK_TAGS_GROUP, BANK_TAGS_LAST_TAB)))
		{
			configManager.unsetConfiguration(BANK_TAGS_GROUP, BANK_TAGS_LAST_TAB);
		}
	}

	boolean isOpen()
	{
		return Names.BANK_TAG.equals(bankTags.getActiveTag());
	}

	boolean isBankOpen()
	{
		Widget items = client.getWidget(InterfaceID.Bankmain.ITEMS);
		return client.getItemContainer(InventoryID.BANK) != null && items != null && !items.isHidden();
	}

	/** Opens the view with this layout, or lays it out again if it's open. Needs the bank open. */
	void open(BankLayout.Plan plan)
	{
		int[] layout = plan.getSlots();
		headers = plan.getHeaders();
		Set<Integer> ids = new HashSet<>();
		for (int id : layout)
		{
			if (id > 0)
			{
				ids.add(id);
			}
		}
		shown = ids;
		layoutManager.saveLayout(new Layout(Names.BANK_TAG, layout));
		bankTags.openBankTag(Names.BANK_TAG, BankTagsService.OPTION_HIDE_TAG_NAME);
	}

	/**
	 * The bank's item slots: its first children, all item-sized graphics
	 * (1,410 today). Tab lines and this plugin's titles follow them. Bank
	 * Tags draws layout slot N into child N, so a longer layout would draw
	 * items into those and then fail.
	 */
	int itemSlots()
	{
		Widget items = client.getWidget(InterfaceID.Bankmain.ITEMS);
		Widget[] children = items == null ? null : items.getChildren();
		if (children == null)
		{
			return 0;
		}
		int n = 0;
		while (n < children.length && children[n] != null
			&& children[n].getType() == WidgetType.GRAPHIC
			&& children[n].getOriginalHeight() >= ITEM_HEIGHT)
		{
			n++;
		}
		return n;
	}

	void close()
	{
		if (isOpen())
		{
			bankTags.closeBankTag();
		}
	}

	/** A fresh bank interface: its old widgets are gone. */
	void onBankLoaded()
	{
		button = null;
		titleShortened = false;
		headerText.clear();
		headerLine.clear();
	}

	/** After the bank is drawn: the title while the view is open, and the button (if shown). */
	void onBankBuilt(String title, boolean hidePlaceholders, boolean showButton, Runnable onButton)
	{
		updateTitle(title);
		if (hidePlaceholders)
		{
			hidePlaceholders();
		}
		drawHeaders();
		setButtonShown(showButton, onButton);
	}

	/**
	 * Adds or takes away the bank button (Bank Button setting). Needs the
	 * bank open. Goes by the buttons really in the title bar, not only the one
	 * remembered: one left from an earlier bank build is hidden too, so
	 * unticking the setting always takes the button away.
	 */
	void setButtonShown(boolean show, Runnable onButton)
	{
		List<Widget> ours = buttonsInBank();
		Widget keep = null;
		if (show)
		{
			keep = ours.contains(button) ? button : ours.isEmpty() ? null : ours.get(0);
		}
		for (Widget w : ours)
		{
			if (w != keep)
			{
				w.setHidden(true);
			}
		}
		if (show && keep == null)
		{
			keep = createButton(onButton);
		}
		button = keep;
		if (button != null)
		{
			button.setAction(0, isOpen() ? "Close" : "Show");
			// Lit while the view is open, dim while it's closed.
			button.setOpacity(isOpen() ? 0 : BUTTON_DIM);
		}
		fitTitle();
	}

	/** This plugin's buttons showing in the bank's title bar, told by their sprites (ids only this plugin uses). */
	private List<Widget> buttonsInBank()
	{
		List<Widget> out = new ArrayList<>();
		Widget tutorial = client.getWidget(InterfaceID.Bankmain.BANK_TUT);
		Widget[] children = tutorial == null || tutorial.getParent() == null ? null : tutorial.getParent().getDynamicChildren();
		if (children == null)
		{
			return out;
		}
		for (Widget w : children)
		{
			if (w != null && !w.isHidden() && BankButtonIcon.isOurs(w.getSpriteId()))
			{
				out.add(w);
			}
		}
		return out;
	}

	/** The bank title shows the total while the view is open. */
	void updateTitle(String text)
	{
		if (!isOpen())
		{
			return;
		}
		Widget title = client.getWidget(InterfaceID.Bankmain.TITLE);
		if (title != null)
		{
			title.setText(text);
			titleShortened = false;
			fitTitle();
		}
	}

	/**
	 * Keeps the title clear of the bank button: when the centred title would
	 * run under it (a long search, or another plugin adding to the title,
	 * such as RuneLite's Bank plugin with the value of what's shown), the
	 * title drops its leading "Loose Change · ". The button's coin pile marks
	 * the view as this plugin's. Run once other plugins have written their
	 * part of the title.
	 */
	void fitTitle()
	{
		Widget title = client.getWidget(InterfaceID.Bankmain.TITLE);
		String text = title == null ? null : title.getText();
		if (!isOpen() || text == null || title.getFont() == null)
		{
			return;
		}
		if (titleShortened)
		{
			// Back in full once it fits again (the button taken away, say).
			String full = TITLE_START + text;
			if (!runsUnderButton(title, full))
			{
				title.setText(full);
				titleShortened = false;
			}
		}
		else if (text.startsWith(TITLE_START) && runsUnderButton(title, text))
		{
			title.setText(text.substring(TITLE_START.length()));
			titleShortened = true;
		}
	}

	/** Whether {@code text}, centred in the title, would reach the button (with a gap either side); never without one. */
	private boolean runsUnderButton(Widget title, String text)
	{
		if (button == null || button.isHidden())
		{
			return false;
		}
		Rectangle t = title.getBounds();
		Rectangle b = button.getBounds();
		if (t == null || b == null || b.width <= 0)
		{
			return false;
		}
		int width = title.getFont().getTextWidth(text);
		int left = t.x + (t.width - width) / 2;
		int right = left + width;
		return left < b.x + b.width + BUTTON_GAP && right > b.x - BUTTON_GAP;
	}

	/**
	 * The view's title, the total in the game's coin colour: "Loose
	 * Change · 6.6M · 32 slots" for what's for sale, "Loose Change · Entire
	 * Bank · 48.5M" for what the whole bank is worth. While Search Bank View
	 * cuts the view to a sidebar search, the search ends it in quotes (up to
	 * 12 letters), so a search left in the sidebar doesn't read as items gone
	 * missing. The totals stay the whole list's.
	 */
	static String title(ListMode mode, SellList.Result result, BankWorth.Result worth, String search)
	{
		String searched = search.isEmpty() ? "" : " · \"" + (search.length() > 12 ? search.substring(0, 12) + "..." : search) + "\"";
		if (mode == ListMode.WHOLE_BANK)
		{
			long total = worth.getTotalValue();
			return TITLE_START + mode + " · " + ColorUtil.wrapWithColorTag(Gp.format(total), coinColor(total)) + searched;
		}
		long total = result.getTotalValue();
		int slots = result.getSlotsFreed();
		return TITLE_START + ColorUtil.wrapWithColorTag(Gp.format(total), coinColor(total))
			+ " · " + slots + (slots == 1 ? " slot" : " slots") + searched;
	}

	/**
	 * Slots in the view with nothing to withdraw: the bank's own placeholders
	 * (told by their item definition; their quantity isn't reliably 0) and
	 * Bank Tags' layout placeholders for items no longer in
	 * the bank (quantity drawn as "never"). Hidden where they are, so
	 * withdrawing a stack leaves a gap rather than moving the next item
	 * under the cursor; the next layout closes the gaps.
	 */
	private void hidePlaceholders()
	{
		Widget items = client.getWidget(InterfaceID.Bankmain.ITEMS);
		if (!isOpen() || items == null)
		{
			return;
		}
		int slots = itemSlots();
		for (int i = 0; i < slots; i++)
		{
			Widget c = items.getChild(i);
			if (c != null && c.getItemId() > 0 && !c.isSelfHidden()
				&& (c.getItemQuantity() <= 0 || c.getItemQuantity() == Integer.MAX_VALUE
				|| itemManager.getItemComposition(c.getItemId()).getPlaceholderTemplateId() != -1))
			{
				c.setHidden(true);
			}
		}
	}

	/**
	 * Titles over the view's empty title rows ("Keep", and each boss or type
	 * when grouped), placed from the bank's own slot widgets after Bank Tags
	 * has laid them out, so they scroll with the items. Each title is centred
	 * between two rules, its total in the game's coin colour. Heights
	 * stay under a bank slot's 32 so Bank Tags never takes them for item slots.
	 */
	private void drawHeaders()
	{
		Widget items = client.getWidget(InterfaceID.Bankmain.ITEMS);
		List<BankLayout.Header> titles = isOpen() ? headers : List.of();
		int drawn = 0;
		if (items != null)
		{
			for (BankLayout.Header h : titles)
			{
				Widget first = items.getChild(h.getSlot());
				Widget last = items.getChild(h.getSlot() + BankLayout.ROW - 1);
				if (first == null || last == null)
				{
					continue;
				}
				int x = first.getOriginalX();
				int y = first.getOriginalY();
				int width = last.getOriginalX() + last.getOriginalWidth() - x;

				String value = h.getValue() == BankLayout.NO_VALUE ? "" : "  " + Gp.format(h.getValue());
				Widget text = pooled(headerText, drawn, items, WidgetType.TEXT);
				text.setText(h.getText() + (value.isEmpty() ? "" : ColorUtil.wrapWithColorTag(value, coinColor(h.getValue()))));
				text.setFontId(FontID.BOLD_12);
				text.setTextColor(HEADER_COLOR);
				text.setTextShadowed(true);
				text.setXTextAlignment(WidgetTextAlignment.CENTER);
				text.setYTextAlignment(WidgetTextAlignment.BOTTOM);
				place(text, x, y, width, HEADER_HEIGHT - 6);

				// The rules run from each end of the row to just short of the words.
				int words = textWidth(text, h.getText() + value);
				int side = Math.max(0, (width - words) / 2 - LINE_GAP);
				line(pooled(headerLine, drawn * 2, items, WidgetType.RECTANGLE), x, y + LINE_Y, side);
				line(pooled(headerLine, drawn * 2 + 1, items, WidgetType.RECTANGLE), x + width - side, y + LINE_Y, side);
				drawn++;
			}
		}
		hideFrom(headerText, drawn);
		hideFrom(headerLine, drawn * 2);
	}

	private static void line(Widget line, int x, int y, int width)
	{
		line.setTextColor(LINE_COLOR);
		line.setFilled(true);
		place(line, x, y, width, 1);
		line.setHidden(width <= 0);
	}

	/** The title's width in its font; a fair guess before the font is loaded. */
	private static int textWidth(Widget text, String plain)
	{
		FontTypeFace font = text.getFont();
		return font != null ? font.getTextWidth(plain) : plain.length() * 7;
	}

	/** The game's colours for coin stacks: yellow below 100k, white below 10m, green from 10m. */
	static Color coinColor(long gp)
	{
		return gp < 100_000 ? Color.YELLOW : gp < 10_000_000 ? Color.WHITE : new Color(0x00ff80);
	}

	private static Widget pooled(List<Widget> pool, int i, Widget parent, int type)
	{
		if (i < pool.size())
		{
			return pool.get(i);
		}
		Widget w = parent.createChild(-1, type);
		pool.add(w);
		return w;
	}

	private static void place(Widget w, int x, int y, int width, int height)
	{
		w.setOriginalX(x);
		w.setOriginalY(y);
		w.setOriginalWidth(width);
		w.setOriginalHeight(height);
		w.setHidden(false);
		w.revalidate();
	}

	private static void hideFrom(List<Widget> pool, int from)
	{
		for (int i = from; i < pool.size(); i++)
		{
			pool.get(i).setHidden(true);
		}
	}

	/** Right of the bank's tutorial button, in the title bar. */
	private Widget createButton(Runnable onClick)
	{
		Widget tutorial = client.getWidget(InterfaceID.Bankmain.BANK_TUT);
		if (tutorial == null || tutorial.getParent() == null)
		{
			return null;
		}
		int size = tutorial.getOriginalHeight();
		int x = tutorial.getXPositionMode() == WidgetPositionMode.ABSOLUTE_RIGHT
			? tutorial.getOriginalX() - size - BUTTON_GAP
			: tutorial.getOriginalX() + tutorial.getOriginalWidth() + BUTTON_GAP;

		// The plugin's coin pile at its own pixels (never scaled), centred in
		// a square the size of the tutorial button.
		BankButtonIcon icon = BankButtonIcon.fitting(size);
		int inset = Math.max(0, (size - icon.getSize()) / 2);
		Widget w = tutorial.getParent().createChild(-1, WidgetType.GRAPHIC);
		w.setSpriteId(icon.getSpriteId());
		w.setOriginalWidth(icon.getSize());
		w.setOriginalHeight(icon.getSize());
		w.setXPositionMode(tutorial.getXPositionMode());
		w.setYPositionMode(tutorial.getYPositionMode());
		w.setOriginalX(tutorial.getXPositionMode() == WidgetPositionMode.ABSOLUTE_CENTER ? x : x + inset);
		w.setOriginalY(tutorial.getYPositionMode() == WidgetPositionMode.ABSOLUTE_CENTER
			? tutorial.getOriginalY() : tutorial.getOriginalY() + inset);
		w.setName("<col=ff9040>" + Names.DISPLAY + "</col>");
		w.setAction(0, "Show");
		w.setHasListener(true);
		w.setNoClickThrough(true);
		w.setOpacity(isOpen() ? 0 : BUTTON_DIM);
		w.setOnMouseOverListener((JavaScriptCallback) e -> w.setOpacity(0));
		w.setOnMouseLeaveListener((JavaScriptCallback) e -> w.setOpacity(isOpen() ? 0 : BUTTON_DIM));
		w.setOnOpListener((JavaScriptCallback) e -> onClick.run());
		w.revalidate();
		return w;
	}

	/** Hides every widget this plugin added to the bank: the titles, their lines and the button. */
	private void removeWidgets()
	{
		hideFrom(headerText, 0);
		hideFrom(headerLine, 0);
		for (Widget w : buttonsInBank())
		{
			w.setHidden(true);
		}
		if (button != null)
		{
			button.setHidden(true);
			button = null;
		}
	}

	/** Keep / Sell anyway on items in the view. */
	void onMenuEntryAdded(MenuEntryAdded event, Actions actions)
	{
		if (event.getActionParam1() != InterfaceID.Bankmain.ITEMS || !"Examine".equals(event.getOption()) || !isOpen())
		{
			return;
		}
		Widget container = client.getWidget(InterfaceID.Bankmain.ITEMS);
		Widget item = container == null ? null : container.getChild(event.getActionParam0());
		if (item == null || item.getItemId() <= 0)
		{
			return;
		}
		int id = itemManager.canonicalize(item.getItemId());
		String target = event.getTarget();

		if (actions.isKept(id))
		{
			addEntry("Sell anyway", target, () -> actions.sellAnyway(id));
		}
		if (actions.isSellable(id))
		{
			addEntry("Keep", target, () -> actions.keepAll(id));
		}
	}

	private void addEntry(String option, String target, Runnable onClick)
	{
		client.getMenu().createMenuEntry(-1)
			.setOption(option)
			.setTarget(target)
			.setType(MenuAction.RUNELITE)
			.onClick(e -> onClick.run());
	}

	/** What the menu entries do; the plugin answers. */
	interface Actions
	{
		boolean isSellable(int itemId);

		boolean isKept(int itemId);

		void keepAll(int itemId);

		void sellAnyway(int itemId);
	}
}
