// Create: Aquaeductus - KubeJS 6 (Minecraft 1.20.1) examples. Copy into kubejs/server_scripts and run /reload.

// 1. Machine values. The defaults come from config/createaquaeductus-common.toml; a file here overrides single fields
//    for this pack. Files: archimedes_screw, chain_pump, bucket_chain, noria, cistern (see the README for every field).
ServerEvents.highPriorityData(event => {
  // a taller, slower bucket chain
  event.addJson('createaquaeductus:aquaeductus/bucket_chain.json', {
    max_lift: 24,
    flow_per_rpm: 0.4,
    stress_per_block: 2.0
  })
  // bigger cisterns: 16 buckets
  event.addJson('createaquaeductus:aquaeductus/cistern.json', {
    capacity: 16000
  })
})

// 2. Tags.
ServerEvents.tags('fluid', event => {
  // machines carry this fluid; remove salt water to keep it out of aqueducts
  event.remove('createaquaeductus:liftable', ['tfc:salt_water', 'tfc:flowing_salt_water'])
})
ServerEvents.tags('item', event => {
  // recipe ingredients are tags: here the screw also accepts copper sheets
  event.add('createaquaeductus:ingredients/bronze_sheets', 'tfc:metal/sheet/copper')
})

// 3. Recipes: ids are createaquaeductus:tfc/<block> with TerraFirmaCraft, createaquaeductus:vanilla/<block> without it.
ServerEvents.recipes(event => {
  event.remove({ id: 'createaquaeductus:tfc/noria' })
  event.shaped('createaquaeductus:noria', ['PLP', 'LAL', 'PLP'], {
    P: 'tfc:ceramic/jug',
    L: '#tfc:lumber',
    A: '#tfc:axles'
  })
})

// 4. The guide book recipe type: a shapeless recipe that gives its catalyst back (like the milk buckets in a cake).
//    .book(id) makes the result that Patchouli book.
ServerEvents.recipes(event => {
  event.remove({ id: 'createaquaeductus:de_aquaeductu' })
  event.recipes.createaquaeductus.crafting_shapeless_keep_catalyst('patchouli:guide_book',
    ['minecraft:book', 'minecraft:bucket'], 'minecraft:bucket').book('createaquaeductus:de_aquaeductu')
})

// 5. Events (server scripts).
// Change how much water a machine takes each tick, or stop it. Fires every tick a machine works: keep it cheap.
AquaeductusEvents.lifting(event => {
  // event.machine: archimedes_screw, chain_pump, bucket_chain or noria; event.pos, event.fluid, event.amount (mB)
  if (event.machine == 'noria' && event.level.isRaining()) event.setAmount(event.amount * 2)
  if (String(event.level.dimension) == 'minecraft:the_nether') event.cancel()
})
// A machine's status changed (working, no_rotation, no_water, overstressed, ... ; a noria: turning, no_current, ...).
AquaeductusEvents.statusChanged(event => {
  console.info(`${event.machine} at ${event.pos}: ${event.oldStatus} -> ${event.newStatus}`)
})
// A machine started keeping a TerraFirmaCraft aqueduct full.
AquaeductusEvents.aqueductFed(event => {
  let player = event.level.getNearestPlayer(event.pos.x, event.pos.y, event.pos.z, 16, false)
  if (player) player.tell('The aqueduct is running')
})

// 6. The Aquaeductus binding: questions about a machine and the values in effect.
//    Aquaeductus.status(level, pos), Aquaeductus.isWorking(level, pos), Aquaeductus.lift(level, pos),
//    Aquaeductus.stats('bucket_chain').maxLift()
ServerEvents.loaded(event => console.info('Bucket chain lifts up to ' + Aquaeductus.stats('bucket_chain').maxLift() + ' blocks'))
