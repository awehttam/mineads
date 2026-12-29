package com.mineads;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MineAds implements ModInitializer {
	public static final String MOD_ID = "mineads";
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Pattern URL = Pattern.compile("https?://[^\\s]+");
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
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendWelcome(handler.getPlayer()::sendSystemMessage));
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("motd").executes(context -> showMotd(context.getSource()))));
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

	/** Handles /motd: shows the welcome message to whoever ran it (player or console). */
	private int showMotd(CommandSourceStack source) {
		if (config.welcomeMessage == null || config.welcomeMessage.isEmpty()) {
			source.sendSystemMessage(Component.literal("No welcome message is set."));
			return 0;
		}
		sendWelcome(source::sendSystemMessage);
		return 1;
	}

	/** Sends the welcome lines to one recipient. Each line starts with default formatting. */
	private void sendWelcome(Consumer<Component> recipient) {
		if (config.welcomeMessage == null) {
			return;
		}
		for (String line : config.welcomeMessage) {
			if (line != null) {
				recipient.accept(parseColors(line));
			}
		}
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

	/** True if the text buffered so far ends in an unfinished URL, so '&' is part of it (e.g. a query string). */
	private static boolean inUrl(StringBuilder buf) {
		int start = 0;
		for (int i = buf.length() - 1; i >= 0; i--) {
			if (Character.isWhitespace(buf.charAt(i))) {
				start = i + 1;
				break;
			}
		}
		String token = buf.substring(start);
		return token.startsWith("http://") || token.startsWith("https://");
	}

	/** Appends text, turning any http(s) URLs into underlined, clickable components. */
	private static void appendText(MutableComponent result, String text, Style style) {
		Matcher m = URL.matcher(text);
		int last = 0;
		while (m.find()) {
			String url = m.group();
			// Don't swallow trailing sentence punctuation.
			while (url.length() > 1 && ".,;:!?)".indexOf(url.charAt(url.length() - 1)) >= 0) {
				url = url.substring(0, url.length() - 1);
			}
			URI uri;
			try {
				uri = URI.create(url);
			} catch (IllegalArgumentException e) {
				continue;
			}
			if (m.start() > last) {
				result.append(Component.literal(text.substring(last, m.start())).setStyle(style));
			}
			result.append(Component.literal(url).setStyle(style.withClickEvent(new ClickEvent.OpenUrl(uri)).withUnderlined(true)));
			last = m.start() + url.length();
		}
		if (last < text.length()) {
			result.append(Component.literal(text.substring(last)).setStyle(style));
		}
	}

	/** Converts '&' colour/format codes into a styled Component. */
	static Component parseColors(String text) {
		MutableComponent result = Component.empty();
		Style style = Style.EMPTY;
		StringBuilder buf = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '&' && i + 1 < text.length() && !inUrl(buf)) {
				ChatFormatting fmt = ChatFormatting.getByCode(Character.toLowerCase(text.charAt(i + 1)));
				if (fmt != null) {
					if (!buf.isEmpty()) {
						appendText(result, buf.toString(), style);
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
			appendText(result, buf.toString(), style);
		}
		return result;
	}
}
