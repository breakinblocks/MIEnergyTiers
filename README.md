# MI Energy Tiers

MI Energy Tiers is a NeoForge 1.21.1 addon for Modern Industrialization 2.5.8 or later. It makes MI's electric progression behave more like GregTech: voltage tier and available EU/t matter, not just how much energy happens to be stored in a machine.

## Compatibility

| Component | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.238 or newer |
| Modern Industrialization | 2.5.12 or newer |
| Grand Power | 3.x |

JEI and Jade are included in the development runtime for recipe and power
inspection. They are not bundled with the release jar.

## Installation

Install NeoForge for Minecraft 1.21.1, Modern Industrialization 2.5.6, and Grand
Power 3.x. Place the MI Energy Tiers jar in the `mods` folder on both the server
and every connecting client. The versions and mod set must match when joining a
server.

## What changes

- Electric recipes draw their complete EU/t atomically. If a machine needs 128 EU/t but receives only 96 EU/t, it consumes nothing and cannot gain normal progress.
- The casing sets a single-block machine's voltage, and the casing alone is enough: an advanced machine hull runs MV recipes with no upgrades installed. Stock MI ignores the casing here and holds every single-block machine to 32 EU/t plus whatever upgrades are inside it. The recipe viewer shows each recipe's voltage and leaves out stock MI's upgrade requirement.
- Recipes must fit that voltage. A large internal buffer cannot bypass an LV, MV, or HV requirement.
- Machine upgrades buy amperage at the machine's own voltage instead of raising the voltage. See the next section.
- Overclocking is bounded by the same ceiling. A machine speeds up until it draws its full amperage and no further, and it never stalls for asking beyond its tier.
- Nothing between the generator and the recipe stores power. An idle machine stops accepting EU once it holds one tick of its own draw, an energy input hatch holds only the two amps it can pass in a tick, and a cable takes from its sources only what the machines on it will accept that tick. Jade shows live input on machines and hatches, and shows no stored EU on cables.
- Multiblocks take voltage and throughput from their energy input hatches. Each hatch supplies up to two amps of its own tier, and 2 to 4 hatches from the tier directly below a recipe may bootstrap the next voltage tier. Promotion cannot cascade across several tiers, and a multiblock never promises more EU/t than its hatches can deliver.
- Transformers retain their destination voltage classification, while untyped FE/GrandPower input is rejected by default. MI-to-FE export remains available.
- FE Converters are the one sanctioned way in. There is one per cable tier; it takes FE on every face except its output face and emits EU of its own tier from that face, at most four amps per tick. It connects only to cables and machines of its exact tier.
- Machine GUIs use a lightning indicator: red means usable power is arriving (or an active recipe has its full EU/t), while gray means disconnected, invalid, or underpowered. Jade also reports live input such as `Input: 32 EU/t`.

This is deliberately GregTech-inspired rather than a full packet-and-amperage simulation. MI keeps its existing EU storage and transfer APIs, recipes, cable values, and general machine behavior; the addon adds strict voltage provenance and all-or-nothing crafting draws around them.

## Machine upgrades and amperage

A machine's ceiling is its voltage times its amperage. Every machine starts at one amp, and upgrades add more:

```
amps = 1 + (total upgrade EU / voltage EU), up to 16 amps
ceiling = voltage EU * amps
```

Sixteen amps is where a cable of that tier tops out, so no amount of upgrades takes a machine past it.

| Casing | One amp | One more amp needs | Full 16 amps |
| --- | --- | --- | --- |
| LV | 32 EU/t | 32 EU of upgrades (2 advanced, or 16 basic) | 512 EU/t |
| MV (advanced hull) | 128 EU/t | 128 EU (2 turbo) | 2,048 EU/t |
| HV (turbo hull) | 1,024 EU/t | 1,024 EU (2 highly advanced) | 16,384 EU/t |
| EV (highly advanced hull) | 8,192 EU/t | 8,192 EU (16 highly advanced) | 131,072 EU/t |
| Superconductor (quantum hull) | 128,000,000 EU/t | a quantum upgrade | 2,048,000,000 EU/t |

Upgrade values are MI's own: basic 2, advanced 16, turbo 64, highly advanced 512, quantum 999,999,999, multiplied by the stack size in the slot.

Things worth knowing:

- Upgrades worth less than one amp at that voltage do nothing. A lone advanced upgrade adds 16 EU against an LV amp of 32, so it changes nothing until a second one joins it.
- Amps have to come from somewhere. Each energy source contributes at most one nominal packet of its tier per tick, so a machine pulling four amps needs several generators or buffers on the same network. A generator multiblock's energy output hatch is the exception: it counts as enough amps to carry the generator's full rated output, up to the cable's sixteen, so a Large Diesel Generator (16,384 EU/t) gets everything out through one HV or EV hatch. A step-down transformer's output sides are the other exception: each counts as one amp of the higher voltage expressed in the lower one (four LV amps from an MV to LV transformer), so a single cable carries everything the transformer took in.
- Multiblock ceilings are also capped by hatch capacity. Two LV hatches promoted to MV supply exactly one MV amp, which is 128 EU/t.
- The fusion reactor asks for 128,000 EU/t, more than any route built from EV hatches can carry, so it needs at least one superconductor energy input hatch.
- MI's quantum armor recipes ask for 1,000,000 EU/t, so the packer running them needs a quantum machine hull.

## FE Converters

Each cable tier gets an `<tier>_fe_converter`. The block is an ordinary MI machine (wrench to turn the output face, GUI shows the buffer), so it renders with that tier's casing and sits in MI's creative tab. FE is accepted through NeoForge or GrandPower energy capabilities on every face but the output face, converted at MI's `forgeEnergyPerEu` ratio, and buffered for one second of full output.

| Converter | Output | Ceiling |
| --- | --- | --- |
| LV | 32 EU/t per amp | 128 EU/t |
| MV | 128 EU/t per amp | 512 EU/t |
| HV | 1,024 EU/t per amp | 4,096 EU/t |
| EV | 8,192 EU/t per amp | 32,768 EU/t |
| Superconductor | 128,000,000 EU/t per amp | 512,000,000 EU/t |

Both intake and output are capped at four amps of the tier per tick, so a converter can never launder buffered FE into a burst. The cable network and direct machine output both count the converter as a four-amp source, where every other source is one amp.

The recipe mirrors the transformer of the same tier: the tier's machine hull, four of the tier's cables and a redstone block, by hand or in the assembler. Tiers added by other mods or by KubeJS get a converter block automatically; whoever adds the tier supplies its blockstate, block and item models (the MI machine model loader with that tier's casing), the `block.mi_energy_tiers.<tier>_fe_converter` lang entry, the pickaxe block tags and a recipe.

## Configuration

World-specific settings are written to `serverconfig/mi_energy_tiers-server.toml`.

`strictEnergy.underpowerPolicy` controls what happens when full EU/t disappears during a craft:

- `PRESERVE_PROGRESS` pauses the recipe without consuming power or losing progress (default).
- `DECAY_ONLY` reverses progress toward zero but keeps the active craft and its consumed inputs indefinitely.
- `DECAY_AND_WASTE_INPUTS` reverses progress and cancels at zero without refunding consumed inputs.

`strictEnergy.overloadPolicy` controls overvoltage:

- `REJECT` safely cancels the transfer (default).
- `DESTRUCTIVE` permits the mismatched physical connection but blocks EU transfer. Once energized, it defers smoke, sound, and cable or endpoint damage until MI finishes iterating the network.

Under `DESTRUCTIVE`, three more settings decide what is destroyed and how:

- `overloadTarget`: `CABLE` (default) destroys the cable connected to the lower-voltage machine, or the machine itself when a generator or transformer faces straight into it. `MACHINE` destroys the machine or hatch that received the higher voltage, as GregTech and IC2 do. `CABLE_AND_MACHINE` destroys both.
- `overloadEffect`: `BREAK` (default) breaks the block with smoke and a pop and drops it as an item. `BURN` removes the block without dropping it and leaves fire where fire can stand. `EXPLODE` removes the block without dropping it and sets off an explosion that grows with the offered voltage: power 2 at LV, 3 at MV, 4 at HV, 5 at EV and 6 at Superconductor.
- `overloadExplosionDamagesTerrain` (default `true`): set it to `false` to keep `EXPLODE` from breaking surrounding blocks. The explosion still hurts entities.

For GregTech-style overvoltage, set `overloadPolicy = "DESTRUCTIVE"`, `overloadTarget = "MACHINE"` and `overloadEffect = "EXPLODE"`.

Diagnostic logging and rejection of untyped external input are also configurable. Restart the world after changing its server config.

## Development

JEI and Jade are included in the development runtime for recipe and power inspection, but are not bundled with the release jar.

```powershell
.\gradlew.bat runClient
.\gradlew.bat build
.\gradlew.bat runGameTestServer
```
