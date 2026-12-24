# Effect Alert (Fabric, Minecraft 1.21.11, client-only)

> **Experimental:** This mod is shared for experimenting and testing. It may have bugs or change; use it at your own risk and back up important worlds.

**[Download the experimental 1.1.0 JAR](https://github.com/kosivskiybatman-glitch/EffectAlert/releases/download/v1.1.0/effect-alert-1.1.0.jar)** from the GitHub release.
The uploaded JAR defaults to warnings for Strength at 10 seconds and Invisibility at 30 seconds. You can customize effects and alert times in Mod Menu or with chat commands.

Effect Alert warns you before vanilla potion effects run out, and when they end.
The current source project defaults to **all effects** at 10 seconds left, except **Invisibility** at 25 seconds left.
You get a countdown in the action bar, one chat line when the warning starts, and a sound.
It only reads your own potion effects, which the game already shows you, so it is not a cheat.

## Install
Requires Minecraft **1.21.11**, Fabric Loader, and Fabric API. Download the JAR above and put it in your Minecraft `mods` folder. Mod Menu is optional and provides the in-game settings screen.

This is an experimental project I'm sharing while experimenting with it. Some code was written with AI assistance and has not been independently reviewed. Download and use it at your own risk.

## Settings
- **Mod Menu** (optional mod): Mods -> Effect Alert -> Config. Page through the effects to toggle each one and set its warning time,
  and on/off for sound, chat and action bar.
- **Commands** (`/effectalert`, or the aliases `/effectallert` and `/ea`):
  - `/effectalert` or `/effectalert list` - show current settings
  - `/effectalert config` - open the settings screen
  - `/effectalert time <effect> <seconds>` - set the warning time (adds the effect if it isn't in the list)
  - `/effectalert enable|disable|remove <effect>`
  - `/effectalert sound|chat|actionbar <true|false>`
  - `/effectalert test` - play a sample alert

  Effect names are the vanilla ones (strength, invisibility, speed, fire_resistance, regeneration...). Tab-complete works.
- Everything is saved in `.minecraft/config/effectalert.json`.

## Build (needs Java 21)
1. Open a terminal in this folder.
2. Run `gradle build`  (or `./gradlew build` if you copy a Gradle wrapper in).
3. Your jar is in `build/libs/effect-alert-1.1.0.jar` (NOT the `-sources` one).
4. Put it in `.minecraft/mods` together with **Fabric Loader** and **Fabric API** for 1.21.11
   (and **Mod Menu** if you want the settings screen from the menu; the commands work without it).

## If the build fails on versions
I couldn't verify the version numbers in `gradle.properties`.
Go to https://fabricmc.net/develop/template/ , pick Minecraft 1.21.11 and **Mojang mappings**,
and copy `loom_version`, `loader_version` and `fabric_version` from the template's `gradle.properties`.
For `modmenu_version`, check https://modrinth.com/mod/modmenu/versions for the 1.21.11 release.
