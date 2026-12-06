# Create: Aquaeductus 1.0.0 for 1.21.1 and 1.20.1

First release, for Minecraft 1.21.1 (NeoForge, Create 6.0.10) and 1.20.1 (Forge, Create 6.0.8). Both versions have the same features. TerraFirmaCraft is optional and the mod has no code dependency on it.

## Lifters

- Three Create kinetic machines, each a head block plus a line of section blocks: `createaquaeductus:archimedes_screw` (with `archimedes_screw_segment`), `chain_pump` (`chain_pump_segment`) and `bucket_chain` (`bucket_chain_segment`). Right-clicking the head with sections adds the next one at the bottom end; sneak to place a section by hand.
- Shapes: the screw rises one block per block back, the chain pump one block per two back, the bucket chain straight down.
- Defaults: screw 6 blocks, 2.0 mB/t per RPM, 1.0 su/RPM per block of lift; chain pump 8 blocks, 1.25 mB/t per RPM, 1.0 su/RPM; bucket chain 16 blocks, 0.5 mB/t per RPM, 1.5 su/RPM. Stress impact grows with the lift height.
- Outlet: every head pours down a chute into the block in front and one down (`head.relative(facing).below()`): a TFC aqueduct, or any block with a fluid handler.
- Intake: at least `minWaterBlocks` (2) water blocks in the 3x2x3 box around and below the bottom section. World water is not used up unless `drainWorldWater` is on. Screws and chain pumps never draw from a tank. A bucket chain can also stand in a cistern or an Aqueduct Well.
- Rotation comes from a shaft on the axis across the machine. The screw lifts either way; the chain pump and the bucket chain only lift one way and report `backwards` otherwise.
- Obstruction: the screw needs the corner blocks beside each diagonal step free of collision, the chain pump the block below each low trough section. Otherwise the status is `obstructed`.
- Statuses (goggles and scripts): `working`, `no_rotation`, `no_body`, `too_tall`, `no_water`, `no_outlet`, `outlet_full`, `overstressed`, `backwards`, `obstructed`.
- Heads and sections are waterloggable.

## Noria

- `createaquaeductus:noria`: a 7-block wheel turned by moving water 3 to 4 blocks below the hub (`minCurrentBlocks`, default 1). It turns with the stream and needs no Create rotation. Its disc must be free of solid blocks (`blocked` otherwise).
- 10 mB/t into a TFC aqueduct or fluid handler beside the top of the wheel, 2 blocks above the hub, on either side along the axle. A funnel is drawn on the side it pours to.
- Placed facing the player; the item shows the whole still wheel.

## Water handling

- Fluid tag `createaquaeductus:liftable`: water and TFC's fresh, river, salt and spring water. `createaquaeductus:not_from_world` (empty) lists fluids the machines carry but never take from the world.
- Flowing water and TFC river water are collected as their source fluid (plain water); salt and spring water keep their type. Tanks hold one fluid at a time.
- TFC aqueducts are recognized by class simple name (`AqueductBlock`) and their `fluid`, `facing` and side properties. A running machine sets the aqueduct at its outlet full and facing it; TFC carries the water down the line. When the machine stops it empties that block and the line drains. An invisible `createaquaeductus:aqueduct_stopper` keeps the open end towards the machine from spilling into it.
- `createaquaeductus:cistern`: an 8000 mB stone tank, open to pipes on every side, with a comparator signal.
- `createaquaeductus:aqueduct_well`: a channel piece for the bottom of a bucket chain, filled while a full aqueduct is open towards it. It refuses placed liquid.

## Guide book, advancements, Ponder

- *De Aquaeductu*, a Patchouli book. Patchouli is a required dependency and is not bundled.
- Recipe `createaquaeductus:de_aquaeductu` of type `createaquaeductus:crafting_shapeless_keep_catalyst`: a Book plus any item in `createaquaeductus:guide_catalysts` gives the book and leaves the catalyst in the grid. Optional `book` field picks the Patchouli book.
- Milestone advancements `createaquaeductus:water_lifted`, `noria_turning`, `aqueduct_fed`, `staged_lift` and `lifted_high`, fired near the machine. Some book chapters unlock with them.
- Ponder scenes for every machine, the cistern and the Aqueduct Well, under the Aquaeductus tag. With TFC installed the scenes show TFC aqueducts.

## Recipes and tags

- `createaquaeductus:tfc/<block>` when TerraFirmaCraft is loaded, `createaquaeductus:vanilla/<block>` otherwise (mod-loaded conditions).
- TFC recipe ingredients are item tags: `createaquaeductus:ingredients/aqueduct_bricks`, `mortar`, `lumber`, `bronze_sheets`, `axles`, `lifter_chains`, `lifter_buckets`, `noria_pots`, `ropes`.
- Block and item tags `createaquaeductus:lifters` and `createaquaeductus:lifter_segments`.

## Modpack customization

- Common config `createaquaeductus-common.toml`, read at start-up and on every save:
  - `machines.archimedes_screw`, `machines.chain_pump`, `machines.bucket_chain`: `maxLift`, `flowPerRpm`, `stressPerBlock`, `minWaterBlocks`, `drainWorldWater`.
  - `machines.noria`: `flow`, `minCurrentBlocks`, `rpm` (looks only), `drainWorldWater`.
  - `machines.cistern`: `capacity`.
  - `rules`: `intakeSourceBlocksOnly` (false), `feedTfcAqueducts` (true), `bucketChainFromCisterns` (true), `bucketChainFromAqueductWells` (true).
- Client config `createaquaeductus-client.toml`: `waterEffects` and `noriaDrips` (visual only). On 1.21.1 both files open from the Mods list's Config button.
- Per-world overrides: `data/createaquaeductus/aquaeductus/<machine>.json` for `archimedes_screw`, `chain_pump`, `bucket_chain`, `noria` and `cistern`. Fields in snake case (`max_lift`, `flow_per_rpm`, `stress_per_block`, `min_water_blocks`, `drain_world_water`, `flow`, `min_current_blocks`, `rpm`, `capacity`); fields left out keep the config value. The values in effect are logged on every reload.
- `drainWorldWater` removes one source block near the intake per 1000 mB lifted.

## KubeJS (optional)

- Loaded through `kubejs.plugins.txt` only when KubeJS is installed (2101.x on 1.21.1, 2001.x on 1.20.1). The mod runs the same without it.
- Server events in `AquaeductusEvents`:
  - `lifting`: `machine`, `pos`, `fluid`, `amount`; `setAmount(n)` changes the intake for this tick, `cancel()` stops it (and stops feeding an aqueduct meanwhile). Fires every tick a machine works.
  - `statusChanged`: `machine`, `pos`, `oldStatus`, `newStatus`.
  - `aqueductFed`: `machine`, `pos`, `aqueductPos`, `fluid`, when a machine starts keeping a TFC aqueduct full.
- Binding `Aquaeductus`: `status(level, pos)`, `isWorking(level, pos)`, `lift(level, pos)`, `stats(machine)`.
- Recipe schema `createaquaeductus:crafting_shapeless_keep_catalyst(result, ingredients, catalyst)` with `.book(id)`. On 1.21.1 it is a JSON schema in `data/createaquaeductus/kubejs/recipe_schema/`, on 1.20.1 a Java schema.
- `examples/kubejs/server_scripts/aquaeductus.js` in the source repository covers values, tags, recipes, every event and the binding.
- Java mods can use the same hooks without KubeJS through `dev.travelboy.createaquaeductus.api.AquaeductusEvents` and `AquaeductusAPI`.

## Requirements

- 1.21.1: NeoForge 21.1 or newer, Create 6.0.10 or newer (6.0.x), Patchouli 1.21.1-90 or newer.
- 1.20.1: Forge 47 or newer, Create 6.0.8 or newer (6.0.x), Patchouli 1.20.1-81 or newer.
- Optional: TerraFirmaCraft (4.0 or newer on 1.21.1, 3.0 or newer on 1.20.1), KubeJS.
