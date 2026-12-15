# NodeTweaks

[English](README.md) | [Русский](README.ru.md)

A client-side Fabric mod for Minecraft Java 1.21.11 that automates routine actions: fighting, eating, chatting, farming and staying active while AFK. It has its own interface with three themes, profiles, rebindable hotkeys and a built-in editor for making your own toggle panel.

Version 3.3.0. Authors: Troika, Claude Sonnet 5.5.

## What's new

### 3.3.0

- **English interface:** the mod follows the game language (Russian, Ukrainian, Belarusian and Kazakh give Russian, everything else English). You can also pick the language in Settings → Look.
- **Camera turn on hit, redone:** choose any direction from 0° to 360° on a circle that shows where the camera will go, set how far to turn (up to 360°), and add a random spread for the direction and for the distance, both in degrees. Maximum turn speed is much higher.
- **Freelook fix:** if another mod such as Freelook takes over the camera, the turn and Aim Assist cancel themselves instead of spinning the camera until you leave Freelook.
- **Spear lunge:** now picks a spear with the Lunge enchantment, warns when hunger is 6 or lower (Lunge does not work then) and performs the jab in two steps, which is more reliable on servers.

### 3.2.0

- **Rebuilt menu:** every module has a card with a switch at the top, settings are grouped with plain explanations underneath, and long tab rows wrap on narrow screens.
- **Quick action keys:** ender pearl, wind charge, firework, splash potion and spear lunge. Each action has its own key (PvP → Quick actions, or Settings → Keys). The mod takes the item from the hotbar, uses it and returns your slot.
- **Readability fixes:** HUD text has a backing plate and the HUD blocks no longer overlap each other. Dark text no longer gets a shadow. Studio windows switch to dark text on light backgrounds. Frosted glass can no longer be made too transparent to read. Long labels, titles and words are trimmed or wrapped instead of running off the edge.

### 3.1.1

- **Camera turn on hit** now works smoothly, every frame, and also on your own manual hits (can be turned off in the camera settings).

### 3.1.0

- **Enabled modules are remembered** and turn back on when you join a world.
- **Auto Plant** now plants the crop you pick, only when it is in your hand and you look at farmland (soul sand for nether wart).
- **Auto Harvest** and **Auto Shear** work on whatever you are looking at.
- **Auto Mace:** hits with a mace from the hotbar while you fall.
- **Armor HUD:** armor and held item durability on screen.
- **Aim Assist** and **Shield Breaker** were reworked and are more reliable. Aim Assist shows its current target on screen.
- Studio images draw faster, with a quality setting in Settings → Look.
- Dark text no longer blends with its shadow on light backgrounds.
- Entries in the PvE whitelist, blacklist and friends lists can be removed by tapping the card, and a list can be cleared at once.

### 3.0.0

- **New menu:** PvP, PvE, Survival, Farming, Movement, Tweaks, Chat, Anti-AFK, Games and Settings sections. Modules on the home page are grouped by section.
- **Smooth aiming:** the camera turns every frame without jerks. The new Aim Assist module turns it while you attack.
- **PvP:** Shield Breaker, Sprint Reset, Target HUD.
- **Farming:** Auto Plant, Auto Harvest, Auto Shear.
- **Tweaks:** Auto Tool, Auto Refill, Auto Respawn, Night Vision, Info HUD, and Auto Walk in Movement.

## Requirements

- Minecraft Java Edition 1.21.11
- Fabric Loader 0.18 or newer
- Fabric API
- Java 21
- Mod Menu (optional, the menu also opens with a hotkey)

## Opening the menu

Press **Right Shift**, or open the mod's settings from Mod Menu. Everything is configured from there; no commands are needed.

## Modules

| Section | Modules |
|---|---|
| PvP | **Aim Assist** (smooth aiming: angle, reach, speed, softness), **Shield Breaker** (disables shields with an axe), **Auto Mace**, **Auto Shield**, **Auto Totem**, **Sprint Reset**, **Target HUD** |
| PvE | **Auto Attack**: target categories, whitelist and blacklist, friends, crits, weapon switching, smooth aiming, camera turn on hit |
| Survival | **Auto Food**, **Auto Heal**, **Auto Armor**, **Guard** |
| Farming | **Auto Plant**, **Auto Harvest**, **Auto Shear**, **Auto Mine**, **Auto Use**, **Auto Fish** |
| Movement | **Auto Jump**, **Auto Look**, **Auto Sprint**, **Auto Walk** |
| Tweaks | **Auto Tool**, **Auto Refill**, **Auto Respawn**, **Night Vision**, **Info HUD**, **Armor HUD** |
| Chat | **Auto Chat**, **Auto Reply** |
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

All of these can be changed or cleared in Settings → Keys. Other modules have no key until you assign one. The mod warns you when a key is already used by another module or by the game.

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

## A note on servers

Many servers forbid automation or limit it. You are responsible for following the rules of the servers you play on.

## License

MIT, see `LICENSE`.
