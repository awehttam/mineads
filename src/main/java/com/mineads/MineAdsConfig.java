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
	/** Lines sent only to a player when they join. Supports &amp; colour codes and URLs. Empty list = off. */
	public List<String> welcomeMessage = List.of(
		"&6&lWelcome to the server!",
		"&eBe kind and have fun.",
		"&7Read the rules at &bhttps://example.com/rules"
	);
}
