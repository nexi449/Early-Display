# Using the loading display

Early Display opens during Fabric startup and shows a separate early loading window. Minecraft later takes over and the early window closes.

## Reading the display

- The top line shows JVM memory in use, allocated heap, maximum heap, and the Minecraft process's CPU usage. The CPU sample updates about twice per second; `--` means the runtime did not provide a value. The bar represents used memory relative to the maximum.
- The center shows the latest loading phase and task reported to Early Display.
- When a phase reports progress, the display shows that value. Otherwise, the main bar is indeterminate rather than presenting a made-up percentage.
- The bottom edge shows Minecraft and Fabric Loader versions.
- The window stays at 854 × 480 pixels. It cannot be resized, maximized, or switched to fullscreen.
- The small promotion below the loading bars can be clicked to open that project's web page.

Not every part of startup exposes progress. A blank or indeterminate area means the mod does not currently have a trustworthy value to show.

## Clickable promotions

Promotions are short links to mod projects. The built-in list contains mods, not resource packs. A promotion opens its web page only after you click it. Mods can register their own promotions using the [API](api.md).

Set `promotions_enabled=false` in the [settings](configuration.md) to hide the promotion area.
