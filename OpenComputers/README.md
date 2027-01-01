# gatedial for OpenComputers

A stargate dialing computer for **OpenComputers** (OpenOS), for the gate mods that talk to OpenComputers:

- **SGCraft**: Greg Ewing's original (1.7.10) and SGCraft 2.x (1.12.2)
- **Just Stargate Mod** for Minecraft 1.12.2 (JSG), Milky Way, Pegasus and Universe gates
- **Just Stargate Mod** for Minecraft 1.20.1, on **OpenComputers CE** (OpenComputers Community Edition) with **CC: Tweaked** installed too: see [JSG 1.20.1 on OpenComputers CE](#jsg-1201-on-opencomputers-ce)
- **LanteaCraft** 0.2.5+ for Minecraft 1.21.1, with an OpenComputers port for 1.21.1 (see the note under [Connect the gate](#connect-the-gate))

It is the OpenComputers version of the [Personal Dialer](../PersonalDialer/) and the [Gate Room](../StargateCommand/). It keeps the same address book, trusted iris codes and gate log, so a book written on one computer works on the other. It does not need the Auspex Gate Systems programs.

On a tier 2 or tier 3 screen, gatedial 2.0 opens on the **console**: a control screen with panels, made for a gate room. It has the address book, the selected address with big Dial, Close Gate and Iris buttons, switches, the GDO (iris codes in and out) and the gate with a box for each chevron.

![The gatedial console on a tier 3 screen](../imgs/OpenComputersConsole.png)

![The console while dialing, with the iris shut on an unknown code, and on a tier 2 screen](../imgs/OpenComputersConsoleStates.png)

*The console on a JSG 1.12.2 Milky Way gate. Top: a tier 3 screen (160x50) with the wormhole open to Abydos and the iris code sent. Bottom, left to right: dialing Abydos; another gate dialed in, the automatic iris closed, and code 9999 was rejected; a tier 2 screen (80x25) dialing Chulak. These screens were rendered from a headless OpenOS test harness with a simulated gate, not captured in-game.*

gatedial 2.2 adds the **AGS screen**: set `screen = "ags"` (see [Settings](#settings)). It is laid out like Auspex Gate Systems, the OpenComputers dialer for JSG 1.12.2. The address book is on the left. The gate is in the middle, with a wire from each chevron to its symbol. The gate's symbols are on the right, so you can dial an address by hand. It needs a tier 3 screen and graphics card. gatedial 2.3 draws it cell for cell like AGS, with a smooth ring, a bracket on each chevron and the thick wire to Origin.

![The AGS screen on a tier 3 screen](../imgs/OpenComputersAGS.png)

![The AGS screen while dialing, with symbols picked by hand, and with a wormhole coming in](../imgs/OpenComputersAGSStates.png)

*The AGS screen on a JSG 1.12.2 Milky Way gate, on a tier 3 screen (160x50). Top: the wormhole open to Abydos, with the iris code sent. Bottom, left to right: dialing Abydos, with three chevrons locked; four symbols picked by hand; another gate dialed in and sent the code 1234, which this computer doesn't trust (the automatic iris was off, so the iris stayed open). These screens were rendered from a headless OpenOS test harness with a simulated gate, not captured in-game.*

The gatedial 1.0 screen is still there: set `screen = "classic"` (see [Settings](#settings)).

![gatedial's classic screen](../imgs/OpenComputers.png)

*Left: dialing Abydos on an SGCraft gate, with a tier 3 screen and graphics card (160x50). Right: a JSG 1.12.2 gate on a tier 2 screen (80x25), with the wormhole open and the iris code sent, then a player coming through an incoming wormhole. These screens were rendered from a headless OpenOS test harness with simulated gates, not captured in-game.*

![gatedial in a Minecraft 1.12.2 world](../imgs/OpenComputersInGame.jpg)

*In a Minecraft 1.12.2 world with OpenComputers 1.8.10 and Just Stargate Mod 4.11.2.8. Top left: the installer, downloaded with `wget` on an in-game computer. Top right: gatedial has dialed the other gate and sent its iris code. Bottom left: the computer at the other gate as that call comes in; the code 1234 is accepted. Bottom right: the gate with its wormhole open.*

![The gate picture and the iris on a tier 3 screen](../imgs/OpenComputersIris.jpg)

*A tier 3 screen in the same world, cabled to a JSG gate with a creative iris set to OC mode. Left: the gate picture beside the address book. Middle: the iris closed with the I key. Right: another gate dials in and sends a trusted code, and gatedial opens the iris by itself.*

![gatedial on SGCraft in a Minecraft 1.7.10 world](../imgs/OpenComputersSGCraft.jpg)

*SGCraft 1.13.3 and OpenComputers 1.8.10 in a Minecraft 1.7.10 world. Top left: one computer dials the other gate and sends the code 4321; the other side answers that it was accepted. Top right: at the other gate the iris was shut, so gatedial opens it for the trusted code. Bottom left: the same call with an unknown code; the iris stays shut. Bottom right: that gate with its iris closed over the wormhole.*

## Install

You need an internet card. In the OpenOS shell:

```
wget -f https://raw.githubusercontent.com/jarae1205-cpu/StargateJourney-ComputerCraft-Programs/main/OpenComputers/install.lua /tmp/install.lua
/tmp/install.lua
```

This puts `gatedial` and `idc` in `/home/bin` and the `sgc` library in `/home/lib/sgc`. Use the same commands on OpenComputers CE. Run the installer again to update; it downloads every file before it changes anything. Your address book, iris codes and gate log stay as they are. Then `reboot`: OpenOS keeps the libraries it has loaded in memory, so until a reboot the computer keeps using the old ones.

## Connect the gate

- **SGCraft**: place SGCraft's OpenComputers interface block directly under the gate's base and connect it to the computer with cable. It shows up as a `stargate` component.
- **JSG 1.12.2**: connect the gate's base block to the computer with cable. It is a `stargate` component too. To open and close the iris from the computer, set the iris mode to OC in the gate's GUI.
- **JSG 1.20.1 (OpenComputers CE)**: put an Adapter against the gate's base block and cable the Adapter to the computer. CC: Tweaked has to be installed as well. See [JSG 1.20.1 on OpenComputers CE](#jsg-1201-on-opencomputers-ce).
- **LanteaCraft**: connect the gate's base block to the computer with cable. gatedial handles LanteaCraft the same way as the ComputerCraft programs do; see the [LanteaCraft notes](../StargateCommand/README.md#lanteacraft-notes). But LanteaCraft 0.2.5 can't load alongside OpenComputers: Modernized 1.10.0 to 1.10.7, the OpenComputers port for 1.21.1: the game stops at startup with "Please register all drivers in the init phase". LanteaCraft adds its OpenComputers driver after OpenComputers has closed its driver list, so this needs a fix in LanteaCraft. Until then, use the ComputerCraft programs with LanteaCraft. gatedial's LanteaCraft support has only been tested against a simulated gate.

JSG closes a wormhole by itself when no player has been nearby for 5 seconds ("Autoclose" in JSG's `stargates.cfg`). gatedial logs that as a close with the reason Autoclose. Raise the time or turn it off in that config if your computers should keep wormholes open on their own.

Then run `gatedial`. Run `components` in the shell if the gate is not found.

## JSG 1.20.1 on OpenComputers CE

On Minecraft 1.20.1, Just Stargate Mod has no OpenComputers driver of its own. JSG 5.1.2.0 talks to CC: Tweaked and to OpenComputers 2: Reimagined, a different mod. [OpenComputers CE](https://modrinth.com/mod/opencomputers-ce), the 1.20.1 port of OpenComputers, can use any CC: Tweaked peripheral through its **Adapter** block. JSG's gate is one, so gatedial reaches it that way.

You need, on Forge 1.20.1:

- Just Stargate Mod 5.1.x
- OpenComputers CE (1.9.1-snapshot-3 was checked)
- CC: Tweaked. JSG only makes its gate a ComputerCraft peripheral when CC: Tweaked is installed, and OpenComputers CE only loads its ComputerCraft support then. You don't need a ComputerCraft computer.

Setting it up:

1. Put an OpenComputers **Adapter** against the gate's **base block**, the bottom middle block of the ring. A gate built with `/jsg buildgate` has its base one block into the ground.
2. Cable the Adapter to the computer, or place the computer against the Adapter.
3. Run `components` in the shell. The gate is listed as `stargate`.
4. To open and close the iris from the computer, set the iris mode to OC in the gate's GUI.
5. Install and run gatedial as above. If you installed gatedial before this version (2.1), run the installer again: it now also installs `sgc/jsg.lua`, the JSG 1.20.1 part of the library.

What works, and what doesn't:

- In the test harness (see [Tested](#tested)), these worked as they do with the ComputerCraft programs on JSG 1.20.1: dialing an address from the book, closing the wormhole, the iris, the automatic iris, incoming wormholes and the gate log. gatedial hands the whole address to the gate, and the gate dials it.
- **Iris codes don't work with JSG 1.20.1 gates.** As in the ComputerCraft programs, gatedial can't send or check codes through a JSG 1.20.1 gate. Dialing an entry with a code still opens the wormhole, and gatedial says it couldn't send the code. JSG 1.20.1 has an iris code system of its own (`sendIrisCode` and a `stargate_iris_code_received` event); gatedial doesn't use it yet.
- **An incoming wormhole doesn't say who is calling.** JSG puts the address in its wormhole events as a list, and OpenComputers signals can't carry lists. OpenComputers CE leaves it out and writes "Trying to push signal with an unsupported argument of type ..." in the game log, once per event. This warning is harmless. On your own dials gatedial already knows the address.
- JSG marks its computer methods to be run on the game's main thread. CC: Tweaked does that for it, but OpenComputers CE calls them straight from the computer's own thread. Nothing in the test depends on this, and it hasn't been tried in a game. If the game log shows errors from JSG while gatedial dials or moves the iris, this is the likely cause, and it would need a fix in OpenComputers CE.

Coming from **Auspex Gate Systems** (AGS)? `pastebin run X0QSjYkm` installs it from [TheRedCreations' copy](https://github.com/TheRedCreations/AuspexGateSystems), which carries on ShicKla's original. AGS was written for JSG 1.12.2's own OpenComputers driver, and that copy's dialer (0.8.40) still is. JSG 1.20.1 names its methods and events differently. For example, the dialed address is `getDialedAddress()` instead of the `dialedAddress` field, and a locked chevron is `stargate_chevron_engaged` instead of `stargate_spin_chevron_engaged`. TheRedCreations has started a version for 1.20, but as of December 2026 it has no program yet. AGS wasn't tried here. gatedial doesn't need it.

![Auspex Gate Systems on a JSG Milky Way gate](../imgs/AuspexGateSystems.png)

*Auspex Gate Systems on a JSG Milky Way gate. Left: the gate entries. Middle: the gate ring, and beside it the glyphs picked from the list on the right. Right: the Milky Way glyphs. Bottom: the gate's status and its Milky Way, Universe and Pegasus addresses.*

## Screen

A tier 2 screen and graphics card is enough. gatedial uses the largest resolution the graphics card and screen allow.

**The console** (tier 2 or tier 3):

- **Header**: the logo, the gate's type and local address, and badges for the gate status (idle, dialing, wormhole open, incoming; it flashes while another gate dials in), the iris and the gate's energy. On tier 3 it also names the gate on the other side.
- **Address book**: tap an address to select it, tap it again to dial. `IDC` marks addresses with an iris code to send. New, Edit, Delete and Log buttons sit under the list.
- **Selected**: the name, address and iris code of the selected address, then the big buttons: **Dial** (Abort while dialing), **Close Gate**, and **Open Iris** or **Close Iris**.
- **Switches**: automatic iris, iris code check and alarm, which you turn on and off by tapping them. The console remembers them.
- **GDO**: the last iris code that came in and whether it was accepted, the last code you sent and the answer, and how many codes are trusted.
- **The gate** (tier 3): the gate picture, with its chevrons lighting as they lock, the wormhole and the iris. Beside it is a box for each chevron with its symbol, and under it the wormhole's time and a bar of locked chevrons. On tier 2 the chevrons are a list.

Tapping the iris badge in the header opens or closes the iris too. The gate log opens over the address book; Back returns to it.

**The AGS screen** (`screen = "ags"`, tier 3 only; on a smaller screen gatedial shows the console instead):

- **Gate Entries**: the address book. Tap an entry to show its address beside the gate, and tap it again to dial it. The arrows beside an entry move it up or down the list, and the cross deletes it (gatedial asks first). `IDC` marks entries with an iris code to send. The **History** tab shows the gate log.
- **Quit, Help, Close Gate and Toggle Iris** sit under the list. Close Gate also stops a dial.
- **Dial, Add Entry and Edit Entry** sit over the gate. Add Entry starts with the symbols you picked by hand, if there are any.
- **The gate**, with a wire from each chevron to its line in the address box, and from the top chevron to Origin. The chevrons and their wires light up as they lock.
- **The address box** shows the selected entry's address, the address being dialed, or the gate on the other side. **Reset** empties it so you can pick an address by hand.
- **The symbols**: the gate's own symbols, for a Milky Way, Pegasus or Universe gate. Tap them in order to build an address in the box, and tap one again to take it out. The symbols in the address are marked grey, and they turn orange as their chevrons lock. **Origin** dials the address in the box.
- **System Status**: badges for the gate and the iris (tap the iris badge to open or close the iris), the energy, the capacitors and the iris's durability (JSG 1.12.2), and the computer's free memory. What the gate is doing is on the bottom line, at the right.
- **This Stargate's Addresses**: the gate's address for each kind of gate, and the gate on the far side while a wormhole is open. The **Settings** tab has the switches (automatic iris, iris code check, alarm), the GDO and the number of trusted codes.

**The classic screen** (`screen = "classic"`, and on a tier 1 screen): the address book as a list, with the chevrons and the gate state under it. With tier 3 it also draws the gate beside the list.

## Keys

| Key | Does |
| --- | --- |
| Up / Down | pick an address |
| Enter | dial it |
| X | close the wormhole, or stop dialing |
| I | open or close the iris |
| A | automatic iris on or off |
| N / E / D | new address, edit, delete |
| L | the gate log |
| Q | quit |

X, I and A also work while the gate log is open.

The AGS screen has a few more keys:

| Key | Does |
| --- | --- |
| Enter | dial the address in the box: the selected entry, or the symbols you picked |
| Backspace | take the last picked symbol back out |
| N | new address, starting with the symbols you picked |
| Tab | switch between this gate's addresses and the settings |
| H | help; any key or tap closes it |

On a touch screen, tap an address to pick it and tap it again to dial. The buttons do the same as the keys. New and Edit ask their questions on the computer's keyboard.

New and edit ask for a name, an address and the iris code to send when you dial it. When you edit, each question shows the current value in [brackets]: press Enter to keep it, or type `-` to clear it. Addresses are typed the way the gate shows them: SGCraft letters such as `WLDQ-DQB-MT`, or JSG symbol names separated by commas such as `Aquila, Cetus, Gemini, Leo, Scorpius, Orion`. An entry with the wrong kind of address for the gate is shown but not dialed.

## Iris codes

Iris codes work the same as in the [Gate Room](../StargateCommand/README.md#iris-codes-and-the-gate-log):

- When you dial an entry that has an iris code, gatedial sends it as soon as the wormhole opens.
- When another gate dials in and sends a code, gatedial opens the iris if the code is trusted and answers "accepted". An unknown code gets "rejected", and the iris stays shut.
- Trust codes with `idc add 1234 SG-1`. `idc` lists them, `idc remove 1234` stops trusting one and `idc log` prints the gate log.

With SGCraft the codes go as gate messages, the same as from the ComputerCraft programs. JSG 1.12.2 has its own iris code system (the GDO), so gatedial uses that: the code arrives as JSG's `received_code` signal and the answer goes to the traveller's GDO.

Turn on **Automatic iris** on the console (or press A) to close the iris whenever another gate dials in. The GDO panel shows the last code in each direction.

## Shared files

| File | What |
| --- | --- |
| `/home/dialer_addresses.db` | the address book |
| `/home/iris_codes.db` | trusted iris codes |
| `/home/gate_log.db` | the gate log |

These are the same files the ComputerCraft programs keep at the root of a computer, in the same format. Copy them across to move an address book between the two.

## Settings

At the top of `gatedial.lua`:

- `screen`: `"console"` (the default), `"ags"` for the AGS screen (tier 3), or `"classic"` for the gatedial 1.0 screen
- `logo`: the big letters at the top of the console, `"SGC"` by default. Letters, digits, `-` and spaces; a name too long for the big letters is written in plain text
- `irisCodes`: check iris codes from the gate that dialed in (on by default)
- `autoIris`: close the iris when another gate dials in (off by default)
- `alarm`: beep while another gate is dialing in
- `gatePicture`: draw the gate on a tier 3 screen
- `pollInterval`: seconds between gate checks

`irisCodes`, `autoIris` and `alarm` are where the console's switches start. Once you flip a switch on the console (or press A), gatedial keeps that choice in the address book's settings, and it wins over the value here.

## Tested

**The console (gatedial 2.0)** has only been tried in a headless OpenOS test harness, with a simulated JSG 1.12.2 gate, on tier 3 (160x50) and tier 2 (80x25) screens: dialing, closing, an incoming wormhole with the automatic iris, iris codes accepted and rejected, the switches, the buttons by touch, adding an address and the gate log. It has not been tried in a game yet. The gate code underneath is the same as in gatedial 1.0, which was tested in the games below; if the console misbehaves, `screen = "classic"` brings back the 1.0 screen.

**The AGS screen (gatedial 2.2, redrawn in 2.3)** has only been tried in a headless OpenOS test harness, with a simulated JSG 1.12.2 gate on a tier 3 screen (160x50), with and without OpenOS's `thread` library. It has not been tried in a game yet. What it covered:

- Dialing an entry with Enter and with two taps, the chevrons and wires lighting as they locked, the iris code going out, and closing the wormhole.
- Picking six symbols by hand, taking one back out with a tap and one with Backspace, then dialing them with Origin, and another address with Enter.
- Add Entry and N with the picked symbols, moving an entry down and back up, and deleting one.
- The History and Settings tabs (by tap and with Tab), help (closed by a tap and by a key), the iris badge and Toggle Iris, and a wormhole coming in with an iris code.
- The symbol lists of Pegasus and Universe gates.
- In 2.3, the redrawn screen again: dialing an entry and an address picked by hand, Close Gate, an incoming wormhole with the iris open and closed, moving and editing an entry, the tabs and help, an SGCraft gate with a nine letter address, no gate at all, and a screen larger than 160x50.
- On a tier 2 screen (80x25), `screen = "ags"` falls back to the console and says why.

The AGS screen asks JSG 1.12.2 for two things the other screens don't use: `getCapacitorsInstalled` and `getIrisDurability`. Their names and results were checked against Just Stargate Mod 4.11.2.8. On other gates those lines are left out.

**JSG 1.20.1 on OpenComputers CE** has only been tried in a headless OpenOS test harness, not in a game yet. The harness simulates a JSG 5.1.2.0 Milky Way gate behind an Adapter, built from the code of JSG 5.1.2.0 and OpenComputers CE 1.9.1-snapshot-3. It covers JSG's method results, the way OpenComputers CE converts them, and the signals with their address lists left out. It ran with and without OpenOS's `thread` library. What it covered:

- The installer, run against this repository's files, installed `sgc/jsg.lua`. Before this version it didn't, and gatedial took the gate for a Stargate Journey interface and couldn't dial it.
- gatedial found the gate, showed it as a Milky Way gate with its address, and dialed Abydos with `dialAddress` and `engageGate`. It named Abydos as the gate on the other side, and X closed the wormhole.
- With the automatic iris on, another gate dialed in. "Unscheduled offworld activation" showed and the iris closed. The I key opened it again afterwards.
- Dialing an entry with an iris code opened the wormhole and said the code couldn't be sent. Dialing an address with no gate failed with a message. The gate log showed the call to Abydos.
- The test found one more bug, now fixed: after its own dial, gatedial showed "unknown gate" on the other side, because the address in JSG's events doesn't reach OpenComputers.

**In a Minecraft 1.12.2 world** (Forge 14.23.5.2860) with OpenComputers 1.8.10 and Just Stargate Mod 4.11.2.8. Computers were cabled to the bases of two JSG Milky Way gates:

- The installer, typed into OpenOS on a computer with an internet card, downloaded every file from GitHub.
- gatedial found the gate and showed its address, state and energy. It dialed the other gate one symbol at a time; the wormhole opened and the iris code was sent.
- At the other gate, gatedial showed the incoming wormhole. The code arrived through JSG's GDO and was accepted, after `idc add 1234 SG-1`.
- Closing worked from either computer, and both gate logs recorded the calls.
- On a tier 3 screen the gate picture showed the chevrons locking, the wormhole and the iris.
- With a creative iris in OC mode, the I key closed and opened it. When a trusted code came in while it was shut, gatedial opened it.
- The test found two bugs, both fixed. JSG gives `dialedAddress` as a string, and a gate stays busy for a moment after each chevron locks. Before the fixes, every dial failed with "Chevron 1 did not lock".

**In a Minecraft 1.7.10 world** (Forge 10.13.4.1614) with SGCraft 1.13.3 and OpenComputers 1.8.10. Two gates each had an OpenComputers interface under the base, cabled to a computer with a tier 2 screen:

- The installer worked, and gatedial found each gate by its SGCraft address.
- It dialed the other gate's nine symbols, the wormhole opened and the iris code went across as a gate message.
- The other computer accepted the code and answered, and the dialing side showed "Iris code accepted".
- With an iris upgrade on the gate, the I key closed the iris. A trusted code opened it; an unknown code was rejected and the iris stayed shut, and both sides said so.
- Closing worked from the receiving side, and the gate log recorded the call, the code and the close.
- The test found three bugs, all fixed:
  - gatedial showed a tenth chevron on SGCraft gates.
  - Editing an entry blanked the fields you didn't retype. Now each question shows the current value.
  - X and I did nothing while the gate log was open.

**In a Minecraft 1.12.2 world** with SGCraft 2.3.0 and OpenComputers 1.8.10. Two gates were built with SGCraft's test spawner, each with an OpenComputers interface under its base, cabled to a computer:

- gatedial found each gate by its address, `H999-OVA-IA` and `K448-MUB-SH`.
- It dialed the other gate's nine symbols, and the iris code was sent and accepted.
- At the other gate, the incoming wormhole was recognised from the dialing direction. SGCraft 2.3 sends no `sgDialIn`.
- Closing worked from the receiving side, and the gate log recorded the call, the code and the close.
- SGCraft 2.3 turns its ring to every symbol, so this dial took about 50 seconds. gatedial gave the whole dial 60 seconds, so a slower gate or a longer trip would have given up halfway. The limit is now 60 seconds per chevron.

![gatedial on SGCraft 2.3.0](../imgs/OpenComputersSGCraft2.jpg)

*SGCraft 2.3.0 in a Minecraft 1.12.2 world. Left: the dialing computer, with all nine chevrons locked, the wormhole open and the code accepted. Right: the computer at the other gate, with the incoming wormhole and the code it accepted.*

Please open an issue if a gate behaves differently.
