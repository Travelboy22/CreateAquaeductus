# Create: Aquaeductus (Forge 1.20.1)

Ancient ways to lift and carry water, for [Create](https://modrinth.com/mod/create) and
[TerraFirmaCraft](https://modrinth.com/mod/terrafirmacraft). Lift river water up a hill with an Archimedes screw, a
Chinese chain pump, a bucket chain or a river-driven noria, then carry it in sloped stone aqueducts to cisterns, barrels
and fountains. You don't need to pick up or place any water source blocks.

This branch is the **Minecraft 1.20.1 / Forge** version. The NeoForge 1.21.1 version is on the [`1.21.1` branch](../../tree/1.21.1).

![A noria, an Archimedes screw, a chain pump and a bucket chain at a TFC river, feeding an aqueduct bridge](docs/screenshots/riverside.png)

## The machines

The three lifters run on Create rotation: a water wheel, a windmill, a horse crank, or any other source. Each one is a
**head** at the top and a line of **sections** running down into the water. The head pours out of its front into a
channel, a cistern, a barrel or any other tank. To build the body, hold sections and right-click the head: each click
adds the next section at the bottom end, in the right diagonal spot. Sneak to place a section by hand.

| Machine | Shape | Lift per stage | Flow | Stress | Power |
|---|---|---|---|---|---|
| **Archimedes Screw** | 45° slope, one block up per block back | up to 6 | 2 mB/t per RPM | 1 su/RPM per block lifted | shaft into the back of the head |
| **Chain Pump** (Chinese square-pallet "dragon backbone" pump) | trough rising one block per two back | up to 8 | 1.25 mB/t per RPM | 1 su/RPM per block lifted | shafts at the sides of the head |
| **Bucket Chain** (Roman bucket chain / sakia) | straight down a shaft | up to 16 | 0.5 mB/t per RPM | 1.5 su/RPM per block lifted | shafts at the sides of the head |
| **Noria** | 7-block wheel with clay pots | 6 | 10 mB/t | none: the river turns it | river current |

- **Intake.** A lifter's bottom section draws water from a tank next to it (a cistern, a channel, a barrel), or
  from water around and below it. It needs at least 2 water blocks there. World water is **not** used up, so a river
  or a pond keeps working forever. Packs can turn that off (`drain_world_water`).
- **Stages.** Need more height? Pour the first lifter into a cistern and stand the next lifter's bottom section beside it.
- **Water types.** Fresh water, TFC river water and flowing water are all collected as plain water. Salt water stays
  salt water, and spring water stays spring water. Channels, cisterns and lifters hold one fluid at a time and never mix them.
- **Noria.** Put the hub 3 blocks above **moving** water: a TFC river, or flowing water. The wheel's disc must be
  free of solid blocks. The pots empty at the top, 3 blocks above the hub, into a channel or tank beside the wheel on
  either side along the axle. Still water doesn't turn it.
- **You can watch the water climb.** Brim-full pockets of water ride up the screw between its thin flights (best seen
  from the side) and up the chain pump's trough in front of each paddle, the rising buckets and noria pots are full and dripping, and the water pours out at
  the top.
- **Ponder.** Hold the Ponder key (W) over any machine, section or aqueduct piece to watch a short scene of how to
  build it, power it with Create rotation and pipe its water on. They are listed under the Aquaeductus Ponder tag.
- **Engineer's Goggles** show each machine's status (working, needs rotation, not in water, too tall, outlet full),
  its lift, its flow and the fluid it carries.

## The aqueduct

- **Aqueduct Channel** (*specus*): an open stone channel that joins up with its neighbours. Water spreads along
  level channels for **32 blocks** from where it came in. After that it needs a **step down**: a channel one block lower,
  diagonally beside the last one. The water pours over the edge and can run another 32 blocks. It works like a real
  Roman aqueduct's gentle slope. Channels also pour into tanks beside them.
- **Aqueduct Outlet**: a channel with a bronze spout in its floor. It fills whatever is below it: a barrel, a
  cistern, a Create tank or basin, a TFC barrel. With nothing below, it collects a bucketful and keeps a **real
  water source block** there, for a fountain, a pool or a farm.
- **Cistern** (*castellum*): an 8-bucket stone basin between stages and at the end of a line. Comparators read how
  full it is.
- **Aqueduct Arch**: decorative arches for bridges. One arch spans a one-block opening. Place a second arch beside it
  on the same line and the two pair up to span two blocks. A Create wrench cycles the shape.
- Buckets (and other fluid containers) and Create pipes work on channels, outlets and cisterns.

## The guide book: *De Aquaeductu*

A [Patchouli](https://modrinth.com/mod/patchouli) book named after Frontinus' book on the aqueducts of Rome. It
explains every machine and aqueduct piece, with their recipes (the TFC recipes when TerraFirmaCraft is installed).

Some chapters open up as you go. The machines grant milestone advancements when you watch them work nearby:
- a noria turning;
- your first lifted water;
- an aqueduct step;
- a fountain;
- a lift in two stages;
- a lift of 10 blocks or more.

The Bucket Chain and Lifting in Stages chapters unlock with your first lifted water.

Craft it from a book and **any** machine or aqueduct piece from this mod. The piece stays in the crafting grid. The book
is never handed out on joining a world. The recipe (`createaquaeductus:de_aquaeductu`) and the tag
`createaquaeductus:guide_catalysts` can be changed by datapack.

![De Aquaeductu: the chapters on lifting water](docs/screenshots/book-chapters.png)

## Progression with TerraFirmaCraft

With TFC installed, the TFC recipes are used. They follow its tiers and stay well before Create's mechanical pump:

| Tier | Blocks | Main ingredients |
|---|---|---|
| Bronze Age, no Create needed | channel, outlet, cistern, arch, noria | rock bricks, mortar, copper sheet; lumber, fired pots, axle |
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
| `aqueduct.json` | `max_level_run` (32), `channel_capacity` (1000), `transfer_rate` (100 mB/t), `outlet_pour_rate` (100 mB/t), `outlet_places_sources` (true), `cistern_capacity` (8000) |

**Tags**
- Fluids: `createaquaeductus:liftable` lists what the machines carry. `createaquaeductus:not_from_world` lists
  fluids they may carry but never take from the world.
- Items and blocks: `createaquaeductus:lifters`, `createaquaeductus:lifter_segments`, `createaquaeductus:aqueduct_parts`.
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
- An outlet can also fill waterloggable blocks below it.
- Lifter heads and sections, noria hubs and arches can stand in water: they are waterlogged and don't push the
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
- the noria in flowing water and in still water;
- the level-run limit and the step down;
- outlets making a source block and filling a cistern;
- salt water never mixing with fresh water;
- TFC river water collecting as fresh water;
- the section item building the body;
- the guide book recipe keeping its catalyst, and a milestone advancement completing.

`python -I tools/genresources.py` regenerates the JSON resources (models, blockstates, tags, recipes, default values,
and the Ponder text from the scene code). `python -I tools/genponder.py` regenerates the Ponder scene structures.

## License

[MIT](LICENSE) © 2026 Travelboy22
