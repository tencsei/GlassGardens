# GlassGardens 2.1.0 for Minecraft 1.20.1

Use JDK 17. The Gradle wrapper downloads Gradle 8.8 and resolves Forge 47.4.28 with official Minecraft mappings. The first build needs internet access.

On Windows, run these commands from the extracted project directory.

- Build the redistributable mod with `./gradlew.bat clean build`.
- Run the dedicated Forge tests with `./gradlew.bat -PwithChecks runGameTestServer` in a fresh development directory with default configuration.
- Launch a development client with `./gradlew.bat runClient`.

On Linux or macOS use `sh gradlew` in place of `./gradlew.bat`. The optional checks directory is included only with -PwithChecks. Always build the release without that property.

The reobfuscated mod is in build/libs. Install it on the client and server running Forge for Minecraft 1.20.1. Use only one GlassGardens JAR per instance. The mod uses the glassgarden namespace. Do not open a newer Minecraft save in Minecraft 1.20.1.

## Settings

Forge creates config/glassgarden.toml. Each tier has bufferFE, growthTicks and fePerTick. Restart after editing. Set fePerTick to zero for free operation. The default cycle lasts 600 ticks. Forge Energy is accepted through all faces. Neighboring block entities receive harvests through their sided item handlers.

## Sources

The java and resources directories contain the mod. The checks directory contains the separate test code and empty GameTest structure. The Gradle wrapper is from the Forge MDK.

## Garden Tablet

Right-click in air in creative mode. Choose a supported seed and a result from your inventory, enter FE/tick and save. Click the seed icon to switch seeds. Reset restores the default loot and cost. Samples are never consumed. Each custom slot produces one plain item per cycle, ignoring sample quantity and NBT. The tablet cannot be a result.

The server stores overrides in config/glassgarden_recipes.dat shared by all worlds of this instance. Until that file exists, opening a world with 1.5.0 recipes imports them once. Resetting the last rule preserves an empty global file. The per-tick cost is the sum of all custom slots plus the normal tier charge once if any unmodified crops are planted. Zero is free. Keep the sum within the greenhouse buffer. Changing crops or their rules resets progress.

For the local compatibility build use -PforgeVersion=47.4.10. For dedicated tests without client assets add -x downloadAssets.





## Upgrade module
One stack of 1–8 chips of the same tier. Configure upgrades.tier1 through upgrades.tier3 in glassgarden.toml. The additive speedPercent and energyPercent values default to 10, 25 and 50 per chip. Energy is rounded up after applying the multiplier to the total. The panel shows the required FE per active tick and the full cycle duration at 20 TPS.



## 2.0.0 integrations and portable gardens

The build uses compile-only JEI 15.75.0.244 and Jade 11.13.4 for Minecraft 1.20.1 Forge. Gradle resolves both from Modrinth Maven. For offline development put the matching Forge files in libs/download-jei.jar and libs/download-jade.jar before building. Neither dependency is bundled in the output.

Install JEI on the client for the growing category. All four gardens are catalysts. Tablet edits refresh the displayed recipes. Unknown loot tables show an input with a question mark. The price on custom recipes is per slot before upgrades. Standard recipes use the configured tier rate.

Install Jade on both server and client for server-side growth, remaining active time, power and warnings. Hover over the red panel in the greenhouse to see the issue even without Jade.

Harvesting a garden as a block item copies its contents, charge and growth into BlockEntityTag. Placing the item restores the garden. The three upgrade recipes relocate the input, output and chip slots to the larger layout. This does not bypass disabled drops or protect dropped items from destruction.

