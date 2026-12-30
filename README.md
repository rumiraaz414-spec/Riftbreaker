# Riftbreaker (Minecraft 1.20.1, Forge)

## How to play
1. Mine **Chronium ore** (iron pickaxe, below Y 48). Smelt it.
2. Craft a **Temporal Circuit**, then a **Rift Device**. Visit The Overrun and The Long Winter.
3. Cause a **nexus event** (10 kills in a day, 1 boss, killing a variant, looting another universe, staying 10 minutes). MVA Hunters arrive.
4. Kill a hunter for a **MVA Badge** and craft a **TemPad**. Three hunter hits prunes you to the **Void**.
5. In the Void, loot a broken ship and craft a **Scrap TemPad**.
6. In MVA headquarters, use the glowing gate to reach the **World Tree**.
7. Defeat the **God of the Multiverse**. Take the World Heart. Incursions begin.
8. Choose: use the heart on the wooden figure to **restore** everything, or hold it in your off hand and use the **Matter Device** for **Battleworld**.

All recipes show in the recipe book / JEI, and are in `src/main/resources/data/riftbreaker/recipes`.

## Settings
`config/riftbreaker-common.toml`: `worldsCanBeDestroyed`, `incursionMinutes`.
Destroyed universes are locked, not deleted. Operators can run `/riftbreaker reset`.

## Build
Java 17: `gradle build` (Gradle 8.8). The jar appears in `build/libs`.
Or push to GitHub and download it from the Actions tab.
