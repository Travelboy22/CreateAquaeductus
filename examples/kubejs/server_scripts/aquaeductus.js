// Create: Aquaeductus - KubeJS 6 (Minecraft 1.20.1) examples. Copy into kubejs/server_scripts and run /reload.

// 1. Machine values. Each file replaces the mod's default file; fields you leave out keep their defaults.
//    Files: archimedes_screw, chain_pump, bucket_chain, noria, aqueduct (see the README for every field).
ServerEvents.highPriorityData(event => {
  // a taller, slower bucket chain
  event.addJson('createaquaeductus:aquaeductus/bucket_chain.json', {
    max_lift: 24,
    flow_per_rpm: 0.4,
    stress_per_block: 2.0
  })
  // aqueducts must fall one block every 16 blocks instead of 32, and outlets never make water blocks
  event.addJson('createaquaeductus:aquaeductus/aqueduct.json', {
    max_level_run: 16,
    outlet_places_sources: false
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
