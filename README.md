# Create: Aquaeductus (Forge 1.20.1)

Ancient ways to lift and carry water, for [Create](https://modrinth.com/mod/create) and
[TerraFirmaCraft](https://modrinth.com/mod/terrafirmacraft). Lift river water up a hill with an Archimedes screw, a
Chinese chain pump, a bucket chain or a river-driven noria into TerraFirmaCraft's own aqueducts, a cistern, or Create
tanks and pipes. You don't need to pick up or place any water source blocks.

This branch is the **Minecraft 1.20.1 / Forge** version. The NeoForge 1.21.1 version is on the [`1.21.1` branch](../../tree/1.21.1).

![A noria, an Archimedes screw, a chain pump and a bucket chain at a TFC river, feeding an aqueduct bridge](docs/screenshots/riverside.png)

## The machines

The three lifters run on Create rotation: a water wheel, a windmill, a horse crank, or any other source. Each one is a
**head** at the top and a line of **sections** running down into the water. The water comes up to about the head's
floor and runs along a chute out of its front, down into the block **in front and one down**: a TFC aqueduct (which
carries its water in the top of its block), a cistern, a barrel or any other tank. To build the body, hold sections and right-click the head: each click
adds the next section at the bottom end, in the right diagonal spot. Sneak to place a section by hand.

| Machine | Shape | Lift per stage | Flow | Stress | Power |
|---|---|---|---|---|---|
| **Archimedes Screw** | 45° slope, one block up per block back | up to 6 | 2 mB/t per RPM | 1 su/RPM per block lifted | shaft into either side of the head (bevel gears inside) |
| **Chain Pump** (Chinese square-pallet "dragon backbone" pump) | trough rising one block per two back | up to 8 | 1.25 mB/t per RPM | 1 su/RPM per block lifted | shafts at the sides of the head |
| **Bucket Chain** (Roman bucket chain / sakia) | straight down a shaft | up to 16 | 0.5 mB/t per RPM | 1.5 su/RPM per block lifted | shafts at the sides of the head |
| **Noria** | 7-block wheel with slanted bamboo tubes | 5 | 10 mB/t | none: the river turns it | river current |

- **Intake.** A screw or chain pump takes water only from the world: at least 2 water blocks around and below its
  bottom section. World water is **not** used up, so a river or a pond keeps working forever (packs can turn that off
  with `drain_world_water`). They never draw from a tank.
- **Stages.** Need more height? The bucket chain takes the next stage: build it down into a **cistern** that the first
  lifter pours into (the cistern is its bottom section and the buckets dip into it), or into an **aqueduct well** that
  a TFC aqueduct line runs into. Create fluid tanks are left to Create: the machines pour into them but never take
  water out of them.
- **Water types.** Fresh water, TFC river water and flowing water are all collected as plain water. Salt water stays
  salt water, and spring water stays spring water. Cisterns and lifters hold one fluid at a time and never mix them.
- **Noria.** Put the hub 3 blocks above **moving** water: a TFC river, or flowing water. The current pushes the bottom
  of the wheel downstream, so it turns the way the river runs. The wheel's disc must be free of solid blocks. Its tubes
  fill in the river, climb mouth up and dump sideways at the top into a funnel, which stands on an aqueduct or tank
  beside the wheel one block below its top (2 above the hub), on either side along the axle. Still water doesn't turn
  it. It is placed facing you, like Create's water wheel, and its item shows the whole wheel.
- **Turning direction.** Every moving part follows the shaft. The screw lifts either way (its flights suit the way it
  turns). The chain pump only lifts when its paddles climb the trough, and the bucket chain only when its buckets rise
  at the back and tip forward; turned the other way their goggles say "turning backwards".
- **You can watch the water climb.** Pockets of water ride up the screw between its flights and up the chain pump's
  trough in front of each paddle, the buckets rise brim-full and tip smoothly over the drum, the noria's tubes pour
  sideways at the top, and the water pours out of the head.
- **Ponder.** Hold the Ponder key (W) over any machine, section or the cistern to watch a short scene of how to
  build it, power it with Create rotation and pipe its water on. They are listed under the Aquaeductus Ponder tag.
- **Engineer's Goggles** show each machine's status (working, needs rotation, not in water, too tall, outlet full, turning backwards),
  its lift, its flow and the fluid it carries.

## Carrying the water on

- **TerraFirmaCraft aqueducts.** Put a TFC aqueduct in front of a lifter's head and one down (under its chute), or
  beside a noria one block below the top of the wheel (under its funnel), and lead the line away. While the machine runs it is the water source at the line's open end: the whole line stays full,
  its far end spills water (into a pond, a ditch, a field), and water near it keeps farmland moist. When the machine
  stops, the line drains. Aqueducts are found by their block class, so there is no code dependency on TFC.
- **Cistern** (*castellum*): an 8-bucket stone basin. Lifters and norias pour into it, and a bucket chain built down
  into it lifts its water on. Comparators read how full it is. Buckets and Create pipes work on it.
- **Aqueduct Well**: a deep stone channel piece for the bottom of a bucket chain. A TFC aqueduct line runs into one of
  its open ends; while the line is full the well fills (it never lets the line spill into it), and the bucket chain
  standing in it lifts that water into a higher aqueduct.
- Without TFC: pour into a cistern, a Create fluid tank or Create pipes.

## The guide book: *De Aquaeductu*

A [Patchouli](https://modrinth.com/mod/patchouli) book named after Frontinus' book on the aqueducts of Rome. It
explains every machine, the cistern and TFC aqueducts, with their recipes (the TFC recipes when TerraFirmaCraft is installed).

Some chapters open up as you go. The machines grant milestone advancements when you watch them work nearby:
- a noria turning;
- your first lifted water;
- an aqueduct filled by a machine;
- a lift in two stages;
- a lift of 10 blocks or more.

The Bucket Chain and Lifting in Stages chapters unlock with your first lifted water.

Craft it from a book and **any** machine or the cistern from this mod. The piece stays in the crafting grid. The book
is never handed out on joining a world. The recipe (`createaquaeductus:de_aquaeductu`) and the tag
`createaquaeductus:guide_catalysts` can be changed by datapack.

![De Aquaeductu: the chapters on lifting water](docs/screenshots/book-chapters.png)

## Progression with TerraFirmaCraft

With TFC installed, the TFC recipes are used. They follow its tiers and stay well before Create's mechanical pump:

| Tier | Blocks | Main ingredients |
|---|---|---|
| Bronze Age, no Create needed | cistern, noria | rock bricks, mortar; lumber, fired pots, axle |
| Bronze Age + any rotation | Archimedes screw, chain pump | lumber, bronze sheets, jute fiber, axle |
| Wrought iron | bucket chain | wrought iron chain, wooden buckets, lumber, axle |

Without TFC, simpler recipes use vanilla and Create items (stone bricks, planks, copper, chain, bucket, shaft).

## Datapacks and KubeJS

Every number can be changed. Recipes are plain datapack recipes, and their ingredients are tags.

**Machine values:** `data/createaquaeductus/aquaeductus/<file>.json`. A pack's file replaces the mod's, and any field it
leaves out keeps its default.

| File | Fields (default) |
|---|---|
| `archimedes_screw.json` | `max_lift` (6), `flow_per_rpm` (2.0), `stress_per_block` (1.0), `min_water_blocks` (2), `drain_world_water` (false) |
| `chain_pump.json` | `max_lift` (8), `flow_per_rpm` (1.25), `stress_per_block` (1.0), `min_water_blocks` (2), `drain_world_water` (false) |
| `bucket_chain.json` | `max_lift` (16), `flow_per_rpm` (0.5), `stress_per_block` (1.5), `min_water_blocks` (2), `drain_world_water` (false) |
| `noria.json` | `flow` (10 mB/t), `min_current_blocks` (1), `rpm` (2, for the look), `drain_world_water` (false) |
| `cistern.json` | `capacity` (8000) |

**Tags**
- Fluids: `createaquaeductus:liftable` lists what the machines carry. `createaquaeductus:not_from_world` lists
  fluids they may carry but never take from the world.
- Items and blocks: `createaquaeductus:lifters`, `createaquaeductus:lifter_segments`.
- Recipe ingredients (TFC recipes): `createaquaeductus:ingredients/*`: `aqueduct_bricks`, `mortar`, `lumber`,
  `bronze_sheets`, `copper_sheets`, `axles`, `lifter_chains`, `lifter_buckets`, `noria_pots`, `ropes`.

**Recipes:** `createaquaeductus:tfc/<block>` with TerraFirmaCraft, `createaquaeductus:vanilla/<block>` without it.

[`examples/kubejs/server_scripts/aquaeductus.js`](examples/kubejs/server_scripts/aquaeductus.js) shows all three for
KubeJS 6: machine values through `ServerEvents.highPriorityData`, tags, and replacing a recipe.

## Compatibility

- Requires Create 6.0.8 or newer (6.0.x). TerraFirmaCraft (3.2) is optional; the mod has no code dependency on it.
- Requires [Patchouli](https://modrinth.com/mod/patchouli) for the guide book. TerraFirmaCraft already needs it.
- Fills and drains any block with a NeoForge fluid handler: TFC barrels, Create tanks, basins and pipes, and other
  mods' tanks.
- Lifter heads and sections and noria hubs can stand in water: they are waterlogged and don't push the
  water out.

## Building

You need Java 17 or newer. Gradle downloads a matching JDK automatically if none is installed.

```sh
./gradlew build
```

The mod jar is written to `build/libs/`. `./gradlew runClient` starts a development client with Create, Patchouli and
TerraFirmaCraft (add `-PnoTfc` to leave TFC out, `-PwithKubeJS` to add KubeJS 6).

`./gradlew runGameTestServer` runs the automated tests:
- each lifter raising water (to 16 blocks for the bucket chain);
- the too-tall, dry and unpowered cases;
- two stages through a cistern;
- a screw and a noria keeping a TFC aqueduct full, the line spilling and draining again when the screw stops;
- the chain pump lifting one way and reporting "backwards" the other;
- the noria in flowing water and in still water, turning with its stream;
- TFC river water collecting as fresh water;
- the section item building the body;
- the guide book recipe keeping its catalyst, and a milestone advancement completing.

`python -I tools/genresources.py` regenerates the JSON resources (models, blockstates, tags, recipes, default values,
and the Ponder text from the scene code). `python -I tools/genponder.py` regenerates the Ponder scene structures. `python -I tools/genshowcase.py <folder>` builds
a showcase structure with every machine working (see the script for how to place it in a superflat world).

## License

[MIT](LICENSE) © 2026 Travelboy22
