# Developer API

Mods can report real loading progress and add a small clickable project promotion. The API is in:

```java
dev.fabricearlydisplay.api.EarlyDisplay
```

Add Early Display to your development environment to compile against this API. Call it only on the client. The API does not require a mod to invent a progress value: report progress only when your mod can measure it.

## Report a loading phase

Register a phase while your work is running, update its message as tasks change, then close it when the work is done:

```java
import dev.fabricearlydisplay.api.EarlyDisplay;
import dev.fabricearlydisplay.api.LoadingPhase;

LoadingPhase phase = EarlyDisplay.registerPhase(
    "example:loading_assets",
    "Preparing assets"
);

try {
    phase.update("Reading textures");

    // If you know the actual counts, report them:
    phase.update("Registering sprites", 3, 4);

    // Or report a measured fraction between 0.0 and 1.0:
    phase.update("Finishing", 0.9);
} finally {
    phase.close();
}
```

Use a unique namespaced ID, such as `example:loading_assets`. Count-based progress is calculated from the completed and total values. Do not report estimates as exact progress. If you only know the current task, call `update(message)`; the display will use an indeterminate bar.

The phase API can also accept an optional PNG icon:

```java
LoadingPhase phase = EarlyDisplay.registerPhase(
    "example:loading_assets",
    "Preparing assets",
    iconPngBytes
);
```

The icon must be a PNG no larger than 32 KiB and 128 × 128 pixels.

## Register a clickable promotion

Register the promotion on the client and keep its handle for as long as you want it to appear:

```java
import dev.fabricearlydisplay.api.EarlyDisplay;
import dev.fabricearlydisplay.api.PromotionHandle;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

public final class ExamplePreLaunch implements PreLaunchEntrypoint {
    private static PromotionHandle promotion;

    @Override
    public void onPreLaunch() {
        promotion = EarlyDisplay.registerPromotion(
            "example:my_mod",
            "MY MOD",
            "A short description of the mod",
            "https://modrinth.com/mod/my-mod"
        );
    }
}
```

Add the class to your mod's existing `fabric.mod.json` entrypoints so it runs early enough to show during loading:

```json
{
  "entrypoints": {
    "preLaunch": ["example.ExamplePreLaunch"]
  }
}
```

Keep the returned handle; call `promotion.close()` when you want to remove the card.

An icon is optional:

```java
promotion = EarlyDisplay.registerPromotion(
    "example:my_mod",
    "MY MOD",
    "A short description of the mod",
    "https://modrinth.com/mod/my-mod",
    iconPngBytes
);
```

Promotion rules:

- IDs must be unique namespaced IDs, such as `example:my_mod`.
- The title is required and may be at most 28 characters.
- The description may be at most 72 characters.
- Links must be valid HTTP or HTTPS URLs with a host.
- Optional icons must be PNG files no larger than 32 KiB and 128 × 128 pixels.
- The card opens its link only when the player clicks it. The operating system's default browser is used.
- Keep the returned `PromotionHandle` open while the promotion should remain registered; closing it removes the card.

Promotions are small and rotate with other registered entries. They are hidden when promotions are disabled in the user's settings.
