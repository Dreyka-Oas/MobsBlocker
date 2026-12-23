# Mobs Blocker

<img src="src/common/resources/logo.png" width="128" alt="Mobs Blocker icon">

Choose which mobs may appear on your server, and how: in nature, from a spawner, from an egg or from a command. Set it
from a screen in the game, with commands, or in a file.

**Required:** [Fabric API](https://modrinth.com/mod/fabric-api) on Fabric only.
[OasCore](https://github.com/Dreyka-Oas/OasCore), which holds the settings, is inside the jar.

Server side: players do not need the mod to join. A player who has it also gets the settings screen.

| Without the mod | Monsters blocked |
|---|---|
| ![A village at night, monsters everywhere](web/public/assets/img/night-with-pc.webp) | ![The same village at night, no monster](web/public/assets/img/night-without-pc.webp) |

[Guide with films and command maker](https://mobs-blocker.persodreykaoas.workers.dev) ·
[Modrinth](https://modrinth.com/mod/mobsblocker) ·
[CurseForge](https://www.curseforge.com/minecraft/mc-mods/mobblocker) ·
[Support on Patreon](https://www.patreon.com/DreykaOas)

## Versions

| Minecraft | Fabric | NeoForge | Forge |
|---|---|---|---|
| 1.20.1 | yes | | yes |
| 1.21.1, 1.21.4, 1.21.8, 1.21.11 | yes | yes | yes |
| 26.1.2, 26.2, 26.3 | yes | yes | yes |
| 26.4.1 | yes | yes (NeoForge beta) | yes |

Put the jar of your Minecraft version and loader in the `mods` folder of the server, or of your own game to play alone.

## Commands

They need the owner level (4), which can be changed in the settings.

| Command | What it does |
|---|---|
| `/spawnblocker config` | tells how to open the settings screen |
| `/spawnblocker add <mob> <rules>` | sets the rules of one mob |
| `/spawnblocker preset <group> <rules>` | sets the rules of a group: `monsters`, `creatures`, `ambient`, `water`, `misc` |
| `/spawnblocker global <rules>` | sets the rules of every mob |
| `/spawnblocker remove <mob>`, `remove preset <group>`, `remove global` | removes them |
| `/spawnblocker list` | shows the rules |
| `/spawnblocker reload` | kept from older versions: the file now applies by itself |
| `/spawnblocker reset` | removes every rule |

The rules of a mob win over those of its group, and those of a group win over the global ones.

| Rule | What it blocks |
|---|---|
| `all` | everything, mobs already in the world included |
| `natural` | nature: darkness, new land, structures |
| `spawner` | spawners |
| `egg` | spawn eggs, by hand or from a dispenser |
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

`/oas mobs_blocker`, or the OAS button of the pause menu, opens the screen: one row per mob and per group, with a button
for each way to appear. Red is blocked, green is let in, and paler colours show what a mob gets from its group. On a
server, only operators of level 4 may use it.

Everything is kept in `config/oas/mobs_blocker/mobs_blocker.json`. The file can be edited while the server runs, it
applies as soon as it is saved.

| Setting | Default | Meaning |
|---|---|---|
| `enabled` | `true` | turns the whole mod on or off |
| `removeExistingMobs` | `true` | a mob blocked with `all` is also removed when its chunk loads |
| `commandPermissionLevel` | `4` | level needed for `/spawnblocker`, from 0 to 4 |
| `rules` | `{}` | the rules, as in `"minecraft:zombie": ["natural"]` or `"preset:monsters": ["all"]` |

The rules of older versions (`config/oas/mobs_blocker.json`, `config/spawnblocker.json`, `config/oas_work/mobs.oas`) are
taken over at the first start.

## Build

OasCore first: `./gradlew publishToMavenLocal` in its own folder.

Java 25, plus Java 17 and 21 for the older Minecraft versions.

```
./gradlew assemble                  # every version, jars in build/jars
./gradlew :neoforge-1.21.1:assemble # a single one
```

`src/common` holds the mod, `src/<loader>` its entry points, `src/compat` the few lines that change from one Minecraft
version to another; `versions/<loader>/<version>/gradle.properties` says which of them a jar takes.

## Bugs and ideas

[Open an issue](https://github.com/Dreyka-Oas/MobsBlocker/issues) with your Minecraft version, your loader and the log.

## License

[MIT](LICENSE)
