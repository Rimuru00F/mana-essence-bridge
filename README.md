<p align="center">
  <img src="docs/mana-essence-bridge.png" width="160" height="160" alt="A green essence crystal sprouting above a Mana Pool">
</p>

<h1 align="center">Mana Essence Bridge</h1>

<p align="center">
  <strong>4.1 · Visual Update</strong><br>
  Minecraft Forge · 1.16.5 · 1.18.2 · 1.19.2 · 1.20.1
</p>

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/mana-essence-bridge">Download on CurseForge</a> ·
  <a href="#getting-started">Getting started</a> ·
  <a href="#seasonal-relics">Seasonal relics</a> ·
  <a href="#configuration">Configuration</a>
</p>

Turn Mystical Agriculture essence into Botania mana, then spend that mana to buy essence back. Start with one Mana Pool and an Inferium Mana Catalyst. Add flowers to grow and harvest crops, link pools across your base, and use an Essence Condenser to automate the return trip.

## What's new in 4.1

- **Animated models.** All eight flowers and their floating variants now react to activity around them. Watch a Bumblebloom open when a bee approaches or a Boltbloom absorb a lightning strike.
- **Visible pool status.** Expander Crystals glow brighter as the pool fills. Aim an Essence Siphon at a pool to see whether it is pulling essence, switched off or paused by redstone.
- **Seasonal events.** Pools dress up for three holidays. Two new Curios charms, the [Lantern of Lost Souls and Snow Globe of Alfheim](#seasonal-relics), work all year.
- **Equipment and tools.** The Wardenia Belt is visible on your character. All six Mana Catalysts, the Essence Condenser, Essence Mirror, Mana Ledger, Resonance Crystal, Condensation Lens and Birthday Mana Cake have new models. The two fertilizers now have distinct textures.
- **Progression fixes.** Pool tier advancements go to the player who installs the catalyst. Carrying it or running automation no longer unlocks them. JEI also handles the Insanium catalyst correctly when tier 6 is unavailable.

> [!IMPORTANT]
> **Upgrading a quartz farm from 4.0?** Place Botania's **Alchemy Catalyst** directly beneath the pool to keep making Prosperity Shards. A plain pool now reliably produces Mana Quartz.

| Block beneath the pool | Result from 1 Nether Quartz | Mana cost |
| --- | --- | ---: |
| No catalyst | 1 Mana Quartz | 250 |
| Alchemy Catalyst | 1 Prosperity Shard | 5,000 |
| Conjuration Catalyst | 2 Nether Quartz | 2,500 |

## Getting started

1. Install the Forge build for your Minecraft version alongside **Botania**, **Patchouli**, **Curios** and **Mystical Agriculture**. Add **Mystical Agradditions** for Insanium and the Halloween ritual.
2. Craft an **Inferium Mana Catalyst** and right-click a Mana Pool with it. Install each subsequent catalyst on the same pool in tier order.
3. Right-click the pool with one Inferium Essence to deposit **2,000 mana**. With at least **2,500 mana** in the pool, sneak and right-click with an empty hand to buy an Inferium Essence back at tier 1.

The **Mana Essence Bridge** chapter of the **Lexica Botania** includes recipes and ritual diagrams. JEI also has information pages for both relics.

| Action | Result |
| --- | --- |
| Right-click with essence | Convert one essence into mana |
| Shift + right-click with essence | Convert as much of the stack as the pool can hold |
| Shift + right-click with an empty hand | Buy the highest unlocked essence tier the pool can afford by default |
| Feed essence through a hopper or pipe | Convert incoming essence into mana |
| Right-click with an Essence Siphon | Toggle automatic collection from adjacent inventories |
| Shift + right-click with a Resonance Crystal | Remove the top tier and recover its catalyst |

## Six tiers

The first catalyst unlocks Inferium. Each further upgrade doubles the pool's capacity by default.

| Tier | Essence | Mana given | Mana to buy | Pool holds | Crafted at |
| --- | --- | --- | --- | --- | --- |
| 1 | Inferium | 2,000 | 2,500 | 1M | Crafting table |
| 2 | Prudentium | 8,000 | 10,000 | 2M | Petal Apothecary |
| 3 | Tertium | 32,000 | 40,000 | 4M | Runic Altar |
| 4 | Imperium | 128,000 | 160,000 | 8M | Elven Trade |
| 5 | Supremium | 512,000 | 640,000 | 16M | Terra Plate |
| 6 | Insanium | 2,048,000 | 2,560,000 | 32M | Runic Altar |

The table shows default prices and capacities for a standard Mana Pool. Diluted and Fabulous pools scale from their own base capacities. Each connected **Expander Crystal** adds 25% capacity, up to eight crystals per pool. **Tier 6 requires Mystical Agradditions.**

Higher tiers follow Botania progression. Make Terrasteel, open the Alfheim portal and defeat the Gaia Guardian to unlock successive upgrades. Tier 6 also requires defeating the Gaia Guardian II. The Lexica Botania and JEI reveal catalysts as you progress.

## Automation

- **Essence Siphon** pulls essence from adjacent chests. Green means enabled, red means disabled and amber means paused by redstone.
- **Essence Condenser** turns pool mana into the chosen essence and pushes it into an adjacent chest, hopper or pipe. Set a reserve to protect part of the pool's mana, or choose surplus mode to use only overflow. Place the condenser against a pool or bind one up to 12 blocks away with the Wand of the Forest.
- **Mana Fertilizer** advances Mystical Agriculture crops in a 3×3 area by two stages. Use it by hand or from a dispenser. Craft **Greater Mana Fertilizer** on the Terrestrial Agglomeration Plate to ripen a 5×5 area at once.
- **Pool network** lets you link up to eight other pools to each upgraded pool. Bind an Essence Mirror to one pool and Shift + right-click another. Mana balances once a second while both pools are loaded in the same dimension. Redstone at either end pauses the link.
- **Condensation Lens** — on a Mana Spreader aimed at an upgraded pool, bursts turn straight into Inferium instead of filling the pool.

## Flowers

| Flower | Type | What it does |
| --- | --- | --- |
| **Mysticarnation** | functional | an Agricarnation for Mystical Agriculture crops |
| **Reaperbloom** | functional | harvests ripe Mystical Agriculture crops in an 11x11 area and replants them |
| **Wardenia** | functional | keeps farmland moist, prevents trampling, repels hostile mobs and blocks their projectiles and explosions |
| **Essentide** | generating | eats resource essences — the higher the crop tier, the more mana |
| **Brookbell** | generating | mana from items drifting past in flowing water, without taking them |
| **Boltbloom** | generating | catches lightning, and in a thunderstorm calls harmless lightning onto itself |
| **Melodia** | generating | produces more mana from varied note block pitches than from one repeated note |
| **Bumblebloom** | generating | makes mana when a bee pollinates it, then refills its nectar |

Combine any of these flowers with a floating flower to grow it on a Botania island. The island spins and bobs, and the Manaseer Monocle shows the flower's working radius.

## Tools

- **Essence Mirror** lets you trade with a bound pool from the same dimension. Right-click to view mana, prices and available essences. Shift + right-click in the air to deposit all your essence.
- **Mana Ledger** lists the tier, coordinates, direction, distance, mana, fill rate and connected condensers for your upgraded pools. Hover over a pool to highlight its network links.
- **Resonance Crystal** — strips the top tier off a pool and returns that catalyst intact, for mana from the pool itself. Sneaking is required, so a stray click can't undo your progress.
- **Wardenia Belt** protects the farmland beneath your feet, repels hostile mobs and intercepts their projectiles and explosions. Equip it in the Curios belt slot and carry mana in a ring or tablet.

By default, mining an upgraded pool preserves its tier and mana in the dropped item.

## Seasonal relics

Ritual dates follow the **server's real-world calendar**. Both relics work year-round in the **Curios charm slot**. Carry mana in rings or tablets to power their abilities.

| Date | Event | Pool decorations |
| --- | --- | --- |
| October 17 | Receive a Birthday Mana Cake once per year | Candles, confetti, balloons and a miniature cake |
| October 31 | Summon the Lantern of Lost Souls | Pumpkins, wisps, bats and a specter |
| December 24–25 and January 7 | Create the Snow Globe of Alfheim | Snow, string lights, presents and a star above a full pool |

Higher catalyst tiers reveal more decorations. Each theme has its own [configuration switch](#configuration).

<details>
<summary><strong>Lantern of Lost Souls</strong> · Halloween altar, offerings and controls</summary>

### Build the altar

On **October 31**, perform the ritual near Minecraft midnight, between ticks **17,500 and 18,500**. Fill a Supremium or Insanium pool completely. The ritual consumes **10,000,000 mana** and requires **Mystical Agradditions** for the Insanium Essence.

Place all nine blocks at the same height. Viewed from above, the altar looks like this.

| Soul Lantern | Skeleton Skull | Soul Lantern |
| :---: | :---: | :---: |
| Skeleton Skull | **Full Mana Pool** | Skeleton Skull |
| Soul Lantern | Skeleton Skull | Soul Lantern |

Remove any **Alchemy Catalyst** beneath the pool so it won't convert the Ghast Tear. Drop **4 Insanium Essences, 4 Terrasteel Ingots, 1 Jack o'Lantern, 1 Ghast Tear and 1 Nether Star** into the pool yourself. Stay within eight blocks and collect the lantern. Each player can claim one per year.

### Use the lantern

Hostile mobs grant 1 soul, elites grant 5 and bosses grant 20. The lantern holds **100 souls**. Each kill has a 15% chance to restore one heart, rising to 30% when full.

| Ability | Effect | Cost | Cooldown |
| --- | --- | --- | --- |
| Ghostly Retinue | Taking damage has a 20% chance to summon three guards for 15 seconds | 5 souls + 25,000 mana | 45 s |
| Shadow Step · `V` | Vanish for 5 seconds, lose pursuers, move 50% faster and avoid fall damage | 10 souls + 50,000 mana | 60 s |
| Release Souls · `G` | Deal 16 damage to enemies within 16 blocks, frighten them for 5 seconds and heal up to five hearts | 100 souls | Refill the lantern |

You can rebind both keys in Controls. At night, the lantern grants night vision, Wither immunity, 15% faster movement and 25% extra weapon damage against undead. On Halloween, soul gains double, five guards answer the summons and both the retinue and Shadow Step cost half as much mana.

</details>

<details>
<summary><strong>Snow Globe of Alfheim</strong> · Christmas ritual, rescue and gifts</summary>

On **December 24–25 or January 7**, place a full **Snow Block** on **Livingrock**. Hold a **Mana Diamond** in your main hand and sneak-right-click the snow. The diamond becomes a globe and both blocks stay in place. Each player can claim **one globe per winter**. January 7 belongs to the preceding December's celebration.

- **Last Miracle** saves you from a fatal hit, sets your health to half its maximum and protects you for 3 seconds. Totems take priority. The globe cannot save you from the void.
- **Heart of Winter** prevents Slowness and increases movement speed on snow and ice by 30%.
- **Frost Aura** slows hostile attackers for 3 seconds, with a 15% chance to freeze them for the first 2 seconds. Bosses are immune.
- **Gift from Alfheim** gives you one 20% chance at a gift during the first 50 seconds of each Minecraft morning. Rare gifts include Elementium and Mana Diamonds.

| Rescue | Mana cost | Shared cooldown |
| --- | ---: | ---: |
| Ordinary days | 500,000 | 30 minutes |
| December 24–25 and January 7 | 250,000 | 10 minutes |

</details>

## Why the rate quadruples

Mystical Agriculture combines four essences into one of the next tier. Four Inferium Essences and one Prudentium Essence therefore each yield **8,000 mana** at the default rates. Changing tiers with a Master Infusion Crystal gives no extra mana.

Buying essence back costs 25% more than selling it. Growing a crop with Mysticarnations also costs more mana than the Essentide returns from its essence.

## Configuration

Edit `config/manaessencebridge-common.toml` to change the defaults below.

| Option | Default | What it does |
| --- | --- | --- |
| `manaPerInferium` | 2000 | mana per Inferium Essence, multiplied by four at each tier |
| `buyMarkupPercent` | 125 | buy-back price as a percent of the sell price |
| `maxTier` | 5 | highest of the first five tiers the mod will handle |
| `enableInsanium` | true | tier 6, when Mystical Agradditions is installed |
| `boostCapacity` | true | upgraded pools hold x2 mana per tier above the first |
| `buyHighestTier` | true | buy the highest affordable tier with an empty hand, or always Inferium when disabled |
| `automationEnabled` | true | accept essence from hoppers and pipes |
| `pullFromContainers` | true | server-wide switch for the Essence Siphon |
| `condenserIntervalTicks` | 2 | how often a condenser makes one essence |
| `privatePools` | false | only a pool's owner (and friends added with `/manabridge trust add`) can buy from it, strip it or tie a condenser to it |
| `poolLinkRate` | 50000 | mana a pool-network link moves per second |
| `keepManaOnBreak` | true | a mined upgraded pool keeps its mana |
| `expanderPercent` | 25 | capacity each Expander Crystal adds |
| `expanderMaxCrystals` | 8 | Expander Crystals counted per pool |
| `manaFertilizerStages` | 2 | growth stages a Mana Fertilizer gives each crop |
| `poolGlow` | true | tier-coloured sparks over upgraded pools (client-side) |
| `christmasPools` | true | Christmas decorations on December 24–25 and January 7 |
| `birthdayPools` | true | birthday decorations on October 17 |
| `halloweenPools` | true | Halloween decorations on October 31 |
| `animateFloatingFlowers` | true | rotate and bob floating flower islands |
| `showHud` | true | on-screen readout when looking at a pool |

The seasonal switches control client-side decorations independently of `poolGlow`. They leave rituals and relic powers unchanged. Flower settings live in the `[flowers]` section. The fourfold exchange ratio is fixed.

## Custom exchange rates for modpacks

Use a datapack to give an item or item tag a mana value and a minimum pool tier. Save the following example as `data/<namespace>/manaessencebridge_exchange/gems.json`. It enables the two trades when Thermal is loaded.

```json
{
  "required_mod": "thermal",
  "entries": [
    { "item": "minecraft:diamond", "mana": 40000, "tier": 2 },
    { "tag": "forge:gems/emerald", "mana": 30000 }
  ]
}
```

`tier` defaults to 1. Omit `required_mod` to enable the file unconditionally. A single entry can also sit at the root of the file.

Custom items show their mana value in the tooltip. Deposit them by hand, through hoppers or pipes, or with an Essence Siphon or Essence Mirror. These trades are **sell-only**. Pools never dispense custom items. Mystical Agriculture essences keep their fourfold exchange ratio.

## Compatibility

| Mod | Integration |
| --- | --- |
| Botania and Patchouli | Mana Pools, flowers, crafting stations and the Lexica Botania |
| Curios | Belt and charm slots for the Wardenia Belt and seasonal relics |
| Mystical Agriculture | Essence exchange, crops and fertilizers |
| Mystical Agradditions (optional) | Tier 6 and the Insanium Essence required for the Halloween ritual |
| JEI (optional) | Exchange rates, recipes and relic instructions |
| Jade or The One Probe (optional) | In-world information about pools |

Mana Essence Bridge uses Forge events and Botania's mana API without Mixins. The Manaseer Monocle radius overlay also calls Botania's client rendering helpers. If those helpers are unavailable, the flower still works without the overlay.

## Building from source

Each version has its own Gradle project. Open the directory for your target version and set `org.gradle.java.home` in its `gradle.properties` to your JDK path. Alternatively, remove that property and set `JAVA_HOME` to the matching JDK.

| Minecraft | Project directory | Forge | JDK |
| --- | --- | --- | --- |
| 1.16.5 | [Repository root](./) | 36.2.34 | 8 |
| 1.18.2 | [1.18.2](1.18.2/) | 40.3.12 | 17 |
| 1.19.2 | [1.19.2](1.19.2/) | 43.5.2 | 17 |
| 1.20.1 | [1.20.1](1.20.1/) | 47.4.23 | 17 |

Run `.\gradlew.bat build` in PowerShell or `sh gradlew build` on Linux and macOS. Find the finished JAR in that project's `build/libs/` directory.

Gradle resolves Botania, Curios, JEI, Jade and The One Probe as compile-time dependencies. The mod looks up Mystical Agriculture and Mystical Agradditions items at runtime.

## License

MIT — see [LICENSE](LICENSE).

Floating flowers reference Botania's model loader and island models by name. The mod JAR contains no bundled third-party code.
