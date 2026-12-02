# HUD Safezone

<img src="icon.png" width="128" align="right" alt="HUD Safezone icon">

A console-style **HUD safe zone** for Minecraft. Pick a frame, and the HUD and menus stay inside it.

It's made for **ultrawide monitors** and for **recording or streaming**. If you play on a 32:9 or 21:9 screen but record a 21:9 or 16:9 crop, your hotbar, chat, minimap and item lists stay inside the part that ends up in the video.

**Fabric · Forge · NeoForge · Minecraft 1.16.5 to 26.3 · client-side only**

| Minecraft | Fabric | Forge | NeoForge |
|---|:-:|:-:|:-:|
| 26.3 | ✓ | | ✓ |
| 26.2 | ✓ | | ✓ |
| 26.1 – 26.1.2 | ✓ | | 26.1.2 |
| 1.21.11 | ✓ | | ✓ |
| 1.21.9 – 1.21.10 | ✓ | | 1.21.10 |
| 1.21.6 – 1.21.8 | ✓ | | 1.21.8 |
| 1.21.5 | ✓ | | ✓ |
| 1.21.4 | ✓ | | ✓ |
| 1.21 – 1.21.1 | ✓ | | ✓ |
| 1.20.3 – 1.20.4 | ✓ | | ✓ |
| 1.20 – 1.20.1 | ✓ | ✓ | |
| 1.19.2 | ✓ | ✓ | |
| 1.18.2 | ✓ | ✓ | |
| 1.16.5 | ✓ | ✓ | |

Download the jar whose name matches your Minecraft version and loader, e.g. `hudsafezone-1.2.0+1.20.1-fabric.jar`. Fabric doesn't need Fabric API.

## Features

- **Safe zone editor** with console-style corner brackets and a preview of where the HUD will land
  - Presets: **Full screen**, **21:9 (3440×1440)**, **16:9 (2560×1440)**
  - Width and height sliders, or drag the edges of the frame
  - Shows the exact frame size in pixels so you can match it to an OBS crop
- **HUD:** hotbar, health, chat, effects, bossbars, scoreboard and most mod overlays move inside the frame
  - The crosshair stays in the centre of the screen
  - Full-screen effects (vignette, pumpkin overlay, portal) still cover the whole screen
- **Menus:** inventories, EMI/JEI, settings and other screens are laid out inside the frame, and mouse input is shifted to match
- **Menu background:** dark background on the whole screen, inside the frame only, or off
- **Blur slider** for the background behind menus (1.20.5 and newer, where the game has menu blur)
- Hover any button in the editor for a short explanation (1.19.3 and newer)

## How to use

1. Open **Options → HUD Safezone...** (top-left corner). You can also use the **Config** button in the mods list (Forge, NeoForge, or Mod Menu on Fabric).
2. Pick a preset, or drag the frame edges until the corner brackets sit where you want the HUD to stop.
3. Turn **HUD** and **Menus** on or off as you like, then click **Done**.

Settings are saved in `config/hudsafezone.json`.

### Tips for recording

- Play in **fullscreen (F11)** so the frame lines up exactly with your recording crop.
- **OBS, 21:9 on a 32:9 monitor:** use the **21:9 (3440)** preset and crop the game capture to the middle 3440×1440 (840 px off each side).
- **16:9:** use the **16:9 (2560)** preset and crop to the middle 2560×1440.

## Compatibility

Tested with: **EMI**, **JEI**, **Jade**, **Xaero's Minimap**, **Gnetum**, **AntOS**, **Sodium/Iris**, **ImmediatelyFast**.

- **Gnetum:** works, but Gnetum's HUD caching has little effect while a frame is active.
- **Other mods:** a mod that draws its HUD in an unusual way may ignore the frame. Please open an issue and name the mod.

## Building

One codebase builds every version. Each Minecraft version + loader is a Gradle project under `versions/`
(its settings are in `versions/<name>/gradle.properties`). The shared code is in `src/main`, loader-specific
code in `src/fabric`, `src/forge` and `src/neoforge`.

Version differences are handled with comment blocks that the build switches on or off:

```java
//#if MC >= 1.20 && !FABRIC
...
//#else
...
//#endif
```

`GfxCtx` in the code stands for the draw context the game passes around (`PoseStack` before 1.20,
`GuiGraphics` from 1.20, `GuiGraphicsExtractor` from 26.1).

26.x ships without obfuscation, so those versions build with Loom's no-remap plugin and need no mappings.

You need Java 25 to run Gradle (26.x is compiled for Java 25).

```
./gradlew buildAll                    # every version, jars collected in build/libs/
./gradlew :1.20.1-fabric:build        # one version
./gradlew :1.20.1-fabric:runClient    # start that version's game for testing
```

To add a version, copy a folder in `versions/`, change its `gradle.properties`, and fix whatever the
compiler or Mixin complains about with `//#if` blocks.

## License

[MIT](LICENSE)
