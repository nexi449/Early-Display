![Early Display](https://cdn.modrinth.com/data/cached_images/d818c43d0eff14aaf84c844f8bdc32e1da5226de.png)


[![Latest Release](https://img.shields.io/modrinth/v/early-display?style=for-the-badge&logo=modrinth&logoColor=white&label=LATEST%20RELEASE&color=ff5685)](https://modrinth.com/mod/early-display/versions) [![Modrinth](https://img.shields.io/modrinth/dt/early-display?style=for-the-badge&logo=modrinth&logoColor=white&label=MODRINTH&color=59a947)](https://modrinth.com/project/early-display) [![GitHub](https://img.shields.io/github/stars/nexi449/Early-Display?style=for-the-badge&logo=github&logoColor=white&label=GITHUB&color=579fe8)](https://github.com/nexi449/Early-Display) [![License](https://img.shields.io/badge/LICENSE-MIT-78b900?style=for-the-badge&logo=opensourceinitiative&logoColor=white)](https://github.com/nexi449/Early-Display)

# An early loading display for Fabric.

Early Display provides an early loading display for Minecraft, giving you a dedicated visual experience during the game's startup process.

---

## Download the mod

The mod is available to download on [Modrinth](https://modrinth.com/project/early-display), [CurseForge](https://www.curseforge.com/minecraft/mc-mods/early-display) and [GitHub](https://github.com/nexi449/Early-Display/releases).

---

## Features

- A dedicated, Forge-inspired early loading window with real Minecraft and Fabric Loader versions.
- JVM memory and Minecraft process CPU usage, with interface labels following the selected game language (English, German, Spanish, French, Italian, Dutch, and Brazilian Portuguese).
- A compact 854 × 480 window that cannot be resized or maximized.
- A larger Fabric mascot with a pre-rendered 12-frame paper-tilt animation, smooth floating motion, and a wider eased loading sweep.
- A compact, clickable rotating promotion beneath the loading bars. It highlights ArmorVisibility, Fov-Changer, and Tools & Trims; resource packs are excluded. Other mods can register their own promotions with a title, description, icon, and web link. Set `promotions_enabled=false` in `config/early-display.properties` to hide promotions.
- A mod API for reporting loading phases and measured progress.

### Loading phase API

Mods can report indeterminate status or progress as a fraction or completed-work count:

```java
import dev.fabricearlydisplay.api.EarlyDisplay;
import dev.fabricearlydisplay.api.LoadingPhase;

try (LoadingPhase phase = EarlyDisplay.registerPhase("example:assets", "Preparing assets")) {
    phase.update("Reading textures");
    phase.update("Registering sprites", 3, 4);
    phase.update("Finished", 1.0);
}
```

For count-based progress, `total` must be positive and `completed` must be between zero and `total`. Report progress only when the mod can measure it; otherwise use `phase.update(message)` so the display stays indeterminate.

See the [developer API guide](docs/api.md) for the full phase and promotion API, and the [documentation home](docs/index.md) for installation and settings.

---

## Compatibility

Early Display supports Fabric on Minecraft **1.21.1–1.21.11** (Java 21) and **26.1–26.3** (Java 25). Download the matching JAR variant for your Minecraft version.

---

## Links

- [Modrinth](https://modrinth.com/project/early-display)
- [CurseForge](https://www.curseforge.com/minecraft/mc-mods/early-display)
- [GitHub Repository](https://github.com/nexi449/Early-Display)
- [Available Versions](https://modrinth.com/mod/early-display/versions)
- [Contact](https://nexi499.de)

## License

Early Display is licensed under the [MIT License](https://github.com/nexi449/Early-Display).