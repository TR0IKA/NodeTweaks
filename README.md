# NodeTweaks

[English](README.md) | [Русский](README.ru.md)

A client-side Fabric mod for Minecraft Java 1.21.11 that automates routine actions: fighting, eating, chatting, farming and staying active while AFK. It has its own interface with three themes, profiles, rebindable hotkeys and a built-in editor for making your own toggle panel.

Version 3.0.0. Authors: Troika, Claude Sonnet 5.5.

NodeTweaks was previously called Nodevin AFK. On first launch the old settings folder `config/nodevinafk` is copied to `config/nodetweaks`; remove the old `nodevinafk-*.jar` from `mods`.

## Requirements

- Minecraft Java Edition 1.21.11
- Fabric Loader 0.18 or newer
- Fabric API
- Java 21
- Mod Menu (optional, the menu also opens with a hotkey)

Put `nodetweaks-<version>.jar` into the `mods` folder.

## Opening the menu

Press **Right Shift**, or open the mod's settings from Mod Menu. Everything is configured from there; no commands are needed.

## Modules

| Section | Modules |
|---|---|
| Combat | **Auto Attack**: target categories, entity whitelist and blacklist, friends list, reach and cooldown handling, optional crits, weapon switching and aiming, camera turn on hit |
| Protection | **Auto Shield**, **Auto Totem**, **Auto Armor**, **Guard** (stop or leave the server at low health or when a stranger gets close) |
| Food | **Auto Food** (one chosen item, hunger threshold on a drumstick bar), **Auto Heal** |
| Movement | **Auto Jump**, **Auto Look**, **Auto Sprint** |
| Farming | **Auto Mine**, **Auto Use**, **Auto Fish** |
| Chat | **Auto Chat**, **Auto Reply** (answers when your name is mentioned) |
| Anti-AFK | **Anti-AFK Studio**, **Anti-AFK Quick** |
| Games | **Minesweeper**, **Clicker**, **2048**, **Reaction test** |

A few details that are easy to miss:

- Auto Attack only hits hostile mobs by default, and by default only the one under your crosshair (switchable; with aiming on, the camera turns to the target first). Targets standing in pits or on farms are detected even when only their feet are visible. The blacklist always wins over the whitelist.
- Auto Food eats only the item you picked. If it is not in the inventory, nothing happens and no other food is used.
- Auto Food and Auto Heal take priority over Auto Attack, Auto Mine and Auto Use, which pause while the player is eating. This also works while a shield is raised.
- Auto Shield raises the shield only when a hit is likely: an arrow or fireball on a collision course or a skeleton drawing a bow at you. It lowers the shield at the moment you attack.
- Module on/off states are not saved between launches, so the mod never starts acting by itself.

## Hotkeys

| Key | Action |
|---|---|
| Right Shift | Open the menu |
| Y | Open the Anti-AFK window |
| End | Panic: turn every module off |
| K / J / H / P | Auto Attack / Auto Chat / Auto Food / Anti-AFK Quick |

All of these can be changed or cleared on the Keys page. Other modules have no key until you assign one. The mod warns you when a key is already used by another module or by the game.

## Anti-AFK Studio

Studio is an editor where you build your own window out of toggles, buttons, sliders, text, images and separators. A toggle can control any module or any Anti-AFK action you created; a slider can control a number such as the attack interval or the food threshold.

- **Actions** are the things Anti-AFK does: swing, look around, jump, sneak, step, click, change hotbar slot or send a chat message, each with its own interval, random spread and icon.
- **Icons** can be any Minecraft item or your own PNG/JPG/GIF placed in `config/nodetweaks/images/`. Pictures are drawn smoothly; pixelation is a separate per-picture option with an adjustable pixel size.
- **Games** can be added to the window as elements, so you can play next to your toggles.
- The finished window opens with the **Y** key and contains only what you added.
- The window is opened only with its hotkey (or from the menu); it is not drawn over the game.

## Themes and profiles

Three themes: **Minimalism** (dark, with an accent colour of your choice), **Frosted Glass** (tinted translucent panels over the game, with adjustable opacity and colour; it tints rather than blurs) and **Minecraft**. Profiles store every module setting, the theme, the accent colour and the hotkeys, and can be exported and imported through the clipboard. A profile can be linked to a server address and switches automatically when you join it.

## Menus and automation

Modules keep working while the mod's own windows (main menu, Studio, the Anti-AFK window) are open. Holding the mining button with a window open is done manually on the block under the crosshair.

## Games

The **Games** page has Minesweeper (hold a cell to place a flag — the hold time is adjustable — or use the Flag mode button; animated, with drawn flags and mines), a Clicker (with upgrades and idle income), 2048 and a reaction test. Any game can be added to the Studio window. Statistics and progress are stored in `config/nodetweaks/games.json`, so they survive restarts, profile switches and mod updates.

## Files

Everything lives in `config/nodetweaks/`:

- `profiles/<name>.json`: one file per profile
- `meta.json`: the active profile and server links
- `games.json`: game statistics and progress
- `images/`: pictures for Studio

If a file cannot be read, it is renamed to `*.broken-<time>` and defaults are loaded instead of crashing.

## Building

The project builds with Gradle 9.2 or newer on JDK 21:

```
gradle build
```

The jar ends up in `build/libs/`. The GitHub Actions workflow in `.github/workflows/build.yml` does the same on every push; download the result from the run's Artifacts.

Dependency versions are in `gradle.properties`. If a version is reported missing, take the current one from https://fabricmc.net/develop.

## Versioning

Small changes bump the third number, medium ones the second, large ones the first.

## A note on servers

Many servers forbid automation or limit it. You are responsible for following the rules of the servers you play on.

## License

MIT, see `LICENSE`.
