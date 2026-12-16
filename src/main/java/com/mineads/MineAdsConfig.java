package com.mineads;

import java.util.List;

/** Plain data object mapped from config/mineads.json. */
public final class MineAdsConfig {
	public boolean enabled = true;
	/** Seconds between messages. */
	public int intervalSeconds = 300;
	/** Pick a random message each time instead of cycling in order. */
	public boolean random = false;
	/** Only broadcast when at least one player is online. */
	public boolean requirePlayers = true;
	/** Prepended to every message. Supports &amp; colour codes. */
	public String prefix = "&6[Ad] &r";
	/** Each entry is one broadcast. Supports &amp; colour codes (&a, &l, &r, ...). */
	public List<String> messages = List.of(
		"&eWelcome to the server! Be kind and have fun.",
		"&bNeed help? Ask in chat!"
	);
}
