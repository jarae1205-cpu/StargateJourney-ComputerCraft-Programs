# Stargate Journey for OpenComputers

A small Forge mod for **Minecraft 1.20.1** that lets **OpenComputers Community Edition** (OC:CE) computers dial [Stargate Journey](https://github.com/Povstalec/StargateJourney) gates.

Stargate Journey talks to computers only through CC: Tweaked. With this mod, an OpenComputers **Adapter** placed next to a Stargate Journey interface gives the computer a component with the same name, methods and events as the CC: Tweaked peripheral. Programs written for the interface work on OpenComputers almost unchanged, and [gatedial](../OpenComputers/) uses it to dial Stargate Journey gates.

## Why it is needed

OC:CE can already show CC: Tweaked peripherals to its computers, but that bridge doesn't work with Stargate Journey's interfaces. This was checked against the code of OC:CE 1.9.0-2 and Stargate Journey 0.6.54:

- **Methods are missing.** For a peripheral with its own method list, OC:CE's bridge offers only that list. Stargate Journey's other methods, such as `getChevronsEngaged`, `isStargateConnected`, `isWormholeOpen`, `getStargateType` and `disconnectStargate`, never show up.
- **Commands are dropped.** Everything that changes the gate (`engageSymbol`, `rotateClockwise`, `openChevron`, `closeIris`, `sendStargateMessage`, ...) is a main-thread task in Stargate Journey. OC:CE's bridge accepts the task but never runs it, so the gate doesn't move.
- **Events carry the wrong name.** Stargate Journey puts the peripheral's name first in each event. Through OC:CE's bridge that is an internal address the program can't see, so a program can't tell its gate's events from another gate's.

This mod replaces the bridge for Stargate Journey's blocks and does all three properly.

## What you need

- Minecraft 1.20.1 with Forge 47
- [Stargate Journey](https://modrinth.com/mod/sgjourney) 0.6.40 or newer
- [CC: Tweaked](https://modrinth.com/mod/cc-tweaked) 1.104 or newer, because Stargate Journey's interfaces only exist with it
- [OpenComputers Community Edition](https://modrinth.com/mod/opencomputers-ce) 1.9.0 or newer, and the [Scalable Cat's Force](https://modrinth.com/mod/scalable-cats-force) library it needs
- This mod: [`dist/sgjoc-1.0.0.jar`](dist/sgjoc-1.0.0.jar) in the `mods` folder of the server, or of the client for single player

## Connect a gate

1. Place a Stargate Journey **basic**, **crystal** or **advanced crystal interface** next to the gate, with its face toward the gate, as for CC: Tweaked.
2. Place an OpenComputers **Adapter** against the interface.
3. Connect the Adapter to the computer with **cable**, or put the computer right against it.

Run `components` in the OpenOS shell. The interface shows up as `basic_interface`, `crystal_interface` or `advanced_crystal_interface`, the same names as on CC: Tweaked. Stargate Journey's **transceiver** and **transport rings** come through the same way.

```lua
local component = require("component")
local gate = component.advanced_crystal_interface
print(gate.getStargateType(), gate.getChevronsEngaged())
gate.engageSymbol(26)
```

## Methods and events

- **Methods**: every method the interface has on CC: Tweaked, by the same name, with the same arguments and results. Lists, such as addresses, come back as Lua tables `{26, 6, 14, ...}`. Strings and numbers come in and go out as on CC: Tweaked. An error, such as "Stargate is busy", is a Lua error, as on CC: Tweaked.
- **Events**: Stargate Journey's events arrive as OpenComputers signals with the same names: `stargate_chevron_engaged`, `stargate_incoming_wormhole`, `stargate_outgoing_wormhole`, `stargate_disconnected`, `stargate_reset`, `stargate_message_received` and the others. The first value after the name is the component's address, where CC: Tweaked would give the peripheral's name; the rest is the same. Get them with `event.pull`.
- **Timing**: methods that only read, such as `getChevronsEngaged` or `isCurrentSymbol`, answer straight away. Anything that changes the gate, such as engaging a symbol, turning the ring or moving the iris, has to run on the server thread in Stargate Journey. OpenComputers runs those calls there itself (as it does for its own blocks), so each takes up to a tick, the same as on CC: Tweaked.

```lua
local event = require("event")
local _, address, chevrons = event.pull("stargate_chevron_engaged")
print(chevrons .. " chevrons engaged on " .. address)
```

## Other things to know

- The mod asks OC:CE, through OC:CE's `blacklistPeripheral` message, to keep its own CC: Tweaked bridge off Stargate Journey's blocks. This avoids two drivers answering the same methods, and every event arriving twice. If you still see events twice, add these to `peripheralBlacklist` in OpenComputers' config: `net.povstalec.sgjourney.common.block_entities.tech_interface.AbstractInterfaceEntity`, `net.povstalec.sgjourney.common.block_entities.tech.TransceiverEntity` and `net.povstalec.sgjourney.common.block_entities.transporter.AbstractTransporterEntity`.
- The component keeps its address when the server restarts, so a program can store it.
- When the gate in front of an interface changes (broken and built again, say), Stargate Journey gives the interface a new peripheral. The component follows it within a second. Another type of gate can have a different method list: break and replace the Adapter to see the new methods.
- The mod has no blocks or items of its own, and needs no Stargate Journey classes to build: it finds the interfaces by their class names and takes their peripheral from CC: Tweaked.

## Tested

On a Forge 1.20.1 (47.4.29) dedicated server with Stargate Journey 0.6.54, CC: Tweaked 1.120.2, OC:CE 1.9.0-2 and Scalable Cat's Force 3.3.1. There were two Milky Way gates in one world. One had an advanced crystal interface with an Adapter and a computer next to it: a creative case running OpenOS 1.9.0, with a tier 3 graphics card and screen.

- **The component**: it came up as `advanced_crystal_interface`, with all 67 of the interface's methods. The Adapter held only this mod's driver and OpenComputers' energy driver, so OC:CE's own bridge stayed off the block.
- **Calls**: getters returned numbers, strings and tables (`getLocalAddress` gave `{32, 14, 1, ...}`). A missing argument and an unknown method gave Lua errors.
- **Dialing**: done with the sgc library, the way gatedial does it, to a 9-chevron address. It worked by turning the ring (`rotateClockwise`, `rotateAntiClockwise`, `openChevron`, `closeChevron`), which took about 42 seconds, and with `engageSymbol`, which took under a second. The wormhole opened both times, and `sendStargateMessage` and `disconnectStargate` worked.
- **Events**: every `stargate_chevron_engaged`, `stargate_outgoing_wormhole`, `stargate_disconnected` and `stargate_reset` arrived once, with the component's address, and the library matched it to its gate.
- **gatedial 2.0**:
  - It started on the tier 3 screen.
  - Enter dialed the address book entry. gatedial showed the open wormhole and 9/9 chevrons.
  - X closed the gate, and Q quit.
- **World saves**: the world was saved every 2 seconds through all of this (`save-all`). Neither the server nor the computer stalled.
- **Restarts**: the component kept its address over three restarts.

Two bugs were found in the test and fixed:

- **Saves stalled the server and crashed the computer.** The first version had the computer wait for the server thread whenever a call changed the gate. But OpenComputers holds a computer's lock while it runs, and the server takes the same lock to save that computer. So a save during a gate command stopped the server for 10 seconds, and the computer then crashed with "too long without yielding". Those calls are now handed back to OpenComputers, which runs them on the server thread.
- **The component got a new address at every restart.** Stargate Journey gives an interface its energy storage only once it has loaded. Until then, the Adapter found a different set of drivers from the one it had saved, so it made a new component. This mod now waits for the interface to load.

Not tried yet:

- the basic and crystal interfaces
- the transceiver and transport rings
- a gate replaced in front of an interface
- single player, or a server with players on it (the test server had none)

## Build

```
./gradlew build
```

It needs internet access the first time (Forge, Minecraft, CC: Tweaked and OC:CE from Modrinth's maven); Gradle downloads JDK 17 by itself if needed. The jar to install is `build/libs/sgjoc-1.0.0.jar`.

Its code is MIT, like the repository's other work.
