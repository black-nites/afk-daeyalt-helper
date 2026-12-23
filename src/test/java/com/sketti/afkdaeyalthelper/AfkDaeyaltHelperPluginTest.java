package com.sketti.afkdaeyalthelper;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class AfkDaeyaltHelperPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(AfkDaeyaltHelperPlugin.class);
		RuneLite.main(args);
	}
}
