# MineAds

A server-side Fabric mod that broadcasts messages to chat on a fixed interval and greets players when they join. Use it for announcements, tips, rules reminders, or ads. The config file is hot-reloaded, so you can edit it without restarting the server.

## Requirements

- Minecraft 26.4
- Fabric Loader 0.20.1 or newer
- Fabric API
- Java 25 or newer

## Installation

1. Build the jar (see below) or take `mineads-1.0.0.jar` from `build/libs/`.
2. Put it in your server's `mods/` folder, next to Fabric API.
3. Start the server. A default config is created at `config/mineads.json`.

## Configuration

`config/mineads.json`:

```json
{
  "enabled": true,
  "intervalSeconds": 300,
  "random": false,
  "requirePlayers": true,
  "prefix": "&6[Ad] &r",
  "messages": [
    "&eWelcome to the server! Be kind and have fun.",
    "&bNeed help? Ask in chat!"
  ],
  "welcomeMessage": [
    "&6&lWelcome to the server!",
    "&eBe kind and have fun.",
    "&7Read the rules at &bhttps://example.com/rules"
  ]
}
```

| Option | Default | Description |
| --- | --- | --- |
| `enabled` | `true` | Turn broadcasting on or off. |
| `intervalSeconds` | `300` | Seconds between messages. |
| `random` | `false` | Pick a random message each time instead of cycling in order. |
| `requirePlayers` | `true` | Only broadcast when at least one player is online. |
| `prefix` | `&6[Ad] &r` | Text prepended to every message. |
| `messages` | two examples | The list of messages to broadcast. |
| `welcomeMessage` | three example lines | Lines shown to a player when they join. Use `[]` to turn it off. |

### Welcome message

Each string in `welcomeMessage` is one line, sent only to the player who joined. Use `""` for a blank line. The `prefix` is not added, and `enabled` does not affect it.

If your config has no `welcomeMessage` key, the example lines are used. Replace them with your own, or set `[]`.

### Commands

| Command | Description |
| --- | --- |
| `/motd` | Shows the welcome message again, only to whoever ran it. Works for all players and the server console. |

### Links

`http://` and `https://` URLs in `messages` and `welcomeMessage` are underlined and clickable. Leave a space between a URL and a following colour code, or the code is treated as part of the URL.

### Colour codes

Use `&` followed by a Minecraft formatting code in `prefix`, `messages` and `welcomeMessage`. Codes are case-insensitive.

| Code | Effect | Code | Effect |
| --- | --- | --- | --- |
| `&0` | Black | `&8` | Dark gray |
| `&1` | Dark blue | `&9` | Blue |
| `&2` | Dark green | `&a` | Green |
| `&3` | Dark aqua | `&b` | Aqua |
| `&4` | Dark red | `&c` | Red |
| `&5` | Dark purple | `&d` | Light purple |
| `&6` | Gold | `&e` | Yellow |
| `&7` | Gray | `&f` | White |
| `&k` | Obfuscated (scrambled) | `&n` | Underline |
| `&l` | Bold | `&o` | Italic |
| `&m` | Strikethrough | `&r` | Reset all colour and formatting |

A colour code only changes the colour. Earlier formats such as bold stay on until you use `&r`. Each message and welcome line starts with default formatting.

### Hot reload

The config file is checked about once per second. If you save a valid change, it is applied right away. If the file is invalid, the error is logged and the previous settings stay active.

## Building

```sh
./gradlew build
```

On Windows, use `gradlew.bat build`. The jar is written to `build/libs/`.

## License

MIT
