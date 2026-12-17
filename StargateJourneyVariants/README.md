# Stargate Journey Variants

Five new looks for **Stargate Journey's Milky Way stargate** on Minecraft 1.20.1. They change the real gate in your world: stone, chevron lights, event horizon and kawoosh.

| Variant | id | Look |
|---|---|---|
| Origins | `sgcvariants:milky_way_origins` | the Giza gate of 1939: weathered, dusty stone with worn specks, amber chevrons, a faded film-toned horizon |
| Continuum | `sgcvariants:milky_way_continuum` | the gate found frozen in the Arctic: frosted blue-grey stone flecked with ice, an icy horizon |
| Ark of Truth | `sgcvariants:milky_way_ark_of_truth` | an Ancient gate in aged gold, white-gold chevrons, a wormhole of golden light |
| Infinity | `sgcvariants:milky_way_infinity` | the cartoon gate of the animated series: pale stone with ink-dark shading, lime-yellow chevrons, a pale whirlpool |
| Nox | `sgcvariants:milky_way_nox` | the gate in the forest of the Nox homeworld (SG-1, "The Nox"): weathered grey-green stone with moss in its grooves and over its faces, pale lichen, orange chevrons, a blue horizon with a touch of forest green |

![Variant textures](../imgs/VariantPack.png)

*The textures of each variant: the gate texture sheet, a lit chevron, and one frame of the event horizon. Top: Origins, Continuum. Middle: Ark of Truth, Infinity. Bottom: Nox.*

The [Gate Room and the Personal Dialer](../StargateCommand/) recognise these variant names and switch their screens to the matching look by themselves. For Nox they need their Nox look, which is in a pull request that is not merged yet ([#45](https://github.com/jarae1205-cpu/StargateJourney-ComputerCraft-Programs/pull/45)); until then a Nox gate shows the ordinary Milky Way look on their screens.

## Install

`StargateJourneyVariants-1.20.1.zip` is a resource pack and a data pack in one file:

1. Put it in `.minecraft/resourcepacks` and turn it on (the textures).
2. Put the same zip in your world's `datapacks` folder (the variant definitions and recipes). On a server, put it in the world's `datapacks` folder on the server and give the zip to players as a resource pack.

Or install the [Stargate Command Addon](../StargateCommandAddon/) mod, which carries this pack inside it, so there is nothing else to set up. The addon's current jar was built before Nox and carries only the first four; for Nox, use this zip as well until the addon is next built (its build takes the pack from this folder).

## Use

Make a variant crystal in Stargate Journey's crystallizer, starting from a blank Stargate Variant Crystal:

| Variant | Primary | Secondary |
|---|---|---|
| Origins | chiseled sandstone | naquadah |
| Continuum | blue ice | naquadah |
| Ark of Truth | gold block | naquadah |
| Infinity | lime dye | book |
| Nox | moss block | naquadah |

Then use the crystal on a Milky Way stargate. In creative, or with cheats:

```
/give @p sgjourney:stargate_variant_crystal{Variant:"sgcvariants:milky_way_origins"}
```

Stargate Journey's client config option `stargate_variants` must be on (it is by default).

## Rebuild

`tools/make_variants.py` builds the pack from Stargate Journey's own Milky Way textures (it needs Python with Pillow):

```
python3 tools/make_variants.py <StargateJourney checkout> pack StargateJourneyVariants-1.20.1.zip
```

Each variant is a few colour ramps in that script, so new ones are easy to add.

## License

The textures are recoloured from Stargate Journey's textures, which are CC BY-NC-SA 4.0 (Povstalec and contributors). This pack is shared under the same license; see [LICENSE.txt](LICENSE.txt). The script that makes it, `tools/make_variants.py`, is MIT ([LICENSE](../LICENSE)).

Tested inside the [Stargate Command Addon](../StargateCommandAddon/): Origins, Continuum, Ark of Truth and Infinity and their crystallizer recipes loaded on a dedicated Forge 1.20.1 server with Stargate Journey 0.6.54. In a Minecraft 1.20.1 client, the four looks and their event horizons rendered on Stargate Journey gates (see the [picture in the addon's README](../StargateCommandAddon/README.md#tested)).

**Nox has not been tried in a game yet.** It is made by the same script as the other four. Its variant file and crystallizer recipe have the same format as Stargate Journey 0.6.55's own variants. The 0.6.55 jar's Milky Way textures are the same as the ones the script recolours, and the other four variants still come out byte for byte the same.
