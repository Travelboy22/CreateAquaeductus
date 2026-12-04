"""Generates the mod's JSON resources (blockstates, models, loot tables, tags, recipes, default machine values, lang).

Run from the project folder:  python -I tools/genresources.py
Hand-written files are not touched; everything this script writes is listed in GENERATED below.
"""
import json
import math
import os
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'createaquaeductus'
A = os.path.join(ROOT, 'assets', MOD)
D = os.path.join(ROOT, 'data', MOD)


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def model(name, obj):
    write(os.path.join(A, 'models', 'block', name + '.json'), obj)


def item_model(name, parent):
    write(os.path.join(A, 'models', 'item', name + '.json'), {'parent': parent})


def blockstate(name, obj):
    write(os.path.join(A, 'blockstates', name + '.json'), obj)


def el(frm, to, tex, rot=None, faces=None, shade=True, uv=None):
    faces = faces or ['north', 'south', 'east', 'west', 'up', 'down']
    e = {'from': frm, 'to': to, 'faces': {f: ({'texture': tex, 'uv': uv} if uv else {'texture': tex}) for f in faces}}
    if rot:
        e['rotation'] = rot
    if not shade:
        e['shade'] = False
    return e


FACING_Y = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
WOOD = 'minecraft:block/spruce_planks'
LOG = 'minecraft:block/stripped_spruce_log'
DARK = 'minecraft:block/stripped_dark_oak_log'
STONE = 'minecraft:block/smooth_stone'
BRICK = 'minecraft:block/stone_bricks'
COPPER = 'minecraft:block/copper_block'

# ---------------------------------------------------------------- lifter heads
def head_model(name, extra, frame_tex):
    elements = [
        el([0, 0, 0], [16, 4, 16], '#frame'),
        el([1, 4, 1], [3, 15, 3], '#post'), el([13, 4, 1], [15, 15, 3], '#post'),
        el([1, 4, 13], [3, 15, 15], '#post'), el([13, 4, 13], [15, 15, 15], '#post'),
        el([1, 13, 1], [15, 15, 3], '#post'), el([1, 13, 13], [15, 15, 15], '#post'),
        # the spout at the front (north = facing): a little trough sticking out
        el([5, 6, -3], [11, 7, 2], '#spout', uv=[0, 0, 6, 5]), el([4, 6, -3], [5, 9, 2], '#spout', uv=[0, 0, 5, 3]),
        el([11, 6, -3], [12, 9, 2], '#spout', uv=[0, 0, 5, 3]),
    ] + extra
    model(name, {'parent': 'minecraft:block/block', 'textures': {'particle': frame_tex, 'frame': frame_tex, 'post': LOG,
                                                                  'spout': WOOD}, 'elements': elements})


head_model('archimedes_screw', [], WOOD)
head_model('chain_pump', [], WOOD)
head_model('bucket_chain', [el([0, 15, 0], [16, 16, 16], '#frame', faces=['up', 'down', 'north', 'south', 'east', 'west'])], LOG)
for name in ('archimedes_screw', 'chain_pump', 'bucket_chain'):
    blockstate(name, {'variants': {f'facing={f}': {'model': f'{MOD}:block/{name}', 'y': y} for f, y in FACING_Y.items()}})
    item_model(name, f'{MOD}:block/{name}')

# ---------------------------------------------------------------- segments
# Archimedes screw: an open wooden trough tilted 45 degrees, rising to the north (the head's side)
rot45 = {'origin': [8, 8, 8], 'axis': 'x', 'angle': 45}
# (no end faces: neighbouring sections overlap there, and a 45-degree end face shows a stretched texture)
SIDES = ['up', 'down', 'east', 'west']
# explicit UVs: automatic ones would reach past the block and sample the neighbouring atlas textures
screw = [
    el([2, 1, -3.3], [14, 2, 19.3], '#t', rot45, SIDES, uv=[0, 0, 16, 16]),
    el([1, 1, -3.3], [2, 7, 19.3], '#t', rot45, SIDES, uv=[0, 0, 16, 16]),
    el([14, 1, -3.3], [15, 7, 19.3], '#t', rot45, SIDES, uv=[0, 0, 16, 16]),
]
model('archimedes_screw_segment', {'parent': 'minecraft:block/block', 'textures': {'particle': WOOD, 't': WOOD},
                                   'elements': screw})

# Chain pump: a stepped wooden trough falling 8 pixels across the block (two half-step variants)
def chain_trough(base):
    els = []
    for i in range(4):
        z0, z1 = i * 4, i * 4 + 4
        floor = base + 8 - (i + 1) * 2
        els.append(el([2, floor, z0], [14, floor + 1, z1], '#t'))
        els.append(el([1, floor, z0], [2, floor + 6, z1], '#t'))
        els.append(el([14, floor, z0], [15, floor + 6, z1], '#t'))
    return els


model('chain_pump_segment_lower', {'parent': 'minecraft:block/block', 'textures': {'particle': WOOD, 't': WOOD},
                                   'elements': chain_trough(0)})
model('chain_pump_segment_upper', {'parent': 'minecraft:block/block', 'textures': {'particle': WOOD, 't': WOOD},
                                   'elements': chain_trough(8)})

# Bucket chain: a timber shaft frame
frame = [el([1, 0, 1], [3, 16, 3], '#p'), el([13, 0, 1], [15, 16, 3], '#p'), el([1, 0, 13], [3, 16, 15], '#p'),
         el([13, 0, 13], [15, 16, 15], '#p'), el([3, 7, 1], [13, 9, 2], '#p'), el([3, 7, 14], [13, 9, 15], '#p')]
model('bucket_chain_segment', {'parent': 'minecraft:block/block', 'textures': {'particle': LOG, 'p': LOG}, 'elements': frame})

for name in ('archimedes_screw_segment', 'bucket_chain_segment'):
    blockstate(name, {'variants': {f'facing={f},upper={u}': {'model': f'{MOD}:block/{name}', 'y': y}
                                   for f, y in FACING_Y.items() for u in ('false', 'true')}})
    item_model(name, f'{MOD}:block/{name}')
blockstate('chain_pump_segment', {'variants': {
    f'facing={f},upper={u}': {'model': f'{MOD}:block/chain_pump_segment_{"upper" if u == "true" else "lower"}', 'y': y}
    for f, y in FACING_Y.items() for u in ('false', 'true')}})
item_model('chain_pump_segment', f'{MOD}:block/chain_pump_segment_lower')

# ---------------------------------------------------------------- noria hub (axle along x)
model('noria', {'parent': 'minecraft:block/block', 'textures': {'particle': LOG, 'a': LOG, 'b': DARK},
                'elements': [el([0, 5, 5], [16, 11, 11], '#a'), el([6, 3, 3], [10, 13, 13], '#b')]})
blockstate('noria', {'variants': {'axis=x': {'model': f'{MOD}:block/noria'}, 'axis=z': {'model': f'{MOD}:block/noria', 'y': 90}}})
write(os.path.join(A, 'models', 'item', 'noria.json'), {
    'parent': f'{MOD}:block/noria',
    'display': {'gui': {'rotation': [30, 45, 0], 'scale': [0.625, 0.625, 0.625]}}})

# ---------------------------------------------------------------- aqueduct channel / outlet
def channel_models(prefix, tex, outlet):
    floor = [el([0, 0, 0], [16, 4, 16], '#s')]
    if outlet:
        floor = [el([0, 0, 0], [16, 4, 6], '#s'), el([0, 0, 10], [16, 4, 16], '#s'), el([0, 0, 6], [6, 4, 10], '#s'),
                 el([10, 0, 6], [16, 4, 10], '#s'),
                 # bronze spout under the hole
                 el([6, -3, 6], [10, 0, 7], '#c', uv=[0, 0, 4, 3]), el([6, -3, 9], [10, 0, 10], '#c', uv=[0, 0, 4, 3]),
                 el([6, -3, 7], [7, 0, 9], '#c', uv=[0, 0, 2, 3]), el([9, -3, 7], [10, 0, 9], '#c', uv=[0, 0, 2, 3])]
    model(prefix + '_floor', {'parent': 'minecraft:block/block', 'textures': {'particle': tex, 's': tex, 'c': COPPER},
                              'elements': floor + [el([0, 4, 0], [3, 14, 3], '#s'), el([13, 4, 0], [16, 14, 3], '#s'),
                                                   el([0, 4, 13], [3, 14, 16], '#s'), el([13, 4, 13], [16, 14, 16], '#s')]})
    model(prefix + '_wall', {'parent': 'minecraft:block/block', 'textures': {'particle': tex, 's': tex},
                             'elements': [el([3, 4, 0], [13, 14, 3], '#s')]})
    parts = [{'apply': {'model': f'{MOD}:block/{prefix}_floor'}}]
    for f, y in FACING_Y.items():
        parts.append({'when': {f: 'false'}, 'apply': {'model': f'{MOD}:block/{prefix}_wall', 'y': y, 'uvlock': True}})
    return parts


blockstate('aqueduct_channel', {'multipart': channel_models('aqueduct_channel', STONE, False)})
blockstate('aqueduct_outlet', {'multipart': channel_models('aqueduct_outlet', STONE, True)})
for name in ('aqueduct_channel', 'aqueduct_outlet'):
    model(name + '_item', {'parent': f'{MOD}:block/{name}_floor', 'textures': {'s': STONE},
                           'elements': json.load(open(os.path.join(A, 'models', 'block', name + '_floor.json')))['elements']
                           + [el([3, 4, 13], [13, 14, 16], '#s'), el([3, 4, 0], [13, 14, 3], '#s')]})
    item_model(name, f'{MOD}:block/{name}_item')

# ---------------------------------------------------------------- cistern
model('cistern', {'parent': 'minecraft:block/block', 'textures': {'particle': BRICK, 's': BRICK},
                  'elements': [el([0, 0, 0], [16, 2, 16], '#s'), el([0, 2, 0], [16, 16, 2], '#s'), el([0, 2, 14], [16, 16, 16], '#s'),
                               el([0, 2, 2], [2, 16, 14], '#s'), el([14, 2, 2], [16, 16, 14], '#s')]})
blockstate('cistern', {'variants': {'': {'model': f'{MOD}:block/cistern'}}})
item_model('cistern', f'{MOD}:block/cistern')

# ---------------------------------------------------------------- arch (same profile as ArchBlock.underside)
def underside(shape, c):
    u = c * 2 + 1
    if shape == 'single':
        return round(math.sqrt(max(0, 64 - (u - 8) ** 2)))
    if shape == 'left':
        return round(min(12, math.sqrt(max(0, 256 - (16 - u) ** 2))))
    return round(min(12, math.sqrt(max(0, 256 - u * u))))


for shape in ('single', 'left', 'right'):
    els = [el([c * 2, underside(shape, c), 0], [c * 2 + 2, 16, 16], '#s') for c in range(8)]
    model(f'aqueduct_arch_{shape}', {'parent': 'minecraft:block/block', 'textures': {'particle': BRICK, 's': BRICK}, 'elements': els})
blockstate('aqueduct_arch', {'variants': {f'axis={a},shape={s}': ({'model': f'{MOD}:block/aqueduct_arch_{s}'} if a == 'x' else
                                                                  {'model': f'{MOD}:block/aqueduct_arch_{ {"single": "single", "left": "right", "right": "left"}[s]}', 'y': 90})
                                          for a in ('x', 'z') for s in ('single', 'left', 'right')}})
item_model('aqueduct_arch', f'{MOD}:block/aqueduct_arch_single')

# ---------------------------------------------------------------- loot tables
BLOCKS = ['archimedes_screw', 'archimedes_screw_segment', 'chain_pump', 'chain_pump_segment', 'bucket_chain',
          'bucket_chain_segment', 'noria', 'aqueduct_channel', 'aqueduct_outlet', 'cistern', 'aqueduct_arch']
for b in BLOCKS:
    write(os.path.join(D, 'loot_table', 'blocks', b + '.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{b}'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

# ---------------------------------------------------------------- tags
WOODEN = ['archimedes_screw', 'archimedes_screw_segment', 'chain_pump', 'chain_pump_segment', 'bucket_chain',
          'bucket_chain_segment', 'noria']
STONEY = ['aqueduct_channel', 'aqueduct_outlet', 'cistern', 'aqueduct_arch']
write(os.path.join(ROOT, 'data', 'minecraft', 'tags', 'block', 'mineable', 'axe.json'), {'values': [f'{MOD}:{b}' for b in WOODEN]})
write(os.path.join(ROOT, 'data', 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json'), {'values': [f'{MOD}:{b}' for b in STONEY]})
write(os.path.join(ROOT, 'data', 'create', 'tags', 'block', 'wrench_pickup.json'),
      {'values': [f'{MOD}:{b}' for b in WOODEN]})


def opt(i):
    return {'id': i, 'required': False}


write(os.path.join(D, 'tags', 'fluid', 'liftable.json'), {'values': [
    'minecraft:water', 'minecraft:flowing_water', opt('tfc:river_water'), opt('tfc:salt_water'), opt('tfc:flowing_salt_water'),
    opt('tfc:spring_water'), opt('tfc:flowing_spring_water')]})
write(os.path.join(D, 'tags', 'fluid', 'not_from_world.json'), {'values': []})

LIFTERS = ['archimedes_screw', 'chain_pump', 'bucket_chain']
SEGMENTS = [n + '_segment' for n in LIFTERS]
for kind in ('item', 'block'):
    write(os.path.join(D, 'tags', kind, 'lifters.json'), {'values': [f'{MOD}:{b}' for b in LIFTERS + ['noria']]})
    write(os.path.join(D, 'tags', kind, 'lifter_segments.json'), {'values': [f'{MOD}:{b}' for b in SEGMENTS]})
    write(os.path.join(D, 'tags', kind, 'aqueduct_parts.json'), {'values': [f'{MOD}:{b}' for b in STONEY]})

ROCKS = ['granite', 'diorite', 'gabbro', 'shale', 'claystone', 'limestone', 'conglomerate', 'dolomite', 'chert', 'chalk',
         'rhyolite', 'basalt', 'andesite', 'dacite', 'quartzite', 'slate', 'phyllite', 'schist', 'gneiss', 'marble']
# Ingredient tags for the TerraFirmaCraft recipes. Packs can swap ingredients by editing a tag (datapack or KubeJS
# ServerEvents.tags) instead of rewriting the recipes.
ING = {
    'aqueduct_bricks': [opt(f'tfc:brick/{r}') for r in ROCKS],
    'mortar': [opt('tfc:mortar')],
    'lumber': [opt('#tfc:lumber')],
    'bronze_sheets': [opt('tfc:metal/sheet/bronze'), opt('tfc:metal/sheet/bismuth_bronze'), opt('tfc:metal/sheet/black_bronze')],
    'copper_sheets': [opt('tfc:metal/sheet/copper')],
    'axles': [opt('#tfc:axles')],
    'lifter_chains': [opt('tfc:metal/chain/wrought_iron'), opt('tfc:metal/chain/steel')],
    'lifter_buckets': [opt('tfc:wooden_bucket')],
    'noria_pots': [opt('tfc:ceramic/pot')],
    'ropes': [opt('tfc:jute_fiber')],
}
for name, values in ING.items():
    write(os.path.join(D, 'tags', 'item', 'ingredients', name + '.json'), {'values': values})

# ---------------------------------------------------------------- recipes
# Two sets: recipe/tfc/* (loaded with TerraFirmaCraft, using the ingredient tags above) and recipe/vanilla/* (loaded
# without it, using vanilla and Create items).
TFC = [{'type': 'neoforge:mod_loaded', 'modid': 'tfc'}]
NO_TFC = [{'type': 'neoforge:not', 'value': {'type': 'neoforge:mod_loaded', 'modid': 'tfc'}}]


def ing(v):
    if isinstance(v, dict):
        return v
    if v.startswith('#'):
        return {'tag': v[1:]}
    if ':' in v:
        return {'item': v}
    return {'tag': f'{MOD}:ingredients/{v}'}


def shaped(folder, cond, name, pattern, key, count=1):
    write(os.path.join(D, 'recipe', folder, name + '.json'), {
        'neoforge:conditions': cond,
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern,
        'key': {k: ing(v) for k, v in key.items()},
        'result': {'id': f'{MOD}:{name}', 'count': count}})


def shapeless(folder, cond, name, ings, count=1):
    write(os.path.join(D, 'recipe', folder, name + '.json'), {
        'neoforge:conditions': cond,
        'type': 'minecraft:crafting_shapeless', 'category': 'building',
        'ingredients': [ing(i) for i in ings],
        'result': {'id': f'{MOD}:{name}', 'count': count}})


# TFC. Aqueduct parts and the noria: bronze age, no Create needed.
shaped('tfc', TFC, 'aqueduct_channel', ['BMB', 'BBB'], {'B': 'aqueduct_bricks', 'M': 'mortar'}, 4)
shapeless('tfc', TFC, 'aqueduct_outlet', [f'{MOD}:aqueduct_channel', 'copper_sheets'])
shaped('tfc', TFC, 'cistern', ['B B', 'BMB', 'BBB'], {'B': 'aqueduct_bricks', 'M': 'mortar'})
shaped('tfc', TFC, 'aqueduct_arch', ['BMB', 'B B'], {'B': 'aqueduct_bricks', 'M': 'mortar'}, 4)
shaped('tfc', TFC, 'noria', ['PLP', 'LAL', 'PLP'], {'P': 'noria_pots', 'L': 'lumber', 'A': 'axles'})
# Screw and chain pump: wood and bronze. Bucket chain: wrought iron chain and wooden buckets.
shaped('tfc', TFC, 'archimedes_screw', ['LSL', 'LAL'], {'L': 'lumber', 'S': 'bronze_sheets', 'A': 'axles'})
shaped('tfc', TFC, 'archimedes_screw_segment', ['L', 'S', 'L'], {'L': 'lumber', 'S': 'bronze_sheets'}, 2)
shaped('tfc', TFC, 'chain_pump', ['LRL', 'SAS'], {'L': 'lumber', 'R': 'ropes', 'S': 'bronze_sheets', 'A': 'axles'})
shaped('tfc', TFC, 'chain_pump_segment', ['L L', 'LRL'], {'L': 'lumber', 'R': 'ropes'}, 4)
shaped('tfc', TFC, 'bucket_chain', ['CAC', 'LBL'], {'C': 'lifter_chains', 'A': 'axles', 'L': 'lumber', 'B': 'lifter_buckets'})
shaped('tfc', TFC, 'bucket_chain_segment', ['C', 'B', 'C'], {'C': 'lifter_chains', 'B': 'lifter_buckets'}, 2)

# Without TFC
shaped('vanilla', NO_TFC, 'aqueduct_channel', ['S S', 'SSS'], {'S': 'minecraft:stone_bricks'}, 4)
shapeless('vanilla', NO_TFC, 'aqueduct_outlet', [f'{MOD}:aqueduct_channel', 'minecraft:copper_ingot'])
shaped('vanilla', NO_TFC, 'cistern', ['S S', 'S S', 'SSS'], {'S': 'minecraft:stone_bricks'})
shaped('vanilla', NO_TFC, 'aqueduct_arch', ['SSS', 'S S'], {'S': 'minecraft:stone_bricks'}, 4)
shaped('vanilla', NO_TFC, 'noria', ['PLP', 'LAL', 'PLP'], {'P': 'minecraft:flower_pot', 'L': '#minecraft:planks', 'A': 'create:shaft'})
shaped('vanilla', NO_TFC, 'archimedes_screw', ['LSL', 'LAL'], {'L': '#minecraft:planks', 'S': 'minecraft:copper_ingot', 'A': 'create:shaft'})
shaped('vanilla', NO_TFC, 'archimedes_screw_segment', ['L', 'S', 'L'], {'L': '#minecraft:planks', 'S': 'minecraft:copper_ingot'}, 2)
shaped('vanilla', NO_TFC, 'chain_pump', ['LRL', 'SAS'], {'L': '#minecraft:planks', 'R': 'minecraft:string', 'S': 'minecraft:copper_ingot', 'A': 'create:shaft'})
shaped('vanilla', NO_TFC, 'chain_pump_segment', ['L L', 'LRL'], {'L': '#minecraft:planks', 'R': 'minecraft:string'}, 4)
shaped('vanilla', NO_TFC, 'bucket_chain', ['CAC', 'LBL'], {'C': 'minecraft:chain', 'A': 'create:shaft', 'L': '#minecraft:planks', 'B': 'minecraft:bucket'})
shaped('vanilla', NO_TFC, 'bucket_chain_segment', ['C', 'B', 'C'], {'C': 'minecraft:chain', 'B': 'minecraft:bucket'}, 2)

# ---------------------------------------------------------------- default machine values (packs override these files)
write(os.path.join(D, 'aquaeductus', 'archimedes_screw.json'),
      {'max_lift': 6, 'flow_per_rpm': 2.0, 'stress_per_block': 1.0, 'min_water_blocks': 2, 'drain_world_water': False})
write(os.path.join(D, 'aquaeductus', 'chain_pump.json'),
      {'max_lift': 8, 'flow_per_rpm': 1.25, 'stress_per_block': 1.0, 'min_water_blocks': 2, 'drain_world_water': False})
write(os.path.join(D, 'aquaeductus', 'bucket_chain.json'),
      {'max_lift': 16, 'flow_per_rpm': 0.5, 'stress_per_block': 1.5, 'min_water_blocks': 2, 'drain_world_water': False})
write(os.path.join(D, 'aquaeductus', 'noria.json'), {'flow': 10, 'min_current_blocks': 1, 'rpm': 2, 'drain_world_water': False})
write(os.path.join(D, 'aquaeductus', 'aqueduct.json'),
      {'max_level_run': 32, 'channel_capacity': 1000, 'transfer_rate': 100, 'outlet_pour_rate': 100,
       'outlet_places_sources': True, 'cistern_capacity': 8000})

# ---------------------------------------------------------------- lang
LANG = {
    'itemGroup.createaquaeductus': 'Create: Aquaeductus',
    'block.createaquaeductus.archimedes_screw': 'Archimedes Screw',
    'block.createaquaeductus.archimedes_screw_segment': 'Archimedes Screw Section',
    'block.createaquaeductus.chain_pump': 'Chain Pump',
    'block.createaquaeductus.chain_pump_segment': 'Chain Pump Trough',
    'block.createaquaeductus.bucket_chain': 'Bucket Chain',
    'block.createaquaeductus.bucket_chain_segment': 'Bucket Chain Shaft',
    'block.createaquaeductus.noria': 'Noria',
    'block.createaquaeductus.aqueduct_channel': 'Aqueduct Channel',
    'block.createaquaeductus.aqueduct_outlet': 'Aqueduct Outlet',
    'block.createaquaeductus.cistern': 'Cistern',
    'block.createaquaeductus.aqueduct_arch': 'Aqueduct Arch',
    'createaquaeductus.status.working': 'Lifting water',
    'createaquaeductus.status.no_rotation': 'Needs rotation',
    'createaquaeductus.status.no_body': 'No sections below the head',
    'createaquaeductus.status.too_tall': 'Too tall for one stage',
    'createaquaeductus.status.no_water': 'The bottom end is not in water',
    'createaquaeductus.status.no_outlet': 'Nothing in front to pour into',
    'createaquaeductus.status.outlet_full': 'Waiting: the tank in front is full',
    'createaquaeductus.status.overstressed': 'Overstressed',
    'createaquaeductus.noria.turning': 'Turning in the current',
    'createaquaeductus.noria.no_current': 'Needs moving water 3 blocks below the hub',
    'createaquaeductus.noria.blocked': 'The wheel is blocked',
    'createaquaeductus.noria.no_outlet': 'No channel or tank beside the top of the wheel',
    'createaquaeductus.goggles.lift': 'Lift: %s blocks',
    'createaquaeductus.goggles.flow': 'Flow: %s mB/s',
    'createaquaeductus.tooltip.lifter': 'Hold a section and right-click the head to extend the body downwards.',
}
write(os.path.join(A, 'lang', 'en_us.json'), LANG)
print('resources generated')

# ================================================================ De Aquaeductu (Cyclops Core infobook)
BOOK = 'de_aquaeductu'
P = 'info_book.createaquaeductus.'
write(os.path.join(A, 'models', 'item', BOOK + '.json'),
      {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{BOOK}'}})

# Any machine or aqueduct piece crafts the book and stays in the grid
CATALYSTS = ['archimedes_screw', 'archimedes_screw_segment', 'chain_pump', 'chain_pump_segment', 'bucket_chain',
             'bucket_chain_segment', 'noria', 'aqueduct_channel', 'aqueduct_outlet', 'cistern', 'aqueduct_arch']
write(os.path.join(D, 'tags', 'item', 'guide_catalysts.json'), {'values': [f'{MOD}:{c}' for c in CATALYSTS]})
write(os.path.join(D, 'recipe', BOOK + '.json'), {
    'type': f'{MOD}:crafting_shapeless_keep_catalyst', 'category': 'misc',
    'ingredients': [{'item': 'minecraft:book'}, {'tag': f'{MOD}:guide_catalysts'}],
    'catalyst': {'tag': f'{MOD}:guide_catalysts'},
    'result': {'id': f'{MOD}:{BOOK}'}})

# Pages: (section key, [paragraph texts], [appendix xml lines])
def recipes(*blocks):
    return [f'<appendix type="minecraft:crafting">{MOD}:{f}/{b}</appendix>' for b in blocks for f in ('tfc', 'vanilla')]


SECTIONS = [
    ('introduction', 'De Aquaeductu', [
        'Frontinus, water commissioner of Rome, wrote a book on the aqueducts of his city. This is a smaller one, for '
        'a smaller province.',
        'It explains how to lift water out of a river with screws, chains and wheels, and how to carry it in stone '
        'channels to where you need it. None of it needs you to pick up water with a bucket.',
        'You can make a new copy at any time: a book and any machine or aqueduct piece from this mod. The piece stays '
        'in the crafting grid.'],
     [f'<appendix type="minecraft:crafting">{MOD}:{BOOK}</appendix>']),
    ('getting_started', 'Getting Started', [
        'Water only flows downhill. To bring it up to a field or a house on a hill, you need a lifter at the river and '
        'an aqueduct from the top of the lifter to the place you want water.',
        'A simple first line: an &lArchimedes Screw&r from the river bank up to an &lAqueduct Channel&r, a few channels '
        'along the hillside, and an &lAqueduct Outlet&r at the end. The outlet fills a barrel under it, or makes a '
        'pool of real water if there is nothing below.',
        'Without Create power yet? A &lNoria&r turns in the river current by itself.'], []),
]

LIFT = [
    ('archimedes_screw', 'Archimedes Screw', [
        'A wooden screw in a sloped trough. Each turn carries water one step up the slope. It rises one block for '
        'every block back, up to 6 blocks.',
        'Place the head where the water should come out, facing the channel or tank. Then hold screw sections and '
        'right-click the head: each click adds a section at the bottom end, until it reaches the water.',
        'Turn it with a shaft into the back of the head. It needs 1 stress unit per RPM for each block it lifts, and '
        'moves 2 mB per tick for each RPM.'], recipes('archimedes_screw', 'archimedes_screw_segment')),
    ('chain_pump', 'Chain Pump', [
        'The square-pallet chain pump of Chinese farmers, the dragon backbone. Wooden paddles on an endless chain drag '
        'water up a long trough.',
        'The trough rises one block for every two blocks back, up to 8 blocks. Build it the same way as the screw, by '
        'right-clicking the head with troughs.',
        'Shafts go into the sides of the head. It moves 1.25 mB per tick for each RPM.'], recipes('chain_pump', 'chain_pump_segment')),
    ('bucket_chain', 'Bucket Chain', [
        'A chain of buckets running over a drum, as the Romans used in wells and mines. It lifts straight up, up to 16 '
        'blocks, the highest of all, but it is the slowest.',
        'Stand the shaft blocks in a column under the head. Shafts go into the sides of the head. It moves 0.5 mB per '
        'tick for each RPM, and needs 1.5 stress units per RPM for each block.'], recipes('bucket_chain', 'bucket_chain_segment')),
    ('noria', 'Noria', [
        'A great wheel with clay pots on its rim, turned by the river itself. It needs no Create power at all.',
        'Place the hub 3 blocks above moving water, such as a river. The wheel is 7 blocks across and its disc must be '
        'free of solid blocks. Still water will not turn it.',
        'The pots empty at the top, 3 blocks above the hub. Put a channel or a tank there, beside the wheel, on either '
        'side along the axle. It lifts water 6 blocks.'], recipes('noria')),
    ('intake', 'Intake and Stages', [
        'The bottom of a lifter must sit in or just above water, with at least 2 water blocks around it. A river or a '
        'pond is never used up.',
        'One lifter not high enough? Let it pour into a &lCistern&r, and stand the bottom of the next lifter beside '
        'that cistern. It will draw from the cistern instead of the river.',
        'Wear Engineer\'s Goggles to see what a machine is doing, and why it stopped.'], []),
]

AQUEDUCT = [
    ('channels', 'Channels and the Slope', [
        'Aqueduct channels join up with their neighbours. Water spreads along level channels for 32 blocks from the '
        'place it came in.',
        'After that it needs a step down: one channel one block lower, diagonally beside the last. The water pours over '
        'the edge and can run another 32 blocks. Roman builders gave their aqueducts the same gentle fall.',
        'Channels also pour into any tank beside them, and buckets work on them.'], recipes('aqueduct_channel')),
    ('outlets', 'Outlets and Fountains', [
        'An outlet is a channel with a spout in its floor. It fills whatever stands under it: a barrel, a cistern, a '
        'tank or a basin.',
        'With nothing under it, it collects a bucketful and makes a real water source block there, and keeps it full. '
        'Use it for fountains, pools and fields.'], recipes('aqueduct_outlet')),
    ('cisterns', 'Cisterns', [
        'A stone basin that holds 8 buckets. Use it between two lifters, or at the end of a line. A comparator reads '
        'how full it is.'], recipes('cistern')),
    ('arches', 'Arches', [
        'Arches carry an aqueduct over a valley. One arch spans a one block gap. Place a second arch beside it on the '
        'same line and the two join into one arch over a two block gap.',
        'A wrench changes an arch\'s shape.'], recipes('aqueduct_arch')),
]

TFC_PAGE = ('water', 'Kinds of Water', [
    'River water and flowing water are collected as plain fresh water. Salt water stays salt water, and hot spring '
    'water stays spring water.',
    'Each channel, cistern and lifter holds one kind of water at a time, so salt water never spoils a line of fresh '
    'water. Keep your sea water and your drinking water in separate aqueducts.'], [])

TUTORIALS = [
    ('river_wheel', 'The River Wheel', ['noria_turning'],
     'Build a noria over a river and give it a channel at the top. Watch it turn.',
     [('item', 4, f'{MOD}:aqueduct_channel'), ('item', 1, f'{MOD}:aqueduct_outlet')]),
    ('raising_water', 'Raising Water', ['water_lifted'],
     'Turn an Archimedes Screw, a Chain Pump or a Bucket Chain with Create power and lift your first water out of '
     'the river.',
     [('item', 2, f'{MOD}:archimedes_screw_segment'), ('item', 1, f'{MOD}:cistern')]),
    ('gentle_slope', 'The Gentle Slope', ['aqueduct_step', 'fountain'],
     'Lead an aqueduct down a step to a lower channel, and finish it with an outlet that makes a fountain.',
     [('item', 4, f'{MOD}:aqueduct_arch'), ('item', 4, f'{MOD}:aqueduct_channel')]),
    ('higher_still', 'Higher Still', ['staged_lift', 'lifted_high'],
     'Lift water 10 blocks or more with one machine, and feed a second lifter from a cistern.',
     [('item', 4, f'{MOD}:bucket_chain_segment')]),
]
EVENT_ICON = {'noria_turning': 'noria', 'water_lifted': 'archimedes_screw', 'aqueduct_step': 'aqueduct_channel',
              'fountain': 'aqueduct_outlet', 'staged_lift': 'cistern', 'lifted_high': 'bucket_chain'}
EVENT_TEXT = {
    'noria_turning': ('Turned by the River', 'Watch a noria turn in a river current'),
    'water_lifted': ('Water Raised', 'Lift water with a Create-powered lifter'),
    'aqueduct_step': ('A Gentle Fall', 'Watch water pour down a step in an aqueduct'),
    'fountain': ('Fons', 'Make a fountain with an aqueduct outlet'),
    'staged_lift': ('In Stages', 'Feed a lifter from a cistern'),
    'lifted_high': ('Higher Still', 'Lift water 10 blocks or more with one machine'),
}
PACK = ('pack_makers', 'For Pack Makers', [
    'Every number in this book can be changed by datapack or KubeJS: lift heights, flow, stress, the length of a '
    'level run, and the size of cisterns. Recipes use item tags for their ingredients.',
    'See the mod\'s README for the file names and fields.'], [])

lang = {
    'item.createaquaeductus.de_aquaeductu': 'De Aquaeductu',
    'item.createaquaeductus.de_aquaeductu.hint': 'A guide to lifting and carrying water, with tutorials.',
    P + 'section.main': 'De Aquaeductu',
    P + 'lifting': 'Lifting Water',
    P + 'aqueduct': 'The Aqueduct',
    P + 'tutorials': 'Tutorials',
    P + 'tag_index': 'Index',
    'gui.createaquaeductus.rewards': 'Rewards',
    'gui.createaquaeductus.advancements': 'Advancements',
    P + 'tutorials.introduction': 'About the Tutorials',
    P + 'tutorials.introduction.text1': 'Each tutorial is a small task. Do it near the machine and the book ticks it '
                                         'off. When every step is done, claim the reward on the page.',
    'advancements.createaquaeductus.root.title': 'De Aquaeductu',
    'advancements.createaquaeductus.root.description': 'Read about lifting and carrying water',
}
xml = ['<?xml version="1.0" encoding="utf-8"?>', f'<section name="{P}section.main">']


def section(key, title, paras, apps, indent='    '):
    lang[P + key] = title
    out = [f'{indent}<section name="{P}{key}">']
    for i, t in enumerate(paras, 1):
        for bad in ('\u2014', '\u2013'):
            assert bad not in t, key
        lang[f'{P}{key}.text{i}'] = t
        out.append(f'{indent}    <paragraph>{P}{key}.text{i}</paragraph>')
    # index tags: the items this page explains (taken from its recipe appendices)
    import re as _re
    items = []
    for a in apps:
        m = _re.search(r'"minecraft:crafting">' + MOD + r':(?:tfc/|vanilla/)?([a-z_]+)<', a)
        if m and m.group(1) not in items:
            items.append(m.group(1))
    out += [f'{indent}    <tag>{MOD}:{i}</tag>' for i in items]
    out += [indent + '    ' + a for a in apps]
    out.append(f'{indent}</section>')
    return out


for s in SECTIONS:
    xml += section(*s)
xml.append(f'    <section name="{P}lifting">')
for s in LIFT:
    xml += section(*s, indent='        ')
xml.append('    </section>')
xml.append(f'    <section name="{P}aqueduct">')
for s in AQUEDUCT:
    xml += section(*s, indent='        ')
xml.append('    </section>')
xml += section(*TFC_PAGE)
xml.append(f'    <section name="{P}tutorials">')
xml += section('tutorials.introduction', 'About the Tutorials', [lang[P + 'tutorials.introduction.text1']], [], '        ')
for key, title, events, text, rewards in TUTORIALS:
    apps = [f'<appendix type="advancement_rewards" id="{MOD}:{key}">', '    <advancements>']
    apps += [f'        <advancement id="{MOD}:tutorials/{key}/{e}" />' for e in events]
    apps += ['    </advancements>', '    <rewards>']
    apps += [f'        <reward type="{t}" amount="{n}">{i}</reward>' for t, n, i in rewards]
    apps += ['    </rewards>', '</appendix>']
    xml += section('tutorials.' + key, title, [text], apps, '        ')
    for e in events:
        t, d = EVENT_TEXT[e]
        lang[f'advancements.createaquaeductus.{e}.title'] = t
        lang[f'advancements.createaquaeductus.{e}.description'] = d
        write(os.path.join(D, 'advancement', 'tutorials', key, e + '.json'), {
            'parent': f'{MOD}:root',
            'display': {'icon': {'id': f'{MOD}:{EVENT_ICON[e]}'},
                        'title': {'translate': f'advancements.createaquaeductus.{e}.title'},
                        'description': {'translate': f'advancements.createaquaeductus.{e}.description'},
                        'show_toast': True, 'announce_to_chat': False},
            'criteria': {'event': {'trigger': f'{MOD}:waterworks', 'conditions': {'event': e}}}})
xml.append('    </section>')
xml += section(*PACK)
xml.append('</section>')
os.makedirs(os.path.join(D, 'info'), exist_ok=True)
with open(os.path.join(D, 'info', BOOK + '.xml'), 'w', encoding='utf-8', newline='\n') as f:
    f.write('\n'.join(xml) + '\n')
write(os.path.join(D, 'advancement', 'root.json'), {
    'display': {'icon': {'id': f'{MOD}:{BOOK}'}, 'title': {'translate': 'advancements.createaquaeductus.root.title'},
                'description': {'translate': 'advancements.createaquaeductus.root.description'},
                'background': 'minecraft:textures/block/stone_bricks.png', 'show_toast': False, 'announce_to_chat': False},
    'criteria': {'book': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:{BOOK}'}]}}}})

LANG.update(lang)
for k, v in LANG.items():
    for bad in ('\u2014', '\u2013'):
        assert bad not in v, k
write(os.path.join(A, 'lang', 'en_us.json'), LANG)
print('book generated')
