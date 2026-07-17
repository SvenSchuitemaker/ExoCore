# ExoCore Phase 1

Fresh ExoCore foundation for Spigot 1.21.8 and Java 21.

## Mine design

ExoCore does not generate or fill prison-style mines. The server map contains the caves, drilling platforms, tunnels and ore nodes.

A mine claim is only used to:

- recognize the mine area;
- show a title when a player enters;
- protect the hand-built map;
- turn matching ores into respawning resource nodes;
- award custom drops, Mining XP and Credits.

Transport is handled by the server's warp plugin. ExoCore has no `/mine` command.

## Creating a mine area

Stand at the first outer corner:

```text
/mineadmin pos1
```

Stand at the opposite outer corner:

```text
/mineadmin pos2
```

Save the area:

```text
/mineadmin create coal
```

Supported types:

- coal
- iron
- lapis
- redstone
- gold
- diamond

All existing matching ores inside the area become resource nodes. No blocks are generated or replaced when the area is created.

## Resource node behavior

Example for Coal Mine:

1. Player mines Coal Ore or Deepslate Coal Ore.
2. Player receives a Coal Chunk, Mining XP and Credits.
3. The ore changes into Stone.
4. After the configured delay it returns as the exact original ore variant.

Temporary nodes are restored when ExoCore reloads or the server shuts down cleanly.

## Mine entry titles

Walking or teleporting into an area shows a title such as:

```text
COAL MINE
Mining Level 1 Area
```

The title is shown once when entering, not continuously while walking inside the same area.

## Protection

Normal players can only break the correct ore nodes and cannot place blocks inside claimed mine areas. Operators have `exocore.admin.bypass` by default for map editing.

## Commands

```text
/mineadmin pos1
/mineadmin pos2
/mineadmin create <type>
/mineadmin info <type>
/mineadmin delete <type>
/mineadmin list
/ship
/spawn
/setspawn
/profile
/sellall
/exocore reload
```

## Build

```bash
mvn clean package
```

Output:

```text
target/ExoCore.jar
```
