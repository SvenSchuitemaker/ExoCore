# ExoCore – Archive of the legacy enchantments

Snapshot before the enchantment-tree redesign (2026-12-27).
Source: [`main` commit `2f4b6c373c08474be0ada8594ada38d07930ea47`](https://github.com/SvenSchuitemaker/ExoCore/commit/2f4b6c373c08474be0ada8594ada38d07930ea47). This records the repository defaults, not live server overrides or player inventories.

## Inventory

71 unique enchantments. Shared armor enchantments are listed once; they apply to Helmet, Chestplate, Leggings and Boots. The old weapon category covers swords; a separate spear category is not present in the source.

| Category | Unique enchantments |
| --- | ---: |
| Pickaxe | 13 |
| Sword / Weapon | 19 |
| All armor | 10 |
| Helmet | 7 |
| Chestplate | 4 |
| Leggings | 8 |
| Boots | 10 |

## Old enchantments by category

Success values are configured base percentages, losses per additional level (percentage points), and minimum percentages, before rarity or other Forge modifiers.

### Pickaxe

| Name | Internal key | Rarity | Max | Base success | Loss/level | Minimum | Icon |
|---|---|---|---:|---:|---:|---:|---|
| Fortune | `fortune` | common | 10 | 90.0% | 4.5 | 35.0% | `EMERALD` |
| Efficiency | `efficiency` | common | 10 | 92.0% | 4.0 | 40.0% | `SUGAR` |
| Gem Finder | `gem-finder` | epic | 8 | 85.0% | 5.0 | 30.0% | `AMETHYST_SHARD` |
| Auto Smelt | `auto-smelt` | rare | 5 | 88.0% | 7.0 | 35.0% | `BLAST_FURNACE` |
| Experience Boost | `experience-boost` | rare | 10 | 90.0% | 4.5 | 35.0% | `EXPERIENCE_BOTTLE` |
| Credit Finder | `credit-finder` | legendary | 5 | 70.0% | 7.0 | 20.0% | `SUNFLOWER` |
| Explosive | `explosive` | epic | 5 | 72.0% | 7.0 | 25.0% | `TNT` |
| Laser | `laser` | epic | 5 | 68.0% | 7.0 | 22.0% | `END_ROD` |
| Jackhammer | `jackhammer` | epic | 5 | 65.0% | 7.0 | 20.0% | `PISTON` |
| Drill | `drill` | epic | 5 | 65.0% | 7.0 | 20.0% | `DRIPSTONE_BLOCK` |
| Lucky Miner | `lucky-miner` | rare | 8 | 82.0% | 5.0 | 28.0% | `RABBIT_FOOT` |
| Energy Surge | `energy-surge` | rare | 5 | 75.0% | 7.0 | 25.0% | `LIGHTNING_ROD` |
| Treasure Hunter | `treasure-hunter` | legendary | 5 | 60.0% | 7.0 | 18.0% | `CHEST` |

### Sword / Weapon

| Name | Internal key | Rarity | Max | Base success | Loss/level | Minimum | Icon |
|---|---|---|---:|---:|---:|---:|---|
| Critical Strike | `critical-strike` | rare | 5 | 82.0% | 8.0 | 25.0% | `NETHER_STAR` |
| Execute | `execute` | rare | 5 | 80.0% | 8.0 | 25.0% | `IRON_AXE` |
| Rampage | `rampage` | common | 5 | 78.0% | 8.0 | 22.0% | `BLAZE_POWDER` |
| Berserker | `berserker` | rare | 5 | 78.0% | 8.0 | 22.0% | `REDSTONE` |
| Plasma Edge | `plasma-edge` | epic | 5 | 72.0% | 8.0 | 18.0% | `END_CRYSTAL` |
| Armor Piercing | `armor-piercing` | rare | 5 | 70.0% | 8.0 | 18.0% | `SPECTRAL_ARROW` |
| Chain Lightning | `chain-lightning` | legendary | 5 | 65.0% | 8.0 | 15.0% | `LIGHTNING_ROD` |
| Shockwave | `shockwave` | rare | 5 | 70.0% | 8.0 | 18.0% | `WIND_CHARGE` |
| Cleave | `cleave` | rare | 5 | 72.0% | 8.0 | 18.0% | `NETHERITE_AXE` |
| Meteor Strike | `meteor-strike` | mythic | 5 | 55.0% | 7.0 | 10.0% | `FIRE_CHARGE` |
| Void Pulse | `void-pulse` | epic | 5 | 68.0% | 8.0 | 15.0% | `ENDER_EYE` |
| Life Steal | `life-steal` | legendary | 5 | 62.0% | 7.0 | 12.0% | `GLISTERING_MELON_SLICE` |
| Soul Harvest | `soul-harvest` | epic | 5 | 70.0% | 8.0 | 16.0% | `SOUL_LANTERN` |
| Hunter | `hunter` | common | 5 | 85.0% | 8.0 | 30.0% | `BOW` |
| Duelist | `duelist` | common | 5 | 80.0% | 8.0 | 25.0% | `IRON_SWORD` |
| Frostbite | `frostbite` | rare | 5 | 75.0% | 8.0 | 20.0% | `PACKED_ICE` |
| Venom | `venom` | rare | 5 | 72.0% | 8.0 | 18.0% | `SPIDER_EYE` |
| Disarm | `disarm` | common | 5 | 65.0% | 8.0 | 15.0% | `TRIPWIRE_HOOK` |
| Final Blow | `final-blow` | common | 5 | 68.0% | 8.0 | 15.0% | `TOTEM_OF_UNDYING` |

### All armor

| Name | Internal key | Rarity | Max | Base success | Loss/level | Minimum | Icon |
|---|---|---|---:|---:|---:|---:|---|
| Reinforced | `reinforced` | rare | 5 | 85.0% | 8.0 | 30.0% | `IRON_BLOCK` |
| Energy Shield | `energy-shield` | epic | 5 | 72.0% | 8.0 | 18.0% | `AMETHYST_SHARD` |
| Last Stand | `last-stand` | epic | 5 | 68.0% | 8.0 | 15.0% | `TOTEM_OF_UNDYING` |
| Plasma Resistance | `plasma-resistance` | common | 5 | 78.0% | 8.0 | 22.0% | `CRYING_OBSIDIAN` |
| Earthquake | `earthquake` | common | 5 | 65.0% | 8.0 | 15.0% | `MAGMA_BLOCK` |
| Thorns Pulse | `thorns-pulse` | common | 5 | 70.0% | 8.0 | 18.0% | `POINTED_DRIPSTONE` |
| Regeneration Core | `regeneration-core` | rare | 5 | 68.0% | 8.0 | 15.0% | `GHAST_TEAR` |
| Guardian | `guardian` | rare | 5 | 75.0% | 8.0 | 20.0% | `PRISMARINE_CRYSTALS` |
| Emergency Barrier | `emergency-barrier` | legendary | 5 | 58.0% | 7.0 | 10.0% | `SHIELD` |
| Unbreakable Will | `unbreakable-will` | mythic | 5 | 50.0% | 7.0 | 8.0% | `HEART_OF_THE_SEA` |

### Helmet

| Name | Internal key | Rarity | Max | Base success | Loss/level | Minimum | Icon |
|---|---|---|---:|---:|---:|---:|---|
| Night Vision | `night-vision` | common | 1 | 90.0% | 0.0 | 90.0% | `ENDER_EYE` |
| Target Scanner | `target-scanner` | common | 5 | 75.0% | 5.0 | 20.0% | `SPYGLASS` |
| Threat Detection | `threat-detection` | common | 5 | 72.0% | 5.0 | 18.0% | `SCULK_SENSOR` |
| Experience Sensor | `experience-sensor` | common | 5 | 68.0% | 6.0 | 15.0% | `EXPERIENCE_BOTTLE` |
| Oxygen Recycler | `oxygen-recycler` | common | 5 | 80.0% | 5.0 | 25.0% | `TURTLE_HELMET` |
| Mind Shield | `mind-shield` | common | 5 | 68.0% | 6.0 | 15.0% | `ECHO_SHARD` |
| Treasure Vision | `treasure-vision` | legendary | 5 | 60.0% | 7.0 | 10.0% | `ENDER_CHEST` |

### Chestplate

| Name | Internal key | Rarity | Max | Base success | Loss/level | Minimum | Icon |
|---|---|---|---:|---:|---:|---:|---|
| Reactive Armor | `reactive-armor` | rare | 5 | 65.0% | 6.0 | 12.0% | `OBSERVER` |
| Core Overload | `core-overload` | epic | 5 | 55.0% | 7.0 | 10.0% | `RESPAWN_ANCHOR` |
| Damage Converter | `damage-converter` | common | 5 | 62.0% | 6.0 | 12.0% | `REDSTONE_LAMP` |
| Guardian Pulse | `guardian-pulse` | common | 5 | 58.0% | 7.0 | 10.0% | `BEACON` |

### Leggings

| Name | Internal key | Rarity | Max | Base success | Loss/level | Minimum | Icon |
|---|---|---|---:|---:|---:|---:|---|
| Speed Boost | `speed-boost` | rare | 5 | 78.0% | 5.0 | 25.0% | `SUGAR` |
| Mining Aura | `mining-aura` | rare | 5 | 68.0% | 6.0 | 15.0% | `GOLDEN_PICKAXE` |
| Kinetic Charge | `kinetic-charge` | common | 5 | 65.0% | 6.0 | 12.0% | `PISTON` |
| Adrenaline | `adrenaline` | common | 5 | 67.0% | 6.0 | 15.0% | `RABBIT_FOOT` |
| Phase Step | `phase-step` | epic | 5 | 55.0% | 7.0 | 8.0% | `CHORUS_FRUIT` |
| Momentum | `momentum` | common | 5 | 72.0% | 5.0 | 20.0% | `MINECART` |
| Stability | `stability` | common | 5 | 78.0% | 5.0 | 25.0% | `ANVIL` |
| Energy Reserve | `energy-reserve` | common | 5 | 62.0% | 6.0 | 12.0% | `REDSTONE_BLOCK` |

### Boots

| Name | Internal key | Rarity | Max | Base success | Loss/level | Minimum | Icon |
|---|---|---|---:|---:|---:|---:|---|
| Feather Core | `feather-core` | rare | 5 | 82.0% | 5.0 | 30.0% | `FEATHER` |
| Double Jump | `double-jump` | legendary | 5 | 60.0% | 7.0 | 10.0% | `FIREWORK_ROCKET` |
| Rocket Jump | `rocket-jump` | legendary | 5 | 52.0% | 7.0 | 8.0% | `FIREWORK_STAR` |
| Shock Landing | `shock-landing` | common | 5 | 65.0% | 6.0 | 12.0% | `HEAVY_CORE` |
| Magnet | `magnet` | rare | 5 | 72.0% | 5.0 | 20.0% | `HOPPER` |
| Trailblazer | `trailblazer` | common | 5 | 68.0% | 6.0 | 15.0% | `BLAZE_POWDER` |
| Lava Walker | `lava-walker` | common | 5 | 58.0% | 7.0 | 10.0% | `MAGMA_CREAM` |
| Gravity Control | `gravity-control` | epic | 5 | 55.0% | 7.0 | 8.0% | `SHULKER_SHELL` |
| Dash | `dash` | epic | 5 | 60.0% | 7.0 | 10.0% | `BREEZE_ROD` |
| Void Step | `void-step` | mythic | 5 | 48.0% | 7.0 | 6.0% | `ENDER_PEARL` |

## Source files for rollback

The full configuration and implementation are retained in the immutable Git commit above:
- [`pickaxe.yml`](https://github.com/SvenSchuitemaker/ExoCore/blob/2f4b6c373c08474be0ada8594ada38d07930ea47/src/main/resources/pickaxe.yml)
- [`equipment.yml`](https://github.com/SvenSchuitemaker/ExoCore/blob/2f4b6c373c08474be0ada8594ada38d07930ea47/src/main/resources/equipment.yml)
- [`enchanting.yml`](https://github.com/SvenSchuitemaker/ExoCore/blob/2f4b6c373c08474be0ada8594ada38d07930ea47/src/main/resources/enchanting.yml)
- [`PickaxeEnchantment.java`](https://github.com/SvenSchuitemaker/ExoCore/blob/2f4b6c373c08474be0ada8594ada38d07930ea47/src/main/java/com/svenschuitemaker/exocore/enchant/PickaxeEnchantment.java)
- [`EquipmentEnchantment.java`](https://github.com/SvenSchuitemaker/ExoCore/blob/2f4b6c373c08474be0ada8594ada38d07930ea47/src/main/java/com/svenschuitemaker/exocore/equipment/EquipmentEnchantment.java)
- [`EnchantmentRarity.java`](https://github.com/SvenSchuitemaker/ExoCore/blob/2f4b6c373c08474be0ada8594ada38d07930ea47/src/main/java/com/svenschuitemaker/exocore/enchant/EnchantmentRarity.java)
- [`EnchantmentRegistry.java`](https://github.com/SvenSchuitemaker/ExoCore/blob/2f4b6c373c08474be0ada8594ada38d07930ea47/src/main/java/com/svenschuitemaker/exocore/enchant/gui/EnchantmentRegistry.java)
- [`PickaxeEffectListener.java`](https://github.com/SvenSchuitemaker/ExoCore/blob/2f4b6c373c08474be0ada8594ada38d07930ea47/src/main/java/com/svenschuitemaker/exocore/listener/PickaxeEffectListener.java)
- [`EquipmentEffectListener.java`](https://github.com/SvenSchuitemaker/ExoCore/blob/2f4b6c373c08474be0ada8594ada38d07930ea47/src/main/java/com/svenschuitemaker/exocore/listener/EquipmentEffectListener.java)
- [`EnchantmentPitService.java`](https://github.com/SvenSchuitemaker/ExoCore/blob/2f4b6c373c08474be0ada8594ada38d07930ea47/src/main/java/com/svenschuitemaker/exocore/enchant/EnchantmentPitService.java)

The old `token-finder` key is an alias of `credit-finder`, not another enchantment. The GUI registry has older, hard-coded equipment max-level values (often 10); the above list uses the actual enum defaults and YAML values, which agree for all 71 entries. Forge powerups, dust, runes and events are not enchantments and are excluded.

## Migration design (proposed, not implemented)

- Define a single source of truth for enchantment attributes: item category, rarity, level cap, icon, effect and prerequisite keys/levels.
- Rarities: Simple, Uncommon, Elite, Ultimate, Legendary, Godly. A new item may only roll eligible Simple roots.
- Example: Efficiency (Simple) → Heavy Efficiency (Uncommon) after Efficiency reaches its configured maximum. This example is the requested unlock rule, not a verified full external tree. Other paths will be determined for ExoCore's own balance.
- Filter locked and maxed nodes out before generating Forge options. Check prerequisites again before applying a choice; random books, rerolls, powerups, extraction and admin paths need an explicit policy so they do not inadvertently bypass progression.
- Use one registry for Forge offers, item lore, books, effects and encyclopedia GUI. Validate missing prerequisites, circular dependencies, invalid item types and unattainable levels.
- Preserve the existing Forge animations, energy/XP, success/failure, dust and events unless a deliberate change is approved.
- Decide how to handle already-enchanted player items, books, and live server configuration before deleting legacy IDs. This archive alone does not back up database or item data.
