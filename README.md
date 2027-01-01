# NodeTweaks

**Version:** 3.5.0

[English](README.md) | [Русский](README.ru.md)

**NodeTweaks** is a client-side utility and automation mod for Minecraft Java Edition, built with Fabric. It brings together configurable gameplay modules, AFK tools, chat automation, farming helpers, interface customization, a visual editor, and mini-games.

[CurseForge Page](https://www.curseforge.com/minecraft/mc-mods/nodetweaks)
## Contents

- [Requirements](#requirements)
- [Opening the Menu](#opening-the-menu)
- [Modules](#modules)
- [Module Behavior](#module-behavior)
- [GhostBlocks](#ghostblocks)
- [Hotkeys](#hotkeys)
- [Quick Actions](#quick-actions)
- [Anti-AFK Studio](#anti-afk-studio)
- [Themes and Profiles](#themes-and-profiles)
- [Menus and Automation](#menus-and-automation)
- [Mini-Games](#mini-games)
- [Configuration Files](#configuration-files)
- [Server Compatibility](#server-compatibility)
- [License](#license)

## Requirements

**Required:**

- [Minecraft Java Edition 26.2](https://www.minecraft.net/)
- [Fabric Loader 0.19.0+](https://fabricmc.net/use/installer/)
- [Fabric API 0.161.1+26.2](https://modrinth.com/mod/fabric-api)
- [Java 25+](https://adoptium.net/temurin/releases/?version=25)

**Optional:**

- [Mod Menu 20.0.3+](https://modrinth.com/mod/modmenu) — optional integration. NodeTweaks can also open its menu with **Right Shift**.

Make sure you download the Fabric versions for Minecraft 26.2.

This branch is the Minecraft **26.2** version. For Minecraft **1.21.11** use the `mc1.21.11` file from [Releases](https://github.com/TR0IKA/NodeTweaks/releases).

## Opening the Menu

Press **Right Shift** to open the main menu. You can also open the mod's settings through Mod Menu. All modules and settings are managed through the interface; no commands are required.

## Modules

| Section | Modules |
|---|---|
| **PvP** | Aim Assist, Shield Breaker, Auto Mace, Auto Shield, Auto Totem, Sprint Reset, Target HUD |
| **PvE** | Auto Attack with target categories, whitelist and blacklist, friends list, critical-hit options, weapon switching, smooth aiming, and camera turn on hit |
| **Survival** | Auto Food, Auto Heal, Auto Armor, Guard |
| **Farming** | Auto Plant, Auto Harvest, Auto Shear, Auto Mine, Auto Use, Auto Fish, Auto Vault |
| **Movement** | Auto Jump, Auto Look, Auto Sprint, Auto Walk |
| **Tweaks** | Auto Tool, Auto Refill, Auto Respawn, Night Vision, Info HUD, Armor HUD |
| **GhostBlocks** | GhostBlocks |
| **Chat** | Auto Chat, Auto Reply |
| **Anti-AFK** | Anti-AFK Studio, Anti-AFK Quick |
| **Games** | Minesweeper, Clicker, 2048, Reaction Test |

## Module Behavior

- **Auto Attack** targets hostile mobs by default and, by default, attacks the entity under the crosshair. The crosshair-only target option can be changed. When aiming is enabled, the camera turns toward the selected target first. Targets in pits or on farms can still be detected when only their feet are visible.
- **Whitelist and blacklist:** the lists let you control which entities can be targeted. The blacklist always takes priority over the whitelist.
- **Auto Food** uses only the food item selected in its settings. If that item is not in the inventory, the module does nothing and does not choose another food.
- **Auto Food and Auto Heal** take priority over Auto Attack, Auto Mine, and Auto Use. Those modules pause while the player is eating. This priority also applies while a shield is raised.
- **Auto Shield** raises the shield when a hit is likely, such as when an arrow or fireball is on a collision course or a skeleton is aiming at the player. It lowers the shield when the player attacks.
- **Camera turn on hit** can be configured with a direction from 0° to 360°, a turn distance of up to 360°, and separate random spread values for direction and distance.
- **Spear Lunge** selects a spear with the Lunge enchantment. It warns when hunger is too low for the enchantment to work and performs the jab in two steps for more reliable behavior on servers.
- Enabled modules are remembered and restored after you join a world. This can be turned off in the settings.
- **Auto Vault** inserts a trial key when the vault under your crosshair displays the item you chose. Ominous vaults use an ominous key. In vanilla the displayed item is cosmetic and does not change the reward or your odds; this only matters on servers that hand out the displayed item.

## GhostBlocks

A separate **GhostBlocks** menu for blocks that exist only on your client:

- place a ghost block with the normal “use” click, using the block in your hand or one picked in the menu;
- remove a block on your side with the normal “attack” click;
- restore everything with **Reset all**;
- optional hotkeys to toggle the mode, place, break and reset.

Nothing is sent to the server, so other players see no change. While the mode is on, block clicks are intercepted (chests and doors won’t open). Ghost blocks disappear when you change dimension or leave the world, and may be overwritten when the server updates that spot. Block entity contents, such as sign text, may not be shown again after a reset. Standing on a ghost block on a server can pull you back or get you kicked.

## Hotkeys

Default hotkeys:

| Key | Action |
|---|---|
| **Right Shift** | Open the main menu |
| **Y** | Open the Anti-AFK Studio window |
| **End** | Panic action: turn every module off |
| **K** | Toggle Auto Attack |
| **J** | Toggle Auto Chat |
| **H** | Toggle Auto Food |
| **P** | Toggle Anti-AFK Quick |

You can change or clear these bindings in **Settings → Keys**. Other modules do not have a default hotkey until you assign one. NodeTweaks warns you if a key is already assigned to another module or used by the game.

## Quick Actions

Quick actions are available for:

- Ender Pearls
- Wind Charges
- Firework Rockets
- Splash Potions
- Spear Lunge

Each action can be assigned its own key in **PvP → Quick Actions** or **Settings → Keys**. When used, the mod selects the required hotbar item, performs the action, and returns to the previous slot.

## Anti-AFK Studio

Anti-AFK Studio is a visual editor for building a custom window from toggles, buttons, sliders, text, images, and separators.

- **Controls:** toggles can control modules or custom AFK actions. Sliders can adjust numeric settings, such as an action interval or a food threshold.
- **Actions:** swing, look around, jump, sneak, step, click, change the selected hotbar slot, or send a chat message. Each action can have its own interval, random spread, and icon.
- **Icons and images:** use Minecraft item icons or your own PNG, JPG, and GIF files placed in `config/nodetweaks/images/`.
- **Image appearance:** images are rendered smoothly. Pixelation is available as a separate per-image option with an adjustable pixel size.
- **Mini-games:** add supported mini-games to the Studio window and use them alongside your controls.
- **Opening the window:** press **Y**. The window contains only the elements you added.

The Studio window is opened with its hotkey or from the mod menu. It is not permanently drawn over the game.

## Themes and Profiles

NodeTweaks includes three interface themes:

- **Minimalism:** a dark interface with a customizable accent color.
- **Frosted Glass:** tinted translucent panels displayed over the game, with adjustable opacity and color. This theme applies a tint; it does not blur the game.
- **Minecraft:** an interface styled after Minecraft.

Profiles can store module settings, the selected theme, accent color, and hotkeys. You can export and import profiles through the clipboard. A profile can also be linked to a server address and selected automatically when you join that server.

## Menus and Automation

Modules continue working while NodeTweaks windows are open, including the main menu, Studio, and the Anti-AFK window.

When a NodeTweaks window is open, mining a block under the crosshair requires holding the mining button manually.

## Mini-Games

The **Games** section includes:

- **Minesweeper:** place a flag by holding a cell (the hold duration is configurable) or by enabling Flag mode. The game includes animated cells, flags, and mines.
- **Clicker:** includes upgrades and idle income.
- **2048**
- **Reaction Test**

Any supported game can also be added as an element in the Studio window.

Game statistics and progress are stored in `config/nodetweaks/games.json`. They remain available after restarts, profile switches, and mod updates.

## Configuration Files

All NodeTweaks files are stored in:

`config/nodetweaks/`

| Path | Description |
|---|---|
| `profiles/<name>.json` | Individual profile settings |
| `meta.json` | Active profile and server profile links |
| `games.json` | Mini-game statistics and progress |
| `images/` | Custom images used in Studio |

If a configuration file cannot be read, NodeTweaks renames it with a `.broken-<time>` suffix and loads default settings instead of crashing.

## Server Compatibility

NodeTweaks is a client-side mod. Some features may depend on server behavior, and many servers restrict or prohibit automation. You are responsible for following the rules of the servers you play on.

## Authors

- Troika
- Claude Sonnet 5.5
- Claude Sonnet 5.6

## License

This project is distributed under the [MIT License](LICENSE).
