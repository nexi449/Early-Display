# Troubleshooting

## The early window does not appear

1. Confirm that this is a Fabric installation and that the JAR matches your Minecraft version.
2. Check that `enabled=true` is present in `config/early-display.properties`.
3. Confirm that the mod is in the instance's `mods` folder, not a different Minecraft installation.
4. Check the Minecraft log for an Early Display or Fabric Loader error.

The window can close quickly on startup paths where Minecraft takes over promptly.

## Loading information is blank or indeterminate

Early Display shows only information supplied by Minecraft, Fabric Loader, or a mod using the API. A task without a measured progress value is shown without a percentage. This is expected and avoids misleading progress.

## A promotion does not appear

Check that `promotions_enabled=true` is set. A mod-provided promotion must be registered early enough during startup, and its `PromotionHandle` must not have been closed.

## Clicking a promotion does not open a page

The link is opened by the operating system's default browser. Make sure a default browser is configured. Some desktop environments do not support browser launching through Java; in that case, the game log will report the problem.

## Reset the settings

Close Minecraft and move `config/early-display.properties` out of the config folder. The mod creates a fresh file on the next launch.

## Report a problem

Include your Minecraft version, Fabric Loader version, Early Display version, and the relevant part of `logs/latest.log`. Remove account names or other private information before sharing a log. Report issues on the [GitHub issue tracker](https://github.com/nexi449/Early-Display/issues).
