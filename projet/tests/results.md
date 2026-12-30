# Test results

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

## 2026-12-23, speed: before (commit 3e6518b, own settings) and after (1.3.0 with OasCore 1.4.2), neoforge-1.21.1

`perf.py` and `packets.py`: same world, one core each time, jars in turn, median of 6 runs (server) and of 7 before, 6 after (game), lowest to highest in brackets. Other sessions ran games meanwhile (load 8 to 26 on 14 cores): a gap smaller than the brackets is noise. Tick load: 20 mobs brought in by `/summon` and 20 removed at each tick. "10 minutes" = 12,000 ticks run without pause (`/tick sprint`), 240,000 mobs.

| CPU | Result |
|---|---|
| No rule | 5.79 ms per tick before (4.24 to 7.23), 4.89 ms after (4.50 to 6.30) |
| 100 rules | 5.16 ms per tick before (3.78 to 6.41), 4.80 ms after (4.30 to 5.95) |
| One spawn check, no rule | before 9.9 ns (6.7 to 12.7), after 7.3 ns (7.1 to 7.7) |
| One spawn check, 100 rules | before 13.6 ns (13.1 to 15.0), after 19.5 ns (16.6 to 25.8) |
| One entry check, no rule | before 4.5 ns (2.8 to 5.5), after 3.7 ns (3.5 to 4.0) |
| One entry check, 100 rules | before 8.8 ns (7.1 to 9.2), after 14.3 ns (9.6 to 15.9) |
| Share of the server thread, 100 rules (Flight Recorder, 1 run each, about 5,500 samples) | spawn and entry checks about 0.1 % before and after; held `/summon` reply 0.14 % after, did not exist before |

| Start-up and memory | Result |
|---|---|
| Server | start-up 28.4 s before (25.2 to 34.8), 28.9 s after (25.7 to 35.0) |
| Game, until it connects | start-up 25.4 s before (21.0 to 28.7), 25.9 s after (19.8 to 32.1) |
| Heap in use after start | memory 157 MB before (153 to 161), 164 MB after (157 to 168) |
| Heap in use after 10 minutes of spawning | memory 154.8 MB before (153.4 to 155.4), 156.9 MB after (156.3 to 157.2): nothing piles up |
| Whole server process, start then 10 minutes | memory 560 then 567 MB before, 569 then 579 MB after |

| Network, packets of the mod for one player | Result |
|---|---|
| Join, no rule | packets 0, bytes 0 before; packets 1, bytes 111 after |
| One change, 1 rule | packets 0, bytes 0 before; packets 1, bytes 138 after |
| One change, 100 rules | packets 0, bytes 0 before; packets 1, bytes 715 after (3,534 before compression) |
| 60 s idle | packets 0, bytes 0 before; packets 0, bytes 0 after |
| Settings screen opened, 100 rules | packets 1, bytes 723 before; packets 2, bytes 2,260 after |

A whole join is about 911,000 bytes with either jar. Same count in every run, one left out: a foreign connection to the relay stopped its count (relay fixed, 3 runs of each jar replayed).

security: 1.21.1 on fabric, neoforge and forge, made-up player: changes without rights, floods (3000 and 400), wrong or oversized values and paths out of the config folder all refused, 0 failed (16 checks per loader; neoforge --join 28/28). Two OasCore faults found (operator level 2 passed `commandPermissionLevel`; error log flood on neoforge), fixed in OasCore 1.4.3.
network: 0 packets in 10 s without change, 1 send for the same rule set 3 times. Each real change goes to every player with OasCore: 108 bytes for 1 rule, 1,209 for 51, 11,109 for 501.

Gains: none applied in Mobs Blocker, all checks together are about 0.1 % of the server thread.

CPU: spawn and entry checks about 0.1 % of the server thread with 100 rules; ms per tick before and after overlap.
GPU: not needed, the mod draws nothing of its own (the screen is OasCore's).

With OasCore 1.4.3 and settings kept to level 4 (1.21.1, fabric, neoforge, forge): an operator of level 2 is refused (seen failing on the jar before, `OP_LEVEL=2 client.py --forged`), made-up player 16/16 per loader.
Game suite on the new jars: fabric-1.20.1, neoforge-1.21.1, forge-26.4.1 12/12.
Server suite on all 26 new jars: 55/55 per jar.

After the code was tidied and the test scripts split, 2026-12-23, all 26 jars built again: unit tests 10/10 on fabric-1.21.1, jars 26/26, server 55/55 and game 12/12 on fabric-1.20.1, neoforge-1.21.1 and forge-26.4.1, made-up player 16/16, upgrade 6/6 and load 13/13 on neoforge-1.21.1. `measure/perf.py` and `measure/packets.py` were only loaded, not run in full.

Final jars of f4f7195, 2026-12-27: jars 26/26, server 55/55 on all 26, game 12/12 on all 26. The first game run of two lanes failed to start; rerun passed.

Final jars of 06d22e0, new icon, 2026-12-30: jars 26/26 (same icon in all 26, seen sharp in the mods list of neoforge-1.21.1), unit tests of fabric-1.21.1 passed, server 55/55 on all 26, game 12/12 on all 26. Two cells needed another run on a loaded PC: forge-1.21.1 (game not found by the test, then 12/12) and fabric-26.1.2 (start over 240 s, then 11/12 with one click and one picture lost, then game not found by the test, then 12/12). Server of neoforge-1.21.1 on a normal world with full Java: 55/55.
