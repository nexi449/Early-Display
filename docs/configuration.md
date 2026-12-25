# Settings

Early Display reads its settings from a properties file in Minecraft's `config` folder:

```text
config/early-display.properties
```

The file is created when the mod starts. Close the game before editing it. Settings take effect the next time the game starts.

Common options:

| Option | What it does |
| --- | --- |
| `enabled` | Shows or hides the early loading window. |
| `background_color` | Changes the solid background. Use six hexadecimal digits, for example `F3313D`. |
| `memory_information` | Shows JVM memory, CPU usage, and the memory bar. |
| `loading_information` | Shows loading phase details and the progress bar. |
| `promotions_enabled` | Shows clickable mod-project promotions. |
| `mascot_animation` | Enables the Fabric mascot animation. |
| `reduced_animation` | Reduces motion in animated elements. |
| `animation_speed` | Sets animation speed from `0.1` to `4.0`; the default is `1.0`. |

Each setting uses a `key=value` line. For example:

```properties
background_color=F3313D
promotions_enabled=true
reduced_animation=false
```

If a value is invalid, the mod logs a warning and uses its default. To reset all settings, move the file out of the config folder and launch again.

The display only shows loading details and progress when they are available. Changing a setting cannot make an unknown task or progress value appear.

## Language and window

The display reads Minecraft's selected language from `options.txt` when the game starts. Early Display currently has its own labels in English, German, Spanish, French, Italian, Dutch, and Brazilian Portuguese. Other languages fall back to English. Text supplied by other mods is shown as those mods provide it.

The early window is fixed at 854 × 480 pixels. It cannot be resized or maximized, and it always opens windowed rather than fullscreen.
