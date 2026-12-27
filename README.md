# AeroBridge 1.0.0 (Minecraft Java 26.2, Fabric, client-side)

**Status: source release, NOT yet compiled against Minecraft. See BUILD_REPORT.md.**

Use only in singleplayer, or on servers whose rules explicitly allow automation. Elsewhere it can get you banned.

## Build
- Cloud: push this folder to a GitHub repository, open Actions > build, download AeroBridge-jar.
- Local: install JDK 25, then `./gradlew build` (Windows: `gradlew.bat build`). JAR is in `build/libs/`.

## Install
1. Install Fabric Loader 0.20.1+ for Minecraft 26.2.
2. Put Fabric API 0.161.2+26.2 and AeroBridge-1.0.0.jar in the `mods` folder.

## Use
Stand near the middle of a solid block, hold blocks in the hotbar, face the way you want to go, press a key.
M menu, G straight toggle, H straight hold, J zigzag, K diagonal, L stair, U up, I down, O ninja,
P custom, \ emergency stop. Left and Right are unbound by default.
L clashes with Advancements and P with Social Interactions in vanilla: rebind one side.
Custom pattern letters: F B L R (flat), U (stack on top), V (forward and one down).

## Troubleshooting
- "Server not on your allowed list": enable the permission switch on the Dashboard while connected.
- "Set Sneak to Hold": change Sneak from Toggle to Hold in Controls.
- "Stuck": move to a block centre, lower speed, raise Confirm ticks.
- Down stops in open air: expected, see limitations.
- Build fails: send the first error lines from the log.
- Broken settings: delete config/aerobridge.json (a corrupt file is backed up as .bak).

## Design decisions
- Key bindings persist in Minecraft's options.txt, not duplicated in the JSON.
- One paged screen replaces several screen classes; mode geometry is data (patterns) instead of ten classes.
- Vanilla movement keys, raycasts and interaction calls only. No packets forged, no anti-cheat evasion.

## Known limitations
- Down Bridge needs terrain to place against. From the top of a floating bridge the underside faces
  are not visible, so a true mid-air downward bridge is not possible without breaking blocks.
- Hotbar blocks only; full solid, non-falling blocks without block entities.
- Start direction snaps to north/south/east/west.
- Maximum placement rate is one per 2 ticks, and in practice lower because of server confirmation.
