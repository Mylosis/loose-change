package com.loosechange;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class LooseChangePluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(LooseChangePlugin.class);
		RuneLite.main(args);
	}
}
