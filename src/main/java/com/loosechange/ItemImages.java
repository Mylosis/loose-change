package com.loosechange;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import net.runelite.api.Constants;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.AsyncBufferedImage;

/**
 * The sidebar's item images, kept here and drawn a few at a time.
 *
 * <p>ItemManager keeps only 128 item images and draws each missing one on the
 * client thread, all in the same frame. Entire Bank has hundreds of rows, so
 * every rebuild of the panel (a tab, a grouping, a deposit) drew them all again
 * and froze the game for many seconds, holding up anything else waiting on the
 * client thread, such as Show in Bank. Here an image is drawn once per item and
 * stack size and kept, and the missing ones are drawn within a small time budget
 * each frame, top rows first.
 */
final class ItemImages
{
	/** More than a full bank's stacks, at 36 x 32 x 4 bytes each (about 7 MB). */
	private static final int KEEP = 1600;
	/** Client thread time spent drawing images each frame. */
	private static final long FRAME_BUDGET_NANOS = TimeUnit.MILLISECONDS.toNanos(3);

	private final ItemManager itemManager;
	private final ClientThread clientThread;

	private final Map<Long, AsyncBufferedImage> kept = new LinkedHashMap<Long, AsyncBufferedImage>(256, 0.75f, true)
	{
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, AsyncBufferedImage> eldest)
		{
			return size() > KEEP;
		}
	};
	private final ArrayDeque<Request> waiting = new ArrayDeque<>();
	private boolean draining;

	private static final class Request
	{
		final int itemId;
		final int quantity;
		final boolean stackable;
		final AsyncBufferedImage image;

		Request(int itemId, int quantity, boolean stackable, AsyncBufferedImage image)
		{
			this.itemId = itemId;
			this.quantity = quantity;
			this.stackable = stackable;
			this.image = image;
		}
	}

	ItemImages(ItemManager itemManager, ClientThread clientThread)
	{
		this.itemManager = itemManager;
		this.clientThread = clientThread;
	}

	/** The item's image; blank until drawn, then filled in. Any thread. */
	synchronized AsyncBufferedImage get(int itemId, int quantity, boolean stackable)
	{
		long key = ((long) itemId << 33) | ((long) quantity << 1) | (stackable ? 1 : 0);
		AsyncBufferedImage image = kept.get(key);
		if (image == null)
		{
			image = new AsyncBufferedImage(clientThread, Constants.ITEM_SPRITE_WIDTH, Constants.ITEM_SPRITE_HEIGHT,
				BufferedImage.TYPE_INT_ARGB);
			kept.put(key, image);
			waiting.add(new Request(itemId, quantity, stackable, image));
			if (!draining)
			{
				draining = true;
				clientThread.invokeLater(this::draw);
			}
		}
		return image;
	}

	/** Client thread, each frame until none are waiting: draws images until the frame's budget is spent. */
	private boolean draw()
	{
		long end = System.nanoTime() + FRAME_BUDGET_NANOS;
		do
		{
			Request r;
			synchronized (this)
			{
				r = waiting.poll();
				if (r == null)
				{
					draining = false;
					return true;
				}
			}
			AsyncBufferedImage drawn = itemManager.getImage(r.itemId, r.quantity, r.stackable);
			// Drawn already on the client thread; later only if the game isn't ready yet.
			drawn.onLoaded(() ->
			{
				Graphics2D g = r.image.createGraphics();
				g.drawImage(drawn, 0, 0, null);
				g.dispose();
				r.image.loaded();
			});
		}
		while (System.nanoTime() < end);
		synchronized (this)
		{
			if (waiting.isEmpty())
			{
				draining = false;
				return true;
			}
		}
		return false;
	}

	/** Turning off: forget everything, so nothing more is drawn. */
	synchronized void clear()
	{
		kept.clear();
		waiting.clear();
	}
}
