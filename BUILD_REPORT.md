# Verification report (2026-12-27)

| Check | Result |
|---|---|
| Core logic compiled with JDK 25 | Passed |
| 10 JUnit tests (activation, stop, speed, config, paths) | Passed |
| Versions copied from official fabric-example-mod, branch 26.2 | Done |
| Minecraft-facing code compiled | NOT RUN (Mojang and Fabric servers unreachable) |
| Gradle build, JAR, JAR/metadata validation | NOT RUN |
| Client launch, singleplayer, multiplayer | NOT RUN |

Not covered by tests: inventory, placement, movement, disconnect cleanup, key registration.
Expect possible compile errors: some Minecraft signatures (widgets, input events, inventory,
interaction) could not be checked against 26.2 sources. Movement tuning is untested in game.

## Feature status (written = in source, untested in game)
10 modes, hotbar selection, placement and rollback check, speed presets, keybinds, toggle/hold/combined,
10 GUI pages, HUD, JSON config and profiles, safety stops: all written.
Down Bridge: partial (needs terrain). Final JAR: not delivered.
