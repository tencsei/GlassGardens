<p align="center">
  <a href="https://discord.gg/tKrJ6eedkA"><img alt="Join our Discord" src="https://img.shields.io/badge/Discord-Join%20the%20community-5865F2?style=for-the-badge&logo=discord&logoColor=white"></a>
  <a href="https://github.com/tencsei/GlassGardens/releases/tag/v2.1.0"><img alt="Download version 2.1.0" src="https://img.shields.io/badge/Download-2.1.0-167D68?style=for-the-badge"></a>
</p>

# GlassGardens

Grow crops inside powered glass greenhouses. Start with one seed, connect a Forge Energy source and place a chest next to the garden to collect the harvest automatically.

## Automation Update · 2.1.0

[Русское руководство](Guide-RU.md) · [Release notes](https://github.com/tencsei/GlassGardens/releases/tag/v2.1.0)

- Open **Settings** above the chip slot to control FE input and harvest export independently on each face. Redstone can pause growth while the garden continues exporting.
- Choose speed, efficiency, yield or fortune. Each family has three tiers. Surround a speed chip with four lapis lazuli, golden carrots or amethyst shards in a cross to craft the corresponding variant.
- Use **…** in the creative tablet to set two independent drops, quantity ranges, chances, minimum garden tier and growth time. Mixed crops share the longest cycle.

## Downloads

Choose **one** JAR for your Minecraft version and loader. Put the same file in the `mods` folder on the client and server.

| Minecraft | Loader | Download | Source | Java |
| --- | --- | --- | --- | --- |
| 26.1.2 | NeoForge | [Download JAR](https://github.com/tencsei/GlassGardens/releases/download/v2.1.0/GlassGardens-NeoForge-26.1.2-2.1.0.jar) | [26.1.2](NeoForge-26.1.2/) | 25 |
| 1.21.11 | NeoForge | [Download JAR](https://github.com/tencsei/GlassGardens/releases/download/v2.1.0/GlassGardens-NeoForge-1.21.11-2.1.0.jar) | [1.21.11](NeoForge-1.21.11/) | 21 |
| 1.21.1 | NeoForge | [Download JAR](https://github.com/tencsei/GlassGardens/releases/download/v2.1.0/GlassGardens-NeoForge-1.21.1-2.1.0.jar) | [1.21.1](NeoForge-1.21.1/) | 21 |
| 1.20.1 | Forge | [Download JAR](https://github.com/tencsei/GlassGardens/releases/download/v2.1.0/GlassGardens-Forge-1.20.1-2.1.0.jar) | [1.20.1](Forge-1.20.1/) | 17 |

## Inside the greenhouse

| Garden | Seed slots | Harvest slots |
| --- | ---: | ---: |
| Earthly | 1 | 6 |
| Celestial | 3 | 12 |
| Paradise | 6 | 18 |
| Imperial | 9 | 24 |

- **Upgrade chips** specialize a greenhouse. The single upgrade slot holds up to eight chips of the same tier.
- **Portable gardens** keep seeds, harvests, chips, stored FE and growth progress when picked up or crafted into the next tier.
- **JEI** shows growing recipes. **Jade** shows power, progress and warnings. Both integrations are optional.

## For pack makers

Right-click the **Garden Tablet** in Creative mode. Pick a seed and an output item from your inventory, set the FE cost per tick and save. Reset a seed to restore its default harvest.

The server shares overrides across worlds in `config/glassgarden_recipes.dat`. Adjust tier capacity, base energy cost, growth time and chip bonuses in `config/glassgarden.toml`.

Each custom seed slot adds its own FE cost. The garden charges its base rate once if any standard crops are present. For example, two custom slots at 5 FE/t and one standard crop at a base rate of 8 FE/t cost **18 FE/t** before chip bonuses.

## Build and test

Open the folder for your target version and use the JDK listed above. Run `./gradlew build` on Linux or macOS, or `gradlew.bat build` on Windows. The JAR appears in `build/libs`.

Run server tests with `./gradlew -PwithChecks runSmoke` on NeoForge or `./gradlew -PwithChecks runGameTestServer` on Forge.

## Community

[Join the Discord server](https://discord.gg/tKrJ6eedkA) for help and feedback. For bugs, [open an issue](https://github.com/tencsei/GlassGardens/issues/new) with your Minecraft version, loader, mod version and steps to reproduce.


