# Early Display

Early Display is a client-side Fabric mod that shows a loading window while Minecraft and its mods start. It is an early loading display, not a screen added after the title screen appears.

The display can show:

- The current loading phase and task when the information is available.
- Real progress reported by a mod, or an indeterminate bar when it is not.
- JVM memory use, allocated memory, maximum heap, and the Minecraft process's CPU usage.
- Minecraft and Fabric Loader versions.
- An animated Fabric logo and the Early Display icon.
- Small, clickable links to mod projects. Other mods can add their own links through the API.

The display is designed to close as Minecraft takes over. If loading information is not available yet, it does not make up a task or percentage.

Built-in interface labels follow the selected Minecraft language when a translation is available. The window is fixed-size and stays windowed.

## Start here

- [Install the mod](install.md)
- [Change the settings](configuration.md)
- [Use the loading display](using-the-mod.md)
- [Add loading information or a promotion from a mod](api.md)
- [Troubleshooting](help.md)

## Supported versions

The project builds separate Java-compatible variants for Minecraft **1.21.1–1.21.11** and **26.1–26.4.x**. Install the JAR matching your Minecraft version and use a compatible Fabric Loader.
