# Tests of Mobs Blocker

| Run | What |
|---|---|
| `./gradlew :fabric-1.21.1:test` | unit: rule words (G3, G9), old settings files (G6), language keys (G14), no tick and no packet (G15) |
| `python3 -I projet/tests/server.py <cell>...` | real server, 55 checks: G1 to G12 |
| `python3 -I projet/tests/client.py <cell>...` | real game: settings screen, commands, spawner, nature |
| `python3 -I projet/tests/client.py --join <cell>` | player on a server: rights (G8), languages (G14) |
| `python3 -I projet/tests/client.py --join --plain <cell>` | player without the mod (G13) |
| `python3 -I projet/tests/jars.py` | the 26 jars (G16) |
