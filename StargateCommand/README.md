# Stargate Command

Four monitor programs, a GDO for pocket computers and a shared library for ComputerCraft stargates:

- **Gate Room**: an SGC style gate room screen. The gate is drawn in the look of its series or its mod, the chevrons lock one by one, the inner ring turns, the wormhole forms with a kawoosh and the iris closes over it. The [Console](#console) look lays it all out as a dialing console instead.
- **[Gate Control](#gate-control)**: touch screens on up to three monitors. One to tap an address together, with bookmarks and a hand scan, one for the state of the gate, and one that shows the gate itself.
- **Gate Network Hub**: a touch screen of destination cards. Each card has its own portal colour and a tab (Milky Way, Pegasus, Crossover...). Tap a card to dial it.
- **[Dial Home Device](#dial-home-device)**: the DHD from the show on a touch screen. Press the symbols of an address on its two rings of keys, then the big dome in the middle.
- **[GDO](#gdo)**: a pocket computer turned into the team's iris code transmitter. Punch in your code at the far gate, and the Gate Room at home opens its iris.

They share one address book with the [Personal Dialer](../PersonalDialer/) and work with these mods:

| Mod | Minecraft | What the computer needs | Dials |
|---|---|---|---|
| **Stargate Journey** | 1.20.1 | a basic, crystal or advanced crystal interface | every gate type |
| **SGCraft** (Greg Ewing's, and SGCraft 2.x, the "Stargate Network" mod) | 1.7.10 to 1.12.2 | the ComputerCraft stargate interface | every gate |
| **Lantea: Stargates** 0.7.7.0+ | 1.20.1 (Forge), 1.21.1 (NeoForge) | a Stargate Power Coupler Kit on the gate controller | Milky Way gates (Pegasus gates can be watched, not dialed) |
| **Just Stargate Mod** (JSG) | 1.20.1 | the gate's base block (it is a CC: Tweaked peripheral) | every gate |
| **[Chevron Seven](../ChevronSeven/)** | 1.20.1 | any block of the gate ring (it is a CC: Tweaked peripheral), or its SG Computer Interface | every gate, including its Infinity and Stargate Network gates |

On OpenComputers (SGCraft, and Just Stargate Mod for 1.12.2), use [gatedial](../OpenComputers/) instead. It reads and writes the same address book, iris codes and gate log.

![Gate Room](../imgs/GateRoom.png)

*Gate Room on a 4x3 monitor. Top: dialing Abydos on an SG-1 gate, and the open wormhole. Bottom: the iris closed over an incoming wormhole, and an SGCraft gate with a 9-symbol address. These screens were rendered from a headless CC: Tweaked test harness with simulated gates, not captured in-game.*

## Gate looks

The look is picked from the gate type, its Stargate Journey variant, or the mod the gate comes from. You can also cycle it with the **STYLE** button.

![Gate styles](../imgs/GateStyles.png)

| Style | Used for |
|---|---|
| Milky Way | Stargate Journey Milky Way gates |
| SG-1 | the `milky_way_sg-1` and `milky_way_promo` variants |
| SGC Computer | pick it with STYLE (any gate), or a variant with "computer" in its name. The SGC's dialing computer screen, see [below](#sgc-computer) |
| Movie | the `milky_way_movie` variant: sand coloured stone, big amber chevrons |
| Continuum | variants with "continuum" or "arctic" in their name: the gate found frozen in the Arctic in Stargate: Continuum, frosted blue-grey stone flecked with ice, an icy horizon |
| Ark of Truth | variants named with the word "ark" or "truth" (e.g. `ark_of_truth`): an Ancient gate in aged gold, white-hot gold chevrons, a golden wormhole whose light shines out in rays around the ring |
| Origins | variants with "origins" or "1939" in their name: the Giza gate of Stargate Origins, weathered dusty stone, amber chevrons, a faded film-toned horizon |
| Pegasus | Stargate Journey Pegasus gates: slate ring, the dialed symbols light up |
| Atlantis | the `pegasus_atlantis` variant, and any variant with "lantea" in its name |
| Universe | Universe gates: dark ring, white chevron lights |
| Tollan | Tollan gates: slim white ring |
| Classic | Classic gates: bronze ring |
| Infinity | variants with "infinity" in their name: the gate of the animated series *Stargate Infinity*. A cartoon gate with black ink outlines and dark claw chevrons that light lime-yellow, a white-blue whirlpool drawn with ink lines, in front of the brown gate room wall with its lime light bars |
| Legacy Hybrid | variants with "hybrid" or "legacy" in their name: amber, red and purple chevrons with a blue master chevron |
| Ori Supergate | variants named with "supergate" or the word "ori" (e.g. `ori_gate`, not "origins"); pick it with STYLE for an SGCraft 2.3 Ori supergate. A ring of 40 separate segments in space, no symbols or chevrons |
| SGCraft | gates from Greg's SGCraft |
| Stargate Network | Chevron Seven's Stargate Network gate: a dark steel-blue ring of letters with blue chevrons |
| Carter Addon Pack | pick it with STYLE, or a variant named "cap" or "carter". After the Garry's Mod addon: the gate a little smaller, on a stepped grey pedestal with a red carpet, under the sky, with the round orange DHD and its blue dome in front |
| JSG | Just Stargate Mod (1.20.1) Milky Way gates: smooth grey stone, orange chevrons, and a deep blue wormhole flecked with white around a bright core |
| Aunis | Just Stargate Mod 1.12.2 Milky Way gates (on OpenComputers), after Aunis, the mod JSG grew out of: a dark ribbed ring, pale chevron housings and the same flecked wormhole |
| SG Network | SGCraft 2.x gates, the "Stargate Network" mod on 1.12.2: dark stone carved with symbols, red-orange chevrons glowing yellow at the heart |
| SG Network Pegasus | pick it with STYLE for an SGCraft 2.x Pegasus gate: near-black stone, symbols and chevrons that light blue |
| LanteaCraft | LanteaCraft gates: a dark slate ring of glyphs, amber chevrons and a deep navy wormhole flecked with white |
| Console | pick it with STYLE (any gate). A dialing console: boxed panels down the left, the gate as a plain grey ring on the right, see [below](#console) |
| LCARS | pick it with STYLE (any gate). A starship screen in the style of Star Trek, see [below](#looks-from-other-series-and-games) |
| Jumpgate | pick it with STYLE. A Babylon 5 jumpgate: four arms round a vortex |
| Aperture | pick it with STYLE. A Portal test chamber: a white ring that opens blue and orange portals |
| Black Mesa | pick it with STYLE. A Half-Life test lab: hazard stripes and a green portal crackling with lightning |
| Hologram | pick it with STYLE. The gate as a blue Clone Wars hologram |
| Brick | pick it with STYLE. A gate built from toy bricks on a green baseplate |

![The Carter Addon Pack style](../imgs/GateRoomCAP.png)

*The Gate Room's Carter Addon Pack style with a wormhole open, rendered from the test harness.*

Variants from resource packs are matched by name, so a variant called `lantea_gate` gets the Atlantis look.

![The looks for JSG, Aunis, SGCraft 2.x and LanteaCraft gates, and the Console](../imgs/GateStylesMods.png)

*The looks after other stargate mods. Top: JSG and Aunis with a wormhole open, and SGCraft 2.x's Stargate Network gate dialing. Bottom: its Pegasus gate dialing, with the symbols lighting up, LanteaCraft with a wormhole open, and the Console's gate with the iris closed. Rendered from the headless test harness.*

They are drawn after screenshots of the mods, in the Gate Room's own pixel style; they aren't the mods' textures. JSG and Aunis gates, SGCraft 2.x gates and LanteaCraft gates now start in these looks instead of the Milky Way and SGCraft ones. Tap **STYLE** to go back; the choice is remembered.

### SGC Computer

The gate as the SGC's dialing computer shows it: teal lines on a dark screen, with corner brackets, a crosshair in the middle, the symbol track turning with the ring and chevrons that fill in as they lock. As each chevron is encoded, its symbol comes up big across the gate, then shrinks away into its numbered box beside it, where it stays until the gate closes. The wormhole is drawn as rings of light running out from the middle, and the iris as a line drawing of its blades.

![The SGC Computer style](../imgs/GateRoomSGCComputer.png)

*Top: chevron 2's symbol over the gate as it is encoded, and chevron 4's with the first four in their boxes. Bottom: the wormhole established, and an incoming wormhole against the closed iris. On a 4x3 monitor, rendered from the headless test harness.*

The symbols are line figures drawn by the program, like constellations: each symbol always gets the same one, and the point of origin is a pyramid under a sun. They are not the mod's glyphs or the show's. Every gate type has them: numbers, SGCraft letters and JSG's symbol names each get a figure of their own.

On a monitor four blocks high the boxes stand in one numbered column; on one three blocks high they are in two columns. Smaller screens (under 30 lines) list the chevrons as text, as the other styles do.

### Console

A dialing console laid out like a control room computer: an orange **SGC** badge in the title bar, and down the left side blue-titled panels for the gate, the address being dialed, chevron by chevron, and its status, with blue **DIAL** and **IRIS** buttons. The gate stands on the right as a plain grey ring with slim chevrons. When the iris closes it fills the ring as a white disc.

![The Console look](../imgs/GateRoomConsole.png)

*Left: an incoming wormhole against the closed iris. Right: dialing Abydos, chevron 4 encoded. On a 4x3 monitor, rendered from the headless test harness.*

Pick it with **STYLE**; it works with every gate. On a monitor too narrow for a side panel it shows the gate with one status line, like the other looks.

### Looks from other series and games

Six looks borrowed from other science fiction, for a gate room that is a starship bridge, a jumpgate or a test chamber. Pick them with **STYLE**; they work with every gate and every mod, JSG's included.

![LCARS, Jumpgate, Aperture, Black Mesa, Hologram and Brick](../imgs/GateRoomCrossover.png)

*Top: LCARS dialing, chevron 4 encoded; the Jumpgate's vortex for an outgoing wormhole; Aperture's orange portal for an incoming one. Bottom: Black Mesa's green portal with its lightning, the Hologram and Brick, each with the wormhole open. Dialing a JSG gate by its symbol names, on a 4x3 monitor, rendered from the headless test harness.*

- **LCARS** (Star Trek): a black screen framed by an orange elbow and blocks of lavender, peach and periwinkle with numbers on them, the way a starship's computer screens look. The panels are down the left, as in the [Console](#console), with titles in black on coloured bars and LCARS-coloured buttons. The gate is drawn as a schematic in lines.
- **Jumpgate** (Babylon 5): four long arms round a vortex, in space. The row of lights along each arm comes on as the address is encoded. As in the show, the vortex is yellow and swirls in when this gate opens it, and blue and swirls out when something comes through from the other side.
- **Aperture** (Portal): a white ring in front of a wall of white test chamber panels. Dialing out opens a blue portal; an incoming wormhole opens an orange one. Through it you see the panels of the chamber on the other side. The chevrons light blue and orange in turn.
- **Black Mesa** (Half-Life): a steel ring with yellow and black hazard stripes round its edge. The chevrons light up in the orange of a hazard suit, and the wormhole is a green portal to the border world with bolts of lightning across it.
- **Hologram** (Star Wars: The Clone Wars): the gate projected in blue lines above a holoprojector, with scan lines and a bright line sweeping down through it.
- **Brick** (Lego City): a gate built of grey toy bricks, with studs round the rim, white printed tiles for the symbols and red chevron bricks that light up. It stands on a green baseplate, and its wormhole is made of chunky blue blocks.

![The Jumpgate's and Aperture's wormholes going out and coming in](../imgs/GateRoomDirections.png)

*The Jumpgate and Aperture show which way the wormhole goes. Left to right: the Jumpgate's yellow vortex going out and blue vortex coming in, then Aperture's blue portal going out and orange portal coming in. Rendered from the headless test harness.*

They are drawn by the program in the Gate Room's own pixel style, after the look of those series and games; no art or textures are taken from them. The [Personal Dialer](../PersonalDialer/) and the [Dial Home Device](#dial-home-device) have the same six looks.

### Ori Supergate

The supergate has no chevrons. Its segments light up one after another, clockwise from the top, as the address is encoded, with energy arcing between the lit segments. When the wormhole forms the whole ring glows. It is drawn against a starfield.

![Ori Supergate](../imgs/OriSupergate.png)

*Left: chevron 5 of 7 encoded. Right: the wormhole established.*

## Requirements

- **Stargate Journey**: a basic, crystal or advanced crystal interface next to the computer or on a wired modem network. Pegasus, Universe, Tollan and Classic gates need a crystal interface to dial. The local address and the caller's address need an advanced crystal interface.
- **SGCraft**: the ComputerCraft stargate interface under the gate base.
- **Lantea: Stargates**: right-click a Stargate Power Coupler Kit onto the finished controller, then put the computer against the controller (or connect it with a wired modem). Needs Lantea 0.7.7.0 or newer.
- **Just Stargate Mod**: put the computer against the gate's base block, or connect it with a wired modem. To open and close the iris from a computer, set the iris mode to OC/computer in the gate's GUI.
- **Chevron Seven**: put the computer against any block of the gate ring, or connect it with a wired modem. Or put it next to an SG Computer Interface within 6 blocks of the gate: the programs then treat the gate as an SGCraft gate and dial letter addresses such as `1KA0-9KT-HY`.
- **LanteaCraft** (NeoForge 1.21.1, 0.2.5 or newer): put the computer against the gate's base block, or connect it with a wired modem.
- An advanced computer and an advanced monitor. The programs also run on the computer's own screen.
- Optional: a speaker (alarm for incoming wormholes) and redstone alarm lights.

Mods without a ComputerCraft interface can't be driven by these programs. The Gate Room and the Hub find the gate by itself; SGCraft, Lantea, LanteaCraft and JSG all call their peripheral `stargate`, and the programs tell them apart by the methods they have. Chevron Seven's gate (`chevron7_stargate`) speaks the same language as Stargate Journey's crystal interface.

## Installation

With HTTP enabled in the CC: Tweaked config:

```
wget run https://raw.githubusercontent.com/jarae1205-cpu/StargateJourney-ComputerCraft-Programs/main/StargateCommand/install.lua
```

This downloads `gateroom.lua`, `gatecontrol.lua`, `hub.lua`, `dhd.lua`, `dialer.lua`, `idc.lua`, `gdo.lua` and the `sgc` folder into the current folder. Run it again to update; your address book is kept.

To start one of them when the computer boots, add its name:

```
wget run https://raw.githubusercontent.com/jarae1205-cpu/StargateJourney-ComputerCraft-Programs/main/StargateCommand/install.lua gateroom
```

The same goes for `gatecontrol`, `hub`, `dhd`, `dialer`, `gdo` (on a pocket computer) and `relay` (`gdo relay` at a gate).

Without HTTP, copy `gateroom.lua`, `gatecontrol.lua`, `hub.lua`, `dhd.lua`, `gdo.lua` and the whole `sgc` folder to the computer. The programs need `sgc` next to them.

## Gate Room

```
gateroom              first advanced monitor (or the computer screen if there is none)
gateroom monitor_3    a specific monitor
gateroom term         the computer screen
```

A 4x3 or 5x3 advanced monitor gives the best picture. 3x2 works with a compact panel.

| Touch | Computer | Action |
|---|---|---|
| `DIAL` | Ctrl+D | pick a destination from the address book |
| | type an address, Enter | dial it (see [address formats](#addresses)) |
| `CLOSE` / `ABORT` | Ctrl+X | close the wormhole or stop dialing |
| `IRIS` or the gate | Ctrl+I | open or close the iris |
| `STYLE` | Ctrl+S | next gate look (Auto, then every style) |
| `LOG` in the destination list | Ctrl+L | the gate log |
| | Ctrl+Q | quit |

Ctrl+D and Ctrl+L close their list again.

The dialing computer panel shows each chevron as it is encoded and locked, the destination or caller, how long the wormhole has been open, the gate's energy and the iris. Gates dialed from a DHD show up the same way.

An incoming wormhole flashes the screen red ("OFFWORLD ACTIVATION"), sounds an alarm on an attached speaker and can power a redstone line for alarm lights.

Settings at the top of `gateroom.lua`:

- `interfaceName`: which gate interface to use if the computer reaches several
- `textScale`, `frameTime`: monitor detail and animation speed (raise `frameTime` on a busy server)
- `fastDial`: engage symbols directly instead of turning the Milky Way ring
- `autoIris`: close the iris when another gate dials in. Off by default, because your own team coming home hits the iris too. On Stargate Journey the kawoosh destroys an iris that is closed when the wormhole forms, so there the Gate Room keeps the iris open (opening it if needed) until the wormhole is open, then closes it: it shuts within about three seconds, and survives
- `alarmSide`: redstone side powered while an incoming wormhole forms, e.g. `"back"`
- `klaxon`: speaker alarm on or off
- `autoClose`: close an outgoing wormhole this many seconds after someone steps through (0 = never)
- `irisCodes`: check iris codes from the gate that dialed in (on by default), `codesFile`: where the trusted codes are kept
- `gdoRelay`: with a wireless or ender modem on the computer, pass codes from travellers' [GDOs](#gdo) through the open wormhole (on by default)
- `logFile`, `logSize`: the gate log and how many entries it keeps

## Iris codes and the gate log

Like the GDO in the show: the team dialing home sends a code through the wormhole, and the Gate Room opens the iris if the code is trusted.

1. On the home gate's computer, trust the code with the `idc` program and set `autoIris = true` in `gateroom.lua`, so the iris closes when a wormhole comes in.
2. On the computer that dials home, give the home gate's address book entry the same code: the **Iris code** field in the Personal Dialer's edit form.
3. Dial home. The Personal Dialer or the Gate Room sends the code as soon as the wormhole opens. The Gate Room at home opens the iris and answers "accepted"; an unknown code gets "rejected", and the iris stays shut.

```
idc                     list the trusted codes
idc add 1234 SG-1       trust code 1234, under the name SG-1
idc remove 1234         stop trusting it
idc log                 print the gate log
```

![Iris codes and the gate log](../imgs/IrisCodes.png)

*Top left: a trusted code arrives during an incoming wormhole and the iris opens. Top right: the gate log. Bottom left: the destination list leaves out an entry tied to another gate. Bottom right: our code accepted at the other end. Rendered from the headless test harness.*

Codes are 1 to 16 letters, digits or dashes. They travel as gate messages (`IDC:1234`, answered by `IDC:ACCEPTED SG-1` or `IDC:REJECTED`), so both gates need a mod that sends messages: Stargate Journey's crystal interfaces, SGCraft and Chevron Seven do. Lantea and JSG gates don't, so their computers can't send or check codes.

The Gate Room keeps a log in `gate_log.db`: incoming and outgoing wormholes with how long they stayed open, failed dials, travellers and codes, each with the in-game day and time. See it with `LOG` in the destination list, Ctrl+L, or `idc log`.

## GDO

In the show, a team coming home sends its code from the GDO on its wrist and the SGC opens the iris. The `gdo` program makes an advanced pocket computer into one, for a team that dialed home from a DHD, or with no address book entry to send the code for them.

```
gdo                 the GDO
gdo send 600        send a code from the command line and print the answer
gdo relay           pass GDO codes through the gate at this computer
```

![The GDO](../imgs/GDO.png)

*The GDO on a pocket computer: code 600 typed in, sent through the wormhole, accepted with the SGC's iris open, and an unknown code rejected. Rendered from the headless test harness, with a simulated Gate Room at the other end.*

A pocket computer can't reach through a wormhole. The GDO radios the computer at the gate you are standing by, and that computer sends the code through the open wormhole as a gate message: the same `IDC:600` the dialing computer sends. The Gate Room at the other end checks it against its trusted codes, opens the iris and answers. The answer comes back the same way, and the GDO shows it.

What you need:

- **The GDO**: an advanced pocket computer with a wireless or ender modem (craft the pocket computer with the modem). `install gdo` starts it whenever the pocket computer is switched on.
- **The gate you dial home from**: a computer with the gate interface and a wireless or ender modem, running the Gate Room or the Personal Dialer (both relay by themselves, see `gdoRelay`), or `gdo relay`. On Stargate Journey that's a crystal or advanced crystal interface; a basic interface can't send messages. The Personal Dialer relays only when the `sgc` folder is next to it, as the Stargate Command installer leaves it.
- **At home**: the Gate Room, with your code trusted (`idc add 600 SG-1`) and `autoIris = true` so the iris is shut when you call. [Stargate Hybrid Legacy](../StargateHybridLegacy/#iris-codes) and [Stargate Network](../StargateNetwork/#iris-codes) check codes too: trust them in their settings, or with `idc`.

Using it:

1. Dial home, then stand near the gate's computer: within the wireless modem's range (64 blocks; more high up). The bars at the top show how close the gate is, and the bottom line of the LCD names it and says whether its wormhole is open.
2. Type your code on the keypad or the keyboard: up to 16 letters, digits or dashes.
3. Press **SEND** (or Enter). The GDO remembers the last code it sent, so next time SEND alone does it. **CLR** (Delete) clears, Backspace takes back one character, Ctrl+T switches the GDO off.

| LCD | |
|---|---|
| `SEARCHING`, `NO GATE` | no gate's computer heard; the line below says what's missing |
| `ENTER CODE`, `MEM` | ready; `MEM` shows the code it remembers |
| `AWAIT REPLY` | the code went through; waiting for the other side |
| `IRIS OPEN` | accepted: the way is open |
| `REJECTED` | not a trusted code: their iris stays shut |
| `NOT SENT` | no wormhole, or that gate can't send codes; the line below says why |
| `NO REPLY` | the other side didn't answer: no Gate Room there, or `irisCodes` is off |

The GDO talks to the nearest gate with an open wormhole, so at a gate field with several gates, stand by the one you dialed from. It doesn't reach gates in another dimension, even with an ender modem: a code goes through the wormhole, not around it.

Codes work wherever iris codes work: Stargate Journey crystal interfaces, SGCraft and Chevron Seven. LanteaCraft gates take codes only from LanteaCraft's own GDO item, and Lantea and JSG 1.20.1 gates can't send messages, so the GDO says the gate can't send codes. `gdo` also runs on an advanced computer; with a speaker attached, keys click and the answer chimes or buzzes. Pocket computers take one upgrade, so a pocket GDO has the modem and no speaker.

For your own programs: relays listen on modem channel 2427. The messages are described at the top of `sgc/gdo.lua`, and `sgc.gdo`'s relay can be added to any program that has an `sgc.gate`.

The GDO, `gdo relay` and the Gate Room's and Personal Dialer's relays were tested in the headless test harness: a GDO sending through `gdo relay`, a Gate Room and a Personal Dialer, trusted and unknown codes, a basic interface, a GDO on another world, the wormhole closing while the GDO waits, and a relay computer with no label (the GDO names its gate by the gate's address). They haven't been tried in a game yet.

## Gate Control

```
gatecontrol                                     monitors in the order of their names
gatecontrol monitor_3 monitor_4 monitor_5       control, status and gate monitor ("-" for none)
gatecontrol identify                            show every monitor's name on it
gatecontrol term                                everything on the computer screen
```

![Gate Control](../imgs/GateControl.png)

*Top: dialing Earth on a Lantea gate, on the control and the gate monitor. Bottom: the hand scan, and the wormhole open. On 3x2 monitors, rendered from a headless test harness with a simulated gate, not captured in-game.*

Touch screens for one gate, spread over up to three advanced monitors:

- **Control** (3x2): the symbols of the gate with their names. Tap an address together, then **DIAL**. **STOP** stops dialing or closes the wormhole, **BACK** takes the last symbol off, **CLEAR** all of them, **IRIS** opens and closes the iris and **BOOK** opens the bookmarks.
- **Status** (2x2): the state of the gate, its own address, the target, how long the wormhole has been open, chevrons, energy, iris, and the last events.
- **Gate** (3x2): the gate itself. The chevrons light as they lock, the symbol the ring is passing stands in the middle, and the bars beside it fill with the address. An open wormhole ripples, and a closed iris covers it.

**DIAL** first asks for a hand: hold the right mouse button on the control monitor until the scan is full. It is there for the show. It doesn't know whose hand it is, so it keeps nobody out; `handScan = false` at the top of the file turns it off.

![The bookmarks and the status monitor](../imgs/GateControlPages.png)

*Left: the bookmarks. Right: the status monitor. Rendered from the test harness.*

The bookmarks are the [shared address book](#shared-address-book). Tap one to load it, then **DIAL**. **SAVE** adds the address you have tapped together as "Address 7", and **DEL** deletes a bookmark when you tap it a second time. An entry's iris code is sent when its wormhole opens.

Other sizes work too: 2x1 is the smallest control monitor, and a bigger one gets bigger text. With fewer than three monitors, tap the blue title bar of the control monitor to page through the screens that have no monitor of their own.

The computer's own screen takes commands: `list`, `dial <no. or address>` (without the hand scan), `save <address>`, `name <no.> <text>`, `del <no.>`, `stop`, `iris`, `identify` and `quit`. To keep a choice of monitors, set it in the shell, e.g. `set gatecontrol.gate monitor_5` (also `gatecontrol.control` and `gatecontrol.status`).

The grid follows the gate: 38 symbols on Lantea, Stargate Journey and Chevron Seven Milky Way gates, letters and digits on SGCraft, symbol names on JSG. Only Lantea gates tell the names of their numbered symbols. Lantea's Pegasus gates can be watched but not dialed.

The screens are drawn after [Lantea: Stargates Gate Control](https://github.com/HoodyBooti/L-S-Gate-Control) by HoodyBooti, a program for Lantea: Stargates. Gate Control is written from scratch on the `sgc` library and shares no code with it. If you only play Lantea, look at the original too: it also shows what the iris is made of.

## Gate Network Hub

```
hub              first advanced monitor (or the computer screen)
hub monitor_3    a specific monitor
hub term         the computer screen
hub chart        add the planned destinations from the crossover network chart
```

![Network Hub](../imgs/NetworkHub.png)

*Left: dialing Chulak from the hub. Right: giving a planned destination an address.*

- **Tap a card** to select it, tap it again (or `DIAL`) to dial.
- **Tabs** along the top filter by group. The tab is remembered.
- **`+ ADD`** adds a destination. **`EDIT`**, then a card, edits or deletes one. Type on the computer; Tab moves to the next field; tap a colour swatch to pick the portal colour.
- **Planned destinations** have a name but no address yet. They show a dark gate until you add the address. `hub chart` adds the gates and worlds from the crossover network chart (SGC, Home Base, the Atlantis Gate, the Republic Gate, the Aperture Gate...) as planned cards, so you can fill in the addresses as you build those worlds.
- `CLOSE` closes the wormhole, `IRIS` opens or closes the iris.

A 4x3 monitor shows 12 cards per page, a 3x2 monitor 6. Smaller screens use compact cards.

## Dial Home Device

```
dhd              first advanced monitor (or the computer screen if there is none)
dhd monitor_3    a specific monitor
dhd term         the computer screen
```

![The Dial Home Device](../imgs/DHD.png)

*Top: dialing Abydos on a Milky Way gate, with three chevrons locked and the fourth going in, and the wormhole open with Abydos's iris code sent. Bottom: a Pegasus gate with Atlantis's seven symbols locked, and the Infinity look with the wormhole open. On a 4x3 monitor, rendered from the headless test harness.*

The DHD from the show: two rings of symbol keys around a big dome. Press the symbols of an address, then the dome.

- On **Stargate Journey**, **Chevron Seven** and **Lantea: Stargates** gates, each key locks its chevron as soon as you press it, like a real DHD, and the dome engages the point of origin. On a Stargate Journey basic interface the ring turns to each symbol first, so a key takes a few seconds.
- On **SGCraft**, **LanteaCraft** and **Just Stargate Mod** gates, a computer can only dial a whole address. The keys light up as you press them, and the dome dials the address. To take symbols back, touch their line in the address beside the DHD: that symbol and the ones after it go. On a JSG gate, touching the last key again also takes it back. On SGCraft and LanteaCraft gates a key can be pressed twice, since their addresses can repeat a letter (`WLDQ-DQB-MT`). While the gate dials, the keys it hasn't locked yet blink.
- When the wormhole is open the dome is lit, and pressing it closes the wormhole.
- **CLEAR** stops dialing and lets the gate drop its chevrons. **IRIS** opens or closes the iris.

The keys match the gate: 38 for a Milky Way gate, 35 for a Pegasus or Universe gate (the point of origin is the dome), the 36 letters and digits of SGCraft, LanteaCraft's 38 glyphs (7 to 9 of them in an address; 7 or 9 on LanteaCraft for 1.7.10, once its support from PR #29 is in), or JSG's symbol names. Each key has its number, letter or a short name ("Crat" for Crater, "LeoM" for Leo Minor, "CaP" for Ca Po, "G5" for Glyph 5) and a line figure from `sgc.glyphs`. The figures are made up by the program, as in the Gate Room's SGC Computer look; they aren't the mod's glyphs, so go by the numbers and names.

The panel beside the DHD shows the gate, what it's doing, the address so far one chevron per line, and the address book's name for it ("To Abydos"). An incoming wormhole lights the caller's symbols, names the caller and locks the keys. If someone dials at the gate's own DHD block, or from another computer, the keys light up with it, and you can carry on from the screen.

The arrows at the top of the panel change the look: **Milky Way** (sand-coloured keys, amber glow, red dome), **Pegasus** (slate, blue), **Universe** (dark, white), **Carter Addon Pack** (orange, blue dome), **Infinity** (pale blue-grey, lime), **LanteaCraft** (charcoal with pale carved symbols, amber light and an orange-red dome, after LanteaCraft's own DHD), **JSG** (a black DHD with orange light and a deep red dome), **SG Network** (dark stone, pale symbols, an orange dome, after SGCraft 2.x's DHD), **SG Network Pegasus** (the same with blue light and a blue dome), **Replica** (after a 3D-printed DHD: slate keys with gold symbols that light up white, and a copper dome that glows warm white), and six looks from other series and games, like the [Gate Room's](#looks-from-other-series-and-games): **LCARS** (black, periwinkle keys inside an orange rim, a peach dome), **Jumpgate** (grey steel, amber light, a yellow dome), **Aperture** (white keys with black symbols that light portal blue, an orange dome), **Black Mesa** (dark steel inside a hazard-yellow rim, orange light, a dome that glows green), **Hologram** (all in projected blue) and **Brick** (yellow key bricks with black prints on a grey base, and a red dome). It starts in the gate's own look (LanteaCraft's for LanteaCraft gates, JSG's for JSG Milky Way gates, SG Network for SGCraft 2.x gates) and remembers your choice.

![The JSG, SG Network and SG Network Pegasus looks](../imgs/DHDLooksMods.png)

*The JSG, SG Network and SG Network Pegasus looks, each with four chevrons locked. Rendered from the headless test harness.*

![The DHD's LCARS, Jumpgate, Aperture, Black Mesa, Hologram and Brick looks](../imgs/DHDCrossover.png)

*The looks from other series and games, on a JSG gate. Top: LCARS, Jumpgate and Aperture with the six symbols of Abydos pressed. Bottom: Black Mesa with the wormhole open, the Hologram, and Brick with the wormhole open. Rendered from the headless test harness.*

### The cartouche

Like the glyph sheet of an address you carry to a DHD: **BOOK** lists the address book entries the gate can dial from its keys. Pick one and it becomes the cartouche. Its symbols fill the address lines in order, and the next key to press glows green. Press them yourself, or touch **PRESS ALL** (**ALL** on the keypad) to have the rest pressed for you, the dome included. A key off the cartouche still works; the panel says which symbol the cartouche has there, and CLEAR takes you back to its start. Once the trip is over the cartouche goes back in the book. Entries tied to another gate, with no address yet, or in another mod's format aren't listed.

![The cartouche](../imgs/DHDCartouche.png)

*Left: the address book, picking a cartouche. Middle: following Abydos, with 26 locked and 6 glowing next. Right: the keypad on the computer's screen with an SGCraft cartouche, W first. Rendered from the test harness.*

### Where am I dialing?

A guessing game, after a fan's 3D-printed DHD that lights up an address and asks where it goes. Touch **BOOK**, then **? Where am I dialing?** at the top of the list, or press **Ctrl+G**.

1. The keys of an address book entry light up one at a time, then the dome.
2. Pick where it goes from up to four names, by touch or by typing 1 to 4. The right one turns green, a wrong pick red, and its address is shown.
3. **NEXT** (or Enter) plays another round, never the same answer twice in a row. **SKIP**, before you guess, moves on without counting the round, and tells you the one you skipped.
4. **DIAL IT** makes the answer the [cartouche](#the-cartouche), so you can dial it with its green keys or PRESS ALL. **END** (CLEAR, or Ctrl+G again) stops the game and shows your score.

![Where am I dialing?](../imgs/DHDQuiz.png)

*Left: the keys of Nether Outpost lighting up, three of six. Middle: the right guess, with DIAL IT. Right: the Replica look, all six keys and the dome lit. On a 4x3 monitor, rendered from the test harness.*

Only the screen lights up, and the gate is left alone. The game needs the gate to be idle, and stops if someone dials in or out. It also plays with no gate at all, on a Milky Way DHD's keys.

The answers come from the address book: the entries whose addresses these keys can spell, one per name, leaving out this gate's own address. That means numbers on Stargate Journey, Chevron Seven and Lantea gates, letters on SGCraft and LanteaCraft gates, and symbol names on JSG gates. It needs at least two of them. On the keypad, the choices take the place of the buttons along the bottom, and END sits in the title bar.

A round DHD needs a monitor at least 4 blocks wide and 3 high. Smaller monitors, and the computer's own screen, show the keys as a keypad with a DIAL button for the dome:

![The DHD with JSG names, and as a keypad](../imgs/DHDGates.png)

*Left: a JSG gate, its keys named after the constellations. Right: an SGCraft gate on the computer's screen, dialing Avalon with four chevrons locked. Rendered from the test harness.*

| Keyboard | |
|---|---|
| numbers, letters or names | press that key. A number goes in when no other key starts with it, or after a space; a name goes in after Enter or a comma (`crat`, `leo m`) |
| Enter | the dome |
| Backspace | take back a typed character, or the last key on an SGCraft, LanteaCraft or JSG gate |
| Ctrl+B | the address book, to pick a cartouche |
| Ctrl+A | press all of the cartouche's keys, and the dome |
| Ctrl+G | Where am I dialing?: start or stop the game. While it's on, 1 to 4 answer and Enter plays the next round |
| Delete | CLEAR |
| Tab | next look |
| Ctrl+I, Ctrl+Q | iris, quit |

When the wormhole opens to an address book entry with an [iris code](#iris-codes-and-the-gate-log), the DHD sends the code, as the Gate Room does. With a wireless or ender modem it is also a [GDO](#gdo) relay. It leaves checking incoming codes to the Gate Room.

Settings at the top of `dhd.lua`: `interfaceName`, `textScale`, `look` (fix the look: `"milky_way"`, `"pegasus"`, `"universe"`, `"carter"`, `"infinity"`, `"lanteacraft"`, `"jsg"`, `"sgnet"`, `"sgnet_pegasus"`, `"replica"`, `"lcars"`, `"jumpgate"`, `"aperture"`, `"blackmesa"`, `"hologram"` or `"brick"`), `sendCodes`, `gdoRelay`, `clicks` (key clicks on an attached speaker), and how long to wait for the gate.

What it can't do:

- Lantea's Pegasus gates, and Stargate Journey's Pegasus, Universe, Tollan and Classic gates on a basic interface, can't be dialed by any computer program. The DHD says so.
- Chevron Seven's Stargate Network gate, through its ring: there the gate numbers its letters, so connect it through its SG Computer Interface instead. The DHD then dials it like an SGCraft gate. Chevron Seven's other gates take six symbols and the dome.
- A locked chevron can't be taken back on its own, as with a real DHD. CLEAR drops them all.

The DHD has only been tried in the headless test harness, not in a game yet. There, it dialed by touch and by keyboard on simulated Stargate Journey gates (advanced crystal, crystal and basic interfaces), Chevron Seven, Lantea, SGCraft and LanteaCraft gates, and JSG's Milky Way, Pegasus and Universe gates. Other things that worked there: invalid and unfinished addresses, a symbol pressed twice (refused on numbered gates, a repeated letter on SGCraft), taking symbols back from the address lines, a cartouche followed by hand, left and picked up again, PRESS ALL on numbered and letter gates, CLEAR in the middle of a key, an incoming wormhole, a gate dialed from its own DHD block, the interface removed and put back, every look, and screens from 26x20 to 165x81. Where am I dialing? was played there by touch and by keyboard on a Stargate Journey gate, on an SGCraft gate on the computer's screen and with no gate, including DIAL IT, SKIP, END, and an incoming wormhole in the middle of a round.

The Stargate Journey calls were checked against Stargate Journey 0.6.54's computer code. `engageSymbol` encodes a symbol as the gate's own DHD would. Every interface tier, basic included, sends the symbol with each chevron, which is how the keys follow the gate's DHD block. Stargate Journey 0.6.55 does the same: its `engageSymbol` takes the same arguments, and it sends `stargate_chevron_engaged` with the same values.

The JSG key names are copied from JSG 5.1.2.0's own symbol lists, and checked against them letter for letter. On Milky Way gates they are the 37 constellations, on Pegasus gates the 35 Pegasus names, and on Universe gates `Glyph 1` to `Glyph 36`. JSG's computer methods look names up without regard to case, and they report Universe symbols by those names, which is why the keys use them. The points of origin, Point of Origin, Subido and Glyph 17, are the dome.

## Addresses

Each mod writes addresses its own way. Type them like this; the point of origin is added when dialing:

| Mod | Example |
|---|---|
| Stargate Journey, Lantea, Chevron Seven | `26 6 14 31 11 29` or `-26-6-14-31-11-29-` (symbols 1-38; Lantea's 7th symbol is the galaxy) |
| SGCraft | `WLDQ-DQB-MT` (7 or 9 letters/digits) |
| LanteaCraft | `S9X-EGA` (7 to 9 glyphs, typed exactly as the gate shows them: `-` and `+` are glyphs) |
| Just Stargate Mod | `Crater, Virgo, Bootes, Centaurus, Libra, Serpens Caput` (symbol names, separated by commas) |

A gate only dials addresses in its own format; the programs say so if you pick the wrong one.

## Shared address book

The Gate Room, Gate Control, the Hub, the DHD and the Personal Dialer all read `/dialer_addresses.db`. On an advanced computer you can run the Gate Room on the monitor and the dialer in a second tab (`bg dialer`). Each entry has:

- `name`, `note`
- `address`: numbers (Stargate Journey, Lantea), a string of letters (SGCraft, LanteaCraft), a list of symbol names (JSG), or nothing for a planned destination
- `group` and `color` (used by the Hub)
- `idc`: an [iris code](#iris-codes-and-the-gate-log) to send after the wormhole opens
- `home`: the local address of one gate. The entry is listed only on computers at that gate, for bases with several gates. Set it with **Only list it at this gate** in the Personal Dialer's edit form

## The sgc library

`sgc/` can be used by your own programs:

| Module | What it does |
|---|---|
| `sgc.gate` | finds the gate interface (Stargate Journey, SGCraft, Lantea, LanteaCraft or JSG), reads its state, turns events into simple messages, dials, iris |
| `sgc.lantea`, `sgc.lanteacraft`, `sgc.jsg` | the Lantea, LanteaCraft and JSG parts of `sgc.gate` |
| `sgc.address` | parses, formats and compares the three address formats |
| `sgc.book` | the shared address book |
| `sgc.idc`, `sgc.gdo` | iris codes, and the GDO's radio messages and the relay at the gate |
| `sgc.styles` | the gate looks and their palettes |
| `sgc.pixels` | a pixel canvas drawn with teletext characters (2x3 pixels per character) |
| `sgc.ring` | draws a gate on a canvas: ring, chevrons, symbols, event horizon, kawoosh, iris |
| `sgc.glyphs` | a line figure for every gate symbol (the SGC Computer style and the DHD's keys) |
| `sgc.dhd` | a DHD's keys for each gate, and locking one symbol at a time where the gate allows it |
| `sgc.ui` | buttons and touch areas |

```lua
local gate = require("sgc.gate").find()
print(gate.typeName, gate.state)
local ok, why = gate:dial({ 26, 6, 14, 31, 11, 29 })
```

## SGCraft 2.3 notes

- The computer interface doesn't report whether a gate is Milky Way, Pegasus, Universe or an Ori supergate, so every SGCraft 2.x gate starts with the SG Network look (its ZPM support tells it apart from Greg's SGCraft). Tap **STYLE** in the Gate Room (or pick a theme in the dialer's gate info) to match a Pegasus gate with SG Network Pegasus, or a Universe or Ori Supergate gate. The choice is remembered.
- ZPMs feeding the gate are shown next to its energy.
- Incoming wormholes are recognised from the gate's dialing direction, which 2.3 reports instead of the old `sgDialIn`/`sgDialOut` events.
- Dialing errors are shown as text ("No stargate at that address", "Not enough energy to dial"...) instead of SGCraft's message keys.

## Lantea notes

- Lantea numbers its Milky Way symbols like Stargate Journey (1-38, point of origin 0), so the same address works in both mods' notation. A same-galaxy address is the first six symbols; another galaxy needs all seven and a Range Crystal.
- The program turns the ring to each symbol and locks it (`encodeSymbol`); locking the point of origin reaches out.
- Lantea counts a chevron as locked about a second before it has finished locking, and refuses the next symbol until then ("A chevron is still locking"). The programs wait and try again.
- The gates need power: by default opening a wormhole costs 2,000,000 EU (4 FE each), and the programs report "Not enough power" otherwise. Any Forge Energy source next to the controller works; in the test a JSG Creative Capacitor powered a Lantea gate.
- Pegasus gates have no ring to turn, so Lantea doesn't let computers dial them. The Gate Room still shows them, their chevrons and wormholes.
- Energy is shown in EU, as Lantea reports it.

## LanteaCraft notes

- An address is 7 to 9 glyphs from A-Z, 0-9, `-` and `+`. The last glyph names the dimension (A the overworld, N the Nether, E the End). Because `-` is a glyph, LanteaCraft addresses are shown and typed without SGCraft's dashes.
- The gate dials the whole address by itself, about 3 seconds a chevron. The programs follow its progress and light the chevrons.
- Only the gate that dialed can close the wormhole. Closing from the other side shows LanteaCraft's reason instead.
- The gate checks iris codes itself. Each gate has one GDO code, and using a GDO on a gate pairs it and gives that gate a new code. When a traveller's GDO sends that code through the wormhole, the gate opens or closes its iris on its own. The Gate Room logs it as "accepted by the gate".
- A code the gate refuses still opens the iris if `idc` trusts it, so several teams can have codes of their own.
- A computer can't send a code; when you dial an entry with an iris code, the programs remind you to send it with your GDO.
- LanteaCraft reports no energy; the Gate Room shows whether the gate's GDO code is set instead (never the code itself).
- LanteaCraft's kawoosh kills whatever stands in front of the gate (`kawooshDeath` in its config).

## Just Stargate Mod notes

- JSG addresses are symbol names. The program sends the whole address to the gate (`dialAddress`), lets the gate dial it, then opens it (`engageGate`) if it did not open by itself.
- JSG's iris can only be toggled by a computer when its mode is OC/computer. Otherwise JSG refuses, and the Gate Room says so ("Could not close the iris: Iris mode must be set to OC").
- JSG's iris stops the kawoosh, so with `autoIris` the Gate Room closes it as soon as another gate starts dialing in.
- A gate built with `/jsg buildgate` has its base block (the bottom middle of the ring) one block into the ground: put the computer against it there, or use a wired modem.
- JSG Milky Way gates get the JSG look, and on 1.12.2 the Aunis look. Movie gates get the Movie look; Pegasus, Universe and Tollan gates get theirs.

## Stargate Journey notes

- Stargate Journey 0.6.55 has the same computer methods, events and error codes as 0.6.54, so the programs should work with it the same way. That was checked against its code; the games were played on 0.6.54. See [Stargate Journey 0.6.55](../README.md#stargate-journey-0655).
- Stargate Journey's kawoosh destroys an iris that is closed when the wormhole forms (in 0.6.54 a full iron iris is gone at once), so with `autoIris` the Gate Room keeps the iris open until the wormhole is open, then closes it. It shuts in about three seconds and keeps its durability.
- The gates run on Forge Energy (FE) unless the server turns energy off. BuildCraft Community Edition's engines make MJ, which the gates don't take: a Creative Engine against a crystal interface sent it nothing. BuildCraft's FE Engine turns FE into MJ, not the other way. BuildCraft's Forge Energy pipes should be able to carry FE from another mod's generator; that hasn't been tried.

## Notes

- Dialing reads the gate state from events and also polls it, so a missed event does not leave the screen stuck.
- Gate events, keys, clicks and touches are queued by a task that never calls the gate, so none are lost while the screen waits for a slow gate.
- On an SGCraft gate the inner ring animation is drawn by the program; SGCraft does not report the ring position.
- The Gate Room changes the colour palette of its monitor and restores it when it quits.
- Gate Control has only been tried in a test harness, with simulated Lantea, SGCraft, Stargate Journey and JSG gates, not in a game yet.
- Tested in live games with Stargate Journey 0.6.54, JSG 1.20.1 5.1.2.0 and Lantea: Stargates 0.7.7.0 (all three in one world, with CC: Tweaked 1.120.2 on Forge 1.20.1), and with LanteaCraft 0.2.5 (CC: Tweaked 1.121.0, NeoForge 1.21.1). SGCraft (original and 2.3) was tested against a simulated interface built from its source code; gatedial was tested with SGCraft in game.
- Lantea: Stargates in a live game: the Personal Dialer dialed the other gate through its Power Coupler Kit, all seven chevrons, and the Gate Room there showed the wormhole coming in. Without power both reported "Not enough power".
- Stargate Journey in a live game: dialing through the basic, crystal and advanced crystal interfaces, *Invalid address* for an address with no gate, and an incoming wormhole with `autoIris` on. The iris was opened for the kawoosh and closed after it, at full durability.
- JSG in a live game, in a world that also had JSG Decoration, Stargate Additions, Stargate Journey and BuildCraft: the Personal Dialer dialed the other gate and the Gate Room there showed it coming in. With the iris mode on OC the Gate Room closed the iris as the dial began; with another mode it said why it couldn't.

![JSG in a Minecraft 1.20.1 world](../imgs/JSGInGame.jpg)

*JSG 5.1.2.0 in a Minecraft 1.20.1 world (in the rain). Left: the gate the Personal Dialer dialed from. Middle: the gate it reached, its iris closed by the Gate Room. Right: that Gate Room's screen.*

- Chevron Seven in a live game (Forge 1.20.1, CC: Tweaked 1.120.2): the `sgc.gate` library dialed its gates both on the ring and through the SG Computer Interface, including the Stargate Network gate by its letters, and picked each gate's look from its variant.
- LanteaCraft in a live game: the Gate Room and the Personal Dialer dialed each other's gates, including an address with a `-` glyph. Closing worked from the dialing side, and the receiving side was refused with LanteaCraft's reason. The iris closed from the Gate Room. A GDO code the gate accepted opened the iris by itself; a code the gate refused but `idc` trusted opened it through the Gate Room. A player who walked through was logged.

![LanteaCraft in a Minecraft 1.21.1 world](../imgs/LanteaCraft.jpg)

*LanteaCraft 0.2.5 with CC: Tweaked in a Minecraft 1.21.1 world. Top left: the Gate Room after dialing the other gate; behind the monitor the real gate is open. Top right: the Personal Dialer at the other gate, with the wormhole coming in. Bottom left: a traveller's GDO sent the gate's own code, so the gate opened its iris and the Gate Room says so. Bottom right: the gate refused another code, which `idc` trusts as SG-1, so the Gate Room opened the iris.*
