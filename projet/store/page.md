# Mobs Blocker

Too many creepers near the base, or a farm mob you never want to see again? Choose which mobs may appear on your server,
and how: in nature, from a spawner, from a spawn egg or from a command.

**Required:** [Fabric API](https://modrinth.com/mod/fabric-api) on Fabric only. OasCore is inside the file.

## Block what you want

You decide for each mob, and for each way it can appear.

- One mob, a whole group (monsters, creatures, ambient, water, misc) or every mob.
- Each way of appearing is blocked on its own. A mob blocked with `all` is also removed from the world.
- The rule of a mob wins over its group, the group wins over the global rule. `none` makes an exception.
- Set it from a screen in the game, with commands or in a file. A change applies at once.

Players do not need the mod to join. A player who has it also gets the settings screen.

![A village at night without the mod: monsters everywhere](https://mobs-blocker.persodreykaoas.workers.dev/assets/img/night-with-pc.webp)

*Above: monsters come at night. Below: the same village with monsters blocked.*

![The same village at night with monsters blocked](https://mobs-blocker.persodreykaoas.workers.dev/assets/img/night-without-pc.webp)

## Commands

They need the owner level (4), which can be changed in the settings.

| Command | What it does |
|---|---|
| `/spawnblocker add <mob> <rules>` | sets the rules of one mob |
| `/spawnblocker preset <group> <rules>` | sets the rules of a group |
| `/spawnblocker global <rules>` | sets the rules of every mob |
| `/spawnblocker remove <mob>`, `remove preset <group>`, `remove global` | removes them |
| `/spawnblocker list` | shows the rules |
| `/spawnblocker reset` | removes every rule |
| `/spawnblocker config` | tells how to open the settings screen |
| `/spawnblocker reload` | kept from older versions: the file now applies by itself |

| Rule | What it blocks |
|---|---|
| `all` | everything, mobs already in the world included |
| `natural` | nature: darkness, new land, structures |
| `spawner` | spawners |
| `egg` | spawn eggs, by hand or from a dispenser |
| `command` | `/summon` without NBT data |
| `!natural`, `!spawner`, `!egg`, `!command` | everything except that one |
| `none` | nothing: an exception to the group or global rules |

```
/spawnblocker preset monsters natural
/spawnblocker add minecraft:zombie none
/spawnblocker add minecraft:creeper natural spawner
```

## Settings

`/oas mobs_blocker`, or the OAS button of the pause menu, opens the screen. On a server, only
operators of level 4 may use it. The file is `config/oas/mobs_blocker/mobs_blocker.json`.

| Setting | Default | Meaning |
|---|---|---|
| `enabled` | `true` | turns the whole mod on or off |
| `removeExistingMobs` | `true` | a mob blocked with `all` is also removed when its chunk loads |
| `commandPermissionLevel` | `4` | level needed for `/spawnblocker`, from 0 to 4 |
| `rules` | `{}` | the rules, as in `"minecraft:zombie": ["natural"]` or `"preset:monsters": ["all"]` |

## Good to know

| Minecraft | Fabric | NeoForge | Forge |
|---|---|---|---|
| 1.20.1 | yes | | yes |
| 1.21.1, 1.21.4, 1.21.8, 1.21.11 | yes | yes | yes |
| 26.1.2, 26.2, 26.3 | yes | yes | yes |
| 26.4.1 | yes | yes (NeoForge beta) | yes |

- English and French.
- Rules from older versions are taken over at the first start.
- Files for every version and loader arrive over the next days.

Found a bug or have an idea? [Open an issue](https://github.com/Dreyka-Oas/MobsBlocker/issues).

<sub>[Guide and command maker](https://mobs-blocker.persodreykaoas.workers.dev) · [Modrinth](https://modrinth.com/mod/mobsblocker) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/mobblocker) · [Source](https://github.com/Dreyka-Oas/MobsBlocker) · [Support on Patreon](https://www.patreon.com/DreykaOas)</sub>
