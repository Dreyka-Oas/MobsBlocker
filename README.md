# Mobs Blocker

Choose which mobs may appear on your server, and how: in nature, from a spawner, from an egg or from a command. Set it
from a screen in the game, with commands, or in a file.

Server side: players do not need the mod to join. A player who has it also gets the settings screen.

Guide with films, command maker and every setting: https://mobs-blocker.persodreykaoas.workers.dev

## Versions

| Minecraft | Fabric | NeoForge | Forge |
|---|---|---|---|
| 1.20.1 | yes | | yes |
| 1.21.1, 1.21.4, 1.21.8, 1.21.11 | yes | yes | yes |
| 26.1.2, 26.2, 26.3 | yes | yes | yes |
| 26.4.1 | yes | yes (NeoForge beta) | yes |

Fabric needs [Fabric API](https://modrinth.com/mod/fabric-api).

## Commands

They need the owner level (4), which can be changed in the settings.

| Command | What it does |
|---|---|
| `/spawnblocker config` | opens the settings screen |
| `/spawnblocker add <mob> <rules>` | sets the rules of one mob |
| `/spawnblocker preset <group> <rules>` | sets the rules of a group: `monsters`, `creatures`, `ambient`, `water`, `misc` |
| `/spawnblocker global <rules>` | sets the rules of every mob |
| `/spawnblocker remove <mob>`, `remove preset <group>`, `remove global` | removes them |
| `/spawnblocker list` | shows the rules |
| `/spawnblocker reload` | reads the file again now |
| `/spawnblocker reset` | removes every rule |

The rules of a mob win over those of its group, and those of a group win over the global ones.

| Rule | What it blocks |
|---|---|
| `all` | everything, mobs already in the world included |
| `natural` | nature: darkness, new land, structures |
| `spawner` | spawners |
| `egg` | spawn eggs |
| `command` | `/summon` without NBT data |
| `!natural`, `!spawner`, `!egg`, `!command` | everything except that one |
| `none` | nothing: an exception to the group or global rules |

Examples:

```
/spawnblocker preset monsters natural
/spawnblocker add minecraft:zombie none
/spawnblocker add minecraft:creeper natural spawner
```

## Settings

`config/oas/mobs_blocker.json`, also read again while the server runs.

| Setting | Default | Meaning |
|---|---|---|
| `enabled` | `true` | turns the whole mod on or off |
| `remove_existing_mobs` | `true` | a mob blocked with `all` is also removed when its chunk loads |
| `command_permission_level` | `4` | level needed for the commands and the screen |
| `file_check_seconds` | `1` | how often the file is checked for changes |
| `rules` | `{}` | the rules, as in `"minecraft:zombie": ["natural"]` or `"preset:monsters": ["all"]` |

The rules of older versions (`config/spawnblocker.json`, `config/oas_work/mobs.oas`) are taken over at the first start.

## Build

Java 25, plus Java 8, 17 and 21 for the older Minecraft versions.

```
./gradlew assemble                  # every version, jars in build/jars
./gradlew :neoforge-1.21.1:assemble # a single one
```

`src/common` holds the mod, `src/<loader>` its entry points, `src/compat` the few lines that change from one Minecraft
version to another; `versions/<loader>/<version>/gradle.properties` says which of them a jar takes.

## License

[MIT](LICENSE)
