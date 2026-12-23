# Results of Mobs Blocker

## 2026-12-23, 1.3.0 on the jars of 2026-12-20 (OasCore 1.4.0 inside), before any change

| Run | Cells | Result |
|---|---|---|
| Unit tests, `:fabric-1.21.1:test` | 1 | 9 passed |
| Server, with the guarantee checks (55) | all 26 | 26 cells, 55/55 each |
| Game | fabric-1.20.1 | 4/11: the game crashes, NullPointerException in OasCore 1.4.0 `OptionList.focusedRow` (fixed in OasCore 1.4.1) |
| Game | forge-1.20.1 | same crash, not finished |
| Game | the 24 other cells | not run here (2026-12-20: the three 1.21.1 cells passed 11/11) |

Unit tests seen failing on broken code: rule words, old files, language keys (3 of 9 failed, code put back).
Jar test (`jars.py`) seen failing: it wants OasCore 1.4.1 and the old jars carry 1.4.0 (26/26 pass with 1.4.0).

Forge 1.21.8 and later, NeoForge 26.1.2: the script first waited for a reply these servers never send; fixed in the script, not a fault of the mod.

Joining, 2026-12-23: neoforge-1.21.1 with the mod 12/12 (OasCore 1.4.1); without the mod 3/3 on fabric, neoforge and forge 1.21.1.

## Each test seen failing, code broken on purpose, then put back

| G | Broken | Seen |
|---|---|---|
| G1 | gate takes every entity | FAIL `G1 pas un mob: boat`, `arrow`, `armor_stand` |
| G2 | a rule blocks every way | FAIL `egg laisse /summon`, `!command laisse /summon` |
| G3 | group read before the mob | FAIL `G3 mob avant groupe`, `exception none` |
| G4 | switch ignored | FAIL `mod eteint` |
| G5 | mobs already there always leave | FAIL `G5 mobs gardes` |
| G6 | old file taken over an existing one | FAIL unit test of old settings |
| G7 | commands save nothing | FAIL `G7 fichier vide`, `type faux`, `enorme` (indirect: reading the file is OasCore's) |
| G8 | command level ignored | FAIL `G8 joueur simple, niveau 1` to `4` |
| G9 | words with no rule accepted | FAIL unit test of rule words |
| G10 | refusal not announced | FAIL `refus annonce`, `G10 all avec nbt` |
| G11 | commands save nothing | FAIL `json suit`, `add command` |
| G12 | rider not taken off | FAIL `G12 cavalier sans monture` |
| G13 | not broken in code | FAIL seen only as a server that cannot be reached |
| G14 | one French key removed | FAIL unit test of language keys |
| G15 | a tick handler named in the sources | FAIL `noTickHandlerAndNoPacket` (packets of OasCore not counted) |
| G16 | jars with the old OasCore | FAIL `jars.py`, 0/26 |

## 2026-12-23, jars with OasCore 1.4.2 inside

| Run | Cells | Result |
|---|---|---|
| Server, 55 checks | all 26 | 55/55 each, 0 failed |
| Game (`client.py`) | all 26 | all checks passed, 0 failed; replayed: cells where the chat did not open at start or a key press was lost, and forge-26.1.2 (settings file left empty by the power cut of 14:00, backed up by OasCore, defaults written) |
| Upgrade from the published 1.2.0 (`upgrade.py`) | neoforge-1.21.1 | 6/6, rules and world kept |
| 1, 10, 50 connected players, mobs and rule changes (`load.py`, seed 465382) | neoforge-1.21.1 | 13/13, 0 failed; 9, 11, 19 ms per tick |
| Beside his other mods (`beside.py`: Vein Vantage 3.1.0, Custom Clear Lag 1.2.0) | neoforge-1.21.1 | other mods 4/4, 0 failed |

Joining, jars with OasCore 1.4.2: fabric-1.20.1, forge-1.20.1, neoforge-1.21.1 and neoforge-26.4.1, 12/12 with the mod and 3/3 without it, 0 failed.

Pictures (`shots.py`), 2026-12-23: shots read for all 26 cells, English and French: the refused `/summon` says the mob is blocked and the settings screen opens. Replayed: pictures taken before a slow screen had opened.

Players load (`load.py`, 1, 10, 50 players), 2026-12-23: fabric-1.20.1 13/13 (seed 652597), neoforge-1.21.1 13/13, forge-26.1.2 13/13 (seed 961336, newest game the test bots speak). First fabric run read the word `all` in the file as a lost rule: test fixed, same seed replayed.
