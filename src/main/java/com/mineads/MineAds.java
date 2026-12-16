package com.mineads;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class MineAds implements ModInitializer {
	public static final String MOD_ID = "mineads";
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	/** How often (ticks) the config file is checked for changes. */
	private static final int CONFIG_CHECK_TICKS = 20;

	private final Path configPath = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json");

	private MineAdsConfig config = new MineAdsConfig();
	private long lastModified = Long.MIN_VALUE;
	private long lastSize = -1;

	private long ticksUntilNext;
	private int nextIndex;
	private int checkCounter;

	@Override
	public void onInitialize() {
		loadConfig(true);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> resetTimer());
		ServerTickEvents.END_SERVER_TICK.register(this::onTick);
	}

	private void onTick(MinecraftServer server) {
		if (++checkCounter >= CONFIG_CHECK_TICKS) {
			checkCounter = 0;
			loadConfig(false);
		}

		if (!config.enabled || config.messages == null || config.messages.isEmpty()) {
			return;
		}
		if (--ticksUntilNext > 0) {
			return;
		}
		resetTimer();

		if (config.requirePlayers && server.getPlayerList().getPlayerCount() == 0) {
			return;
		}

		List<String> messages = config.messages;
		int index = config.random
			? ThreadLocalRandom.current().nextInt(messages.size())
			: nextIndex++ % messages.size();
		String text = (config.prefix == null ? "" : config.prefix) + messages.get(index);
		server.getPlayerList().broadcastSystemMessage(parseColors(text), false);
	}

	private void resetTimer() {
		ticksUntilNext = Math.max(1, config.intervalSeconds) * 20L;
	}

	/** Reloads the config if the file changed (or on first call). Invalid files keep the previous config. */
	private void loadConfig(boolean force) {
		try {
			if (!Files.exists(configPath)) {
				Files.writeString(configPath, GSON.toJson(new MineAdsConfig()));
				LOGGER.info("Created default config at {}", configPath);
				force = true;
			}
			long modified = Files.getLastModifiedTime(configPath).toMillis();
			long size = Files.size(configPath);
			if (!force && modified == lastModified && size == lastSize) {
				return;
			}
			lastModified = modified;
			lastSize = size;

			MineAdsConfig loaded = GSON.fromJson(Files.readString(configPath), MineAdsConfig.class);
			if (loaded == null) {
				throw new JsonParseException("file is empty");
			}
			boolean intervalChanged = loaded.intervalSeconds != config.intervalSeconds;
			config = loaded;
			if (intervalChanged || ticksUntilNext <= 0) {
				resetTimer();
			}
			if (nextIndex >= Math.max(1, config.messages == null ? 1 : config.messages.size())) {
				nextIndex = 0;
			}
			LOGGER.info("Loaded config: {} message(s), every {}s, enabled={}",
				config.messages == null ? 0 : config.messages.size(), config.intervalSeconds, config.enabled);
		} catch (IOException | JsonParseException e) {
			LOGGER.error("Could not load {} - keeping previous settings: {}", configPath, e.toString());
		}
	}

	/** Converts '&' colour/format codes into a styled Component. */
	static Component parseColors(String text) {
		MutableComponent result = Component.empty();
		Style style = Style.EMPTY;
		StringBuilder buf = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '&' && i + 1 < text.length()) {
				ChatFormatting fmt = ChatFormatting.getByCode(Character.toLowerCase(text.charAt(i + 1)));
				if (fmt != null) {
					if (!buf.isEmpty()) {
						result.append(Component.literal(buf.toString()).setStyle(style));
						buf.setLength(0);
					}
					style = fmt == ChatFormatting.RESET ? Style.EMPTY : style.applyFormat(fmt);
					i++;
					continue;
				}
			}
			buf.append(c);
		}
		if (!buf.isEmpty()) {
			result.append(Component.literal(buf.toString()).setStyle(style));
		}
		return result;
	}
}
