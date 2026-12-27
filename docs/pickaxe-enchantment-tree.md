# ExoCore pickaxe tree (phase 1)

Original ExoCore progression with configurable prerequisite keys in `pickaxe-tree.yml`. Each prerequisite must reach its current configured maximum. The Forge rolls from eligible nodes only; an enchantment with a maxed level is excluded. Pickaxe tiers are fixed to the tree definitions; other equipment retains its existing rarity system.

| Node | Tier | Max | Requires (max) | Effect |
|---|---|---:|---|---|
| Efficiency | SIMPLE | 5 | None | Increases mining speed. |
| Heavy Efficiency | UNCOMMON | 5 | efficiency | Adds mining speed. |
| Absolute Efficiency | ELITE | 6 | heavy-efficiency | Adds further mining speed. |
| Momentous Efficiency | ULTIMATE | 6 | absolute-efficiency | Increases mining speed further. |
| Momentum | LEGENDARY | 5 | momentous-efficiency | Sometimes grants a temporary Haste boost while mining. |
| Blockbreaker | SIMPLE | 5 | None | Can break a short line of mine nodes. |
| Fracture | UNCOMMON | 6 | blockbreaker | Can break a vertical column of mine nodes. |
| Shatter | ELITE | 6 | fracture | Can break nearby mine nodes. |
| Powerball | ULTIMATE | 5 | shatter | Can mine a tunnel in the direction you face. |
| Experience | SIMPLE | 5 | None | Increases player Mining XP. |
| Knowledge Surge | UNCOMMON | 5 | experience | Adds a bonus to player Mining XP. |
| Stellar Insight | LEGENDARY | 5 | energy-flow | Adds a larger bonus to player Mining XP. |
| Energy Flow | ELITE | 5 | knowledge-surge | Increases XP stored on the pickaxe for the Forge. |
| Lucky | SIMPLE | 3 | None | Sometimes grants extra ore drops. |
| Ore Harvest | UNCOMMON | 5 | lucky | Increases ore drops. |
| Crystal Seeker | ELITE | 5 | ore-harvest | Can discover unrefined gems. |
| Credit Pulse | ULTIMATE | 5 | crystal-seeker | Can discover bonus Credits. |
| Cosmic Luck | LEGENDARY | 6 | credit-pulse | Can discover Ancient Fragments. |
| Forge Heart | GODLY | 5 | cosmic-luck, momentum | Can automatically smelt mined ore. |

## Deployment and migration

This version uses separate `tree_enchant_*` persistent item keys and `pickaxe-tree-v1` stored book kind. Existing legacy enchantment tags and books are not deleted, but have no active effects in the new tree. Existing item level, stored XP and blocks mined remain unchanged. Back up the world and player inventories before deployment and decide whether to reimburse or migrate old enchantments. The old server `pickaxe.yml` is preserved on disk; new settings are loaded from `pickaxe-tree.yml`. No automatic reset of player inventories is performed.

The 19 nodes have 98 combined maximum ranks, excluding failed Forge attempts. These values and effects are initial ExoCore balance proposals, not a reconstruction of another server's catalog. Equipment and armor are unchanged. The Forge animations, XP requirements, success/failure, pity and powerups are retained. The encyclopedia shows prerequisites; extraction/purification only allows leaf nodes, and stored books must also satisfy prerequisites.

Test `PickaxeTreeRulesTest.main` covers roots, max prerequisites, invalid links, cycle rejection, multiple dependencies and removal guards. Full Spigot server testing is still needed before deployment.
