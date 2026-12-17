# Stargate Nox

A Stargate mod for **Minecraft 1.20.1** (Forge 47): the mossy Nox Stargate, and a **gate row** of seven more gates, each with its own DHD: the gates of the film, SG-1, the Tollan, the Ori, Atlantis, Universe and Infinity. The Tollan and Infinity gates are new in 1.4.0.

![The gate row](../imgs/StargateNoxGateRow.jpg)

*In a Minecraft 1.20.1 client with JSG 6.0.0.10 and JSG: Core 1.0.0.3. The Gate Row, left to right: Movie, Milky Way, Nox, Tollan, Ori, Pegasus, Universe and Infinity, each with its DHD in front. The Tollan gate has dialed the Infinity gate.*

## The gate row

| Gate | Look | Its DHD |
|---|---|---|
| **Milky Way Stargate** | grey ring that turns, orange chevrons | Nox DHD |
| **Movie Stargate** | darker, warmer stone, amber chevrons | **Movie DHD**: bronze, red dome |
| **Pegasus Stargate** | pale blue ring that stays still while a light runs round its glyphs to each chevron | **Pegasus DHD**: steel blue, blue dome |
| **Ori Stargate** | black segmented ring, pale blue-white lights | **Ori DHD**: black, gold glyphs, white dome |
| **Universe Stargate** | dark ring that turns as a whole while it dials, nine white lights | **Universe DHD**: speckled granite, green dome |
| **Tollan Stargate** (new in 1.4.0) | the Tollan's own gate: a slim pale silver ring with no symbols, which does not turn. Each chevron's light warms up while it is encoded, then locks | **Tollan DHD**: pale silver, light blue dome |
| **Infinity Stargate** (new in 1.4.0) | the gate from the animated series: pale cartoon gate with ink outlines, black glyphs on a turning ring, dark chevrons that light lime-yellow, a white whirlpool with ink spirals | **Infinity DHD**: flat cartoon colours, lime dome |

They work like the Nox Stargate: the whole 7 x 7 gate goes up at once, a DHD within 24 blocks dials it, and they take an iris, a name from an anvil and CC: Tweaked. Any gate of the mod dials any other.

With **Just Stargate Mod** installed, the Milky Way, Movie, Pegasus, Universe and Tollan gates are drawn with JSG's own models and textures for those gates. They are read from your JSG when the game loads, and nothing of JSG's is copied into the mod. The Ori and Infinity gates, and all of them without JSG, use the mod's own rings in that gate's colours.

The **Gate Row** item builds all eight gates, the Nox Stargate too, 10 blocks apart on a stone-brick plaza, each with a lit lane and its DHD in front. Left to right they are in the order the series met them: Movie, Milky Way, Nox, Tollan, Ori, Pegasus, Universe and Infinity. Right-click the ground facing where you want the row (it needs about 81 x 19 blocks).

![The Tollan and Infinity gates dialing](../imgs/StargateNoxTollanInfinity.jpg)

*Left: the Tollan gate, drawn with JSG's Tollan model, dialing the Infinity gate: four chevrons locked, the kawoosh, and the open wormhole when the Infinity gate dials it back. Right: the Infinity gate dialing the Tollan gate: four chevrons lit lime-yellow, the kawoosh, and its whirlpool with ink spirals.*

![Dialing](../imgs/StargateNoxDialing.jpg)

*From 1.3.0's five-gate row: Milky Way dialing the Movie gate, Pegasus dialing Universe (the light runs round its glyphs to each chevron), and Universe dialing Ori.*

![The DHDs](../imgs/StargateNoxDHDs.jpg)

*The DHDs in the row's order. Top: Movie, the Nox DHD (Milky Way's), the Carter DHD (the Nox gate's) and Tollan. Bottom: Ori, Pegasus, Universe and Infinity.*

## Also in the mod

- The **Nox Stargate**, Nox, Carter and curved DHDs, an iris, and the Nox Gate Dais.
- Twelve gate ramps and platforms that build a gate on top. Hold any of the mod's gates in your other hand.
- With JSG 6 and JSG: Core, JSG Nox, Atlantis and Ori gates that are real JSG gates.
- With CC: Tweaked, run `noxgate` on a computer next to a gate or DHD.

Recipes and how to install it are in [INSTALL.txt](./INSTALL.txt). The built jar is in [dist](./dist/).

## Building

```bash
./gradlew build
```

The jar for players is `build/libs/stargatenox-1.4.0.jar`. ForgeGradle 7 needs Java 8, 17 and 25 toolchains; Gradle downloads them if it can.

`tools/make_resources.py` makes the gate row's textures, models, loot tables, recipes and names. The DHD textures are recoloured from the SGCraft DHD, and the Infinity gate's black glyphs are traced from the gate's own glyph texture.

`./gradlew runClient -Prig=row` starts a test client that builds the row, takes pictures of each gate and DHD, dials four of the gates (Milky Way to Movie, Tollan to Infinity and back, Pegasus to Universe) and quits. Add `-PownRings` to see the gates without JSG's models. The pictures go to `run/client/screenshots`.

## Credits

The gate symbols and the round DHD model come from [SGCraft](https://github.com/gcewing/SGCraft) by Greg Ewing (MIT licence, see `src/main/resources/LICENSE-SGCraft.txt`). The source of 1.2.0 was recovered from its jar; 1.3.0 and 1.4.0 are built from it.
