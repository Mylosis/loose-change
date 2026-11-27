package com.loosechange;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.client.game.SpriteOverride;

/**
 * The bank button's icon: the plugin's own coin pile, given to the game as
 * sprites under ids of our own, drawn at two sizes so it's never scaled. The button uses the
 * biggest that fits beside the bank's tutorial button.
 */
@Getter
@RequiredArgsConstructor
enum BankButtonIcon implements SpriteOverride
{
	LARGE(-27_402, "bank_button_24.png", 24),
	/** The sidebar icon's pixels. */
	SMALL(-27_401, "bank_button_16.png", 16);

	/** Negative, so it can't be a game sprite. */
	private final int spriteId;
	private final String fileName;
	/** Width and height in pixels. */
	private final int size;

	/** Whether a widget's sprite is one of these: a bank button this plugin made. */
	static boolean isOurs(int spriteId)
	{
		for (BankButtonIcon icon : values())
		{
			if (icon.spriteId == spriteId)
			{
				return true;
			}
		}
		return false;
	}

	/** The biggest icon no taller than {@code room}, or the small one if none is. */
	static BankButtonIcon fitting(int room)
	{
		return room >= LARGE.size ? LARGE : SMALL;
	}
}
