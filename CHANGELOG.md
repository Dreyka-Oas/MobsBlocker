# Changelog

## 1.3.0

New
- Fabric, NeoForge and Forge files for 1.20.1 (Fabric and Forge), 1.21.1, 1.21.4, 1.21.8, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4.1.
- `/oas mobs_blocker` opens a settings screen, with a search for mobs. A change is saved at once.
- On a server, only operators of level 4 may change the settings from the screen.
- New rule `none`: an exception for one mob when its group is blocked.
- The settings are in `config/oas/mobs_blocker/mobs_blocker.json`. Your old rules are taken over.
- The command level, the removal of mobs already there and the whole mod can be set or turned off.
- `/summon` now says when the mob is blocked, instead of announcing it.
- The screen and the answers of the commands are in English and French.

Changed
- Two contrary words typed together, such as `!natural !egg`, now remove both ways. Before, only the first one counted.
