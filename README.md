# Scorching Star — Minecraft 1.20.1 Forge

## Features in this starter implementation
- Red Scorching Star item in the Creative Mode Ingredients & Tools & Utilities tabs.
- Hold the star in your **offhand** to arm it.
- Automatically activates at 15% health or lower.
- 10-second duration, with a red star-like flame particle orbit and a trailing fire-particle effect.
- A ring of flame particles appears around the player.
- Strength increases over the active period.
- Blaze Rod bonus damage while active: +1 per elapsed second, plus +1 for each armor piece with Fire Protection, plus +2 per Fire Resistance effect level.
- The effect rearms after health rises above 15%.
- Uses a built-in Minecraft blaze sound as the activation sound.

## Build
This project targets Minecraft 1.20.1, Forge 47.2.0, and Java 17.
GitHub Actions uses Gradle 8.8 because ForgeGradle does not support Gradle 9.

Push the project to the `main` branch or run the workflow manually from the Actions tab.

## Install
Download the `ScorchingStar-Mod` artifact from a successful GitHub Actions run, extract the ZIP, and put the resulting JAR in your Minecraft `mods` folder. Install Minecraft Forge 1.20.1.

## Notes
The star must be in the offhand. The particle flames are visual effects, not blocks that ignite the world. The bonus damage is applied when the player is holding a Blaze Rod in the main hand during the active effect.
