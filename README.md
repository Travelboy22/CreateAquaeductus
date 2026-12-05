# Create: Aquaeductus (Forge 1.20.1)

Ancient ways to lift and carry water, for [Create](https://modrinth.com/mod/create) and
[TerraFirmaCraft](https://modrinth.com/mod/terrafirmacraft). Lift river water up a hill with an Archimedes screw, a
Chinese chain pump, a bucket chain or a river-driven noria into TerraFirmaCraft's own aqueducts, a cistern, or Create
tanks and pipes. You don't need to pick up or place any water source blocks.

This branch is the **Minecraft 1.20.1 / Forge** version. The NeoForge 1.21.1 version is on the [`1.21.1` branch](../../tree/1.21.1).

![A noria turned by a stream and lifters filling TerraFirmaCraft aqueducts](docs/screenshots/showcase.png)

## The machines

![An Archimedes screw lifting water into a TFC aqueduct](docs/screenshots/archimedes-screw.png)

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

- **Intake.** A lifter takes water from the world: at least 2 water blocks around and below its bottom section. World
  water is **not** used up, so a river or a pond keeps working forever (packs can turn that on with `drainWorldWater`).
  Screws and chain pumps never draw from a tank; only a bucket chain can stand in a cistern or an aqueduct well.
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

![De Aquaeductu: the Archimedes Screw chapter](docs/screenshots/guide-book.png)

## Progression with TerraFirmaCraft

With TFC installed, the TFC recipes are used. They follow its tiers and stay well before Create's mechanical pump:

| Tier | Blocks | Main ingredients |
|---|---|---|
| Bronze Age, no Create needed | cistern, noria | rock bricks, mortar; lumber, fired pots, axle |
| Bronze Age + any rotation | Archimedes screw, chain pump | lumber, bronze sheets, jute fiber, axle |
| Wrought iron | bucket chain | wrought iron chain, wooden buckets, lumber, axle |

Without TFC, simpler recipes use vanilla and Create items (stone bricks, planks, copper, chain, bucket, shaft).

## For modpack makers

Everything below works without touching code. Values are layered: the **config file** sets the defaults for every
world, a **datapack** can override single fields per world, and **KubeJS** scripts can change the water a machine lifts
tick by tick.

### Config files

`config/createaquaeductus-common.toml` holds every machine value and the gameplay rules. Every option has a comment
with its default and range. It is read at start-up and again whenever the file is saved while the game runs. (Forge 1.20.1 has
no in-game config screen: edit the file.)

| Section | Option (default) |
|---|---|
| `machines.archimedes_screw` | `maxLift` (6), `flowPerRpm` (2.0 mB/t per RPM), `stressPerBlock` (1.0 su/RPM per block), `minWaterBlocks` (2), `drainWorldWater` (false) |
| `machines.chain_pump` | `maxLift` (8), `flowPerRpm` (1.25), `stressPerBlock` (1.0), `minWaterBlocks` (2), `drainWorldWater` (false) |
| `machines.bucket_chain` | `maxLift` (16), `flowPerRpm` (0.5), `stressPerBlock` (1.5), `minWaterBlocks` (2), `drainWorldWater` (false) |
| `machines.noria` | `flow` (10 mB/t), `minCurrentBlocks` (1), `rpm` (2, looks only), `drainWorldWater` (false) |
| `machines.cistern` | `capacity` (8000 mB) |
| `rules` | `intakeSourceBlocksOnly` (false): only source water blocks count towards `minWaterBlocks`; TFC river water still counts |
| | `feedTfcAqueducts` (true): machines keep a TFC aqueduct at their outlet full; when false they only pour into tanks and pipes |
| | `bucketChainFromCisterns` (true), `bucketChainFromAqueductWells` (true): the two ways to lift in stages |

`drainWorldWater` makes a machine use up one source block near its intake for every 1000 mB it lifts from the world.

`config/createaquaeductus-client.toml` is visual only: `waterEffects` (true) draws the water moving in the machines
and the streams they pour, and `noriaDrips` (true) draws the drips falling from the noria's pots.

### Datapack overrides

A file at `data/createaquaeductus/aquaeductus/<machine>.json` overrides single fields for every world that has the
datapack. Fields left out keep the config value; the mod ships no such files. The files are `archimedes_screw`,
`chain_pump`, `bucket_chain`, `noria` and `cistern`, with the fields in snake case:

```json
{ "max_lift": 24, "flow_per_rpm": 0.4, "stress_per_block": 2.0 }
```

Lifter fields: `max_lift`, `flow_per_rpm`, `stress_per_block`, `min_water_blocks`, `drain_world_water`. Noria fields:
`flow`, `min_current_blocks`, `rpm`, `drain_world_water`. Cistern field: `capacity`. The values in effect are logged on
every reload ("Aquaeductus machine values: ...").

### Tags

- Fluids: `createaquaeductus:liftable` lists what the machines carry (water and TFC's fresh, river, salt and spring
  water). `createaquaeductus:not_from_world` lists fluids they may carry but never take from the world (empty).
- Items and blocks: `createaquaeductus:lifters` (the three heads) and `createaquaeductus:lifter_segments`.
- `createaquaeductus:guide_catalysts`: the items that, with a book, craft *De Aquaeductu* (every machine and the cistern).
- Recipe ingredients of the TFC recipes: `createaquaeductus:ingredients/*`: `aqueduct_bricks`, `mortar`, `lumber`,
  `bronze_sheets`, `axles`, `lifter_chains`, `lifter_buckets`, `noria_pots`, `ropes`. Swap an ingredient by editing
  the tag instead of rewriting the recipe.

### Recipes

Plain datapack recipes: `createaquaeductus:tfc/<block>` when TerraFirmaCraft is installed, `createaquaeductus:vanilla/<block>`
without it (each is gated with a mod-loaded condition). The guide book recipe is `createaquaeductus:de_aquaeductu`, of the
type `createaquaeductus:crafting_shapeless_keep_catalyst`: a shapeless recipe that leaves its catalyst in the grid.

```json
{ "type": "createaquaeductus:crafting_shapeless_keep_catalyst",
  "ingredients": [ { "item": "minecraft:book" }, { "tag": "createaquaeductus:guide_catalysts" } ],
  "catalyst": { "tag": "createaquaeductus:guide_catalysts" },
  "result": { "item": "patchouli:guide_book" },
  "book": "createaquaeductus:de_aquaeductu" }
```

`book` is optional: with it the result is that Patchouli book, without it the plain `result` item.

### KubeJS

KubeJS is optional; nothing in the mod needs it. With KubeJS 6 (2001.x) installed you get:

**Server events** in `AquaeductusEvents` (server scripts). `event.machine` is `archimedes_screw`, `chain_pump`,
`bucket_chain` or `noria`; `event.pos` is the lifter's head or the noria's hub; `event.level` is the level.

| Event | Fields | What you can do |
|---|---|---|
| `lifting` | `machine`, `pos`, `fluid`, `amount` (mB this tick) | `event.setAmount(n)` changes it, `event.cancel()` stops it for this tick (and an aqueduct it feeds stops being fed). Fires every tick a machine works, so keep it cheap. |
| `statusChanged` | `machine`, `pos`, `oldStatus`, `newStatus` | react. Lifter statuses: `working`, `no_rotation`, `no_body`, `too_tall`, `no_water`, `no_outlet`, `outlet_full`, `overstressed`, `backwards`, `obstructed`. Noria: `turning`, `no_current`, `no_outlet`, `blocked`. |
| `aqueductFed` | `machine`, `pos`, `aqueductPos`, `fluid` | react when a machine starts keeping a TFC aqueduct full. |

**Binding** `Aquaeductus`: `Aquaeductus.status(level, pos)`, `Aquaeductus.isWorking(level, pos)`,
`Aquaeductus.lift(level, pos)`, and `Aquaeductus.stats('bucket_chain')` for the values in effect (`.maxLift()`, ...).

**Recipe schema**: `event.recipes.createaquaeductus.crafting_shapeless_keep_catalyst(result, ingredients, catalyst)`,
with `.book('namespace:book_id')` to make the result a Patchouli book.

```js
AquaeductusEvents.lifting(event => {
  if (event.machine == 'noria' && event.level.isRaining()) event.setAmount(event.amount * 2)
})
ServerEvents.recipes(event => {
  event.recipes.createaquaeductus.crafting_shapeless_keep_catalyst('patchouli:guide_book',
    ['minecraft:book', 'minecraft:bucket'], 'minecraft:bucket').book('createaquaeductus:de_aquaeductu')
})
```

Machine values can also be set from a script with `ServerEvents.highPriorityData` (a datapack override file). The full
example, [`examples/kubejs/server_scripts/aquaeductus.js`](examples/kubejs/server_scripts/aquaeductus.js), covers
values, tags, recipes, every event and the binding.

### Java API

Other mods can use `dev.travelboy.createaquaeductus.api` without KubeJS: `AquaeductusEvents.register(listener)` gets
the same three hooks (`lifting` returns the new amount), and `AquaeductusAPI` answers the same questions as the binding.

## Compatibility

- Requires Create 6.0.8 or newer (6.0.x). TerraFirmaCraft (3.2) is optional; the mod has no code dependency on it.
- Requires [Patchouli](https://modrinth.com/mod/patchouli) for the guide book. TerraFirmaCraft already needs it.
- Fills and drains any block with a Forge fluid handler: TFC barrels, Create tanks, basins and pipes, and other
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
- a screw or chain pump blocked by a solid block in its slope, and a screw ignoring tanks at its intake;
- a bucket chain lifting from an aqueduct well, and salt water staying salt;
- the noria in flowing water and in still water, turning with its stream;
- TFC river water collecting as fresh water;
- the section item building the body;
- the guide book recipe keeping its catalyst, and a milestone advancement completing.

`python -I tools/genresources.py` regenerates the JSON resources (models, blockstates, tags, recipes, the guide book,
lang, and the Ponder text from the scene code). `python -I tools/genponder.py` regenerates the Ponder scene structures. `python -I tools/genshowcase.py <folder>` builds
a showcase structure with every machine working (see the script for how to place it in a superflat world).

## License

[MIT](LICENSE) © 2026 Travelboy22
