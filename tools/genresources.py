"""Generates the mod's JSON resources (blockstates, models, loot tables, tags, recipes, default machine values, lang).

Run from the project folder:  python -I tools/genresources.py
Hand-written files are not touched; everything this script writes is listed in GENERATED below.
"""
import json
import math
import os
import re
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
def head_model(name, extra, frame_tex, chute):
    # no floor: the chain wheel or drum turns in the middle of the head and the paddles or buckets pass through its
    # bottom, so there are only rails along the two sides at the bottom
    elements = [
        el([0, 0, 0], [2, 3, 16], '#frame'), el([14, 0, 0], [16, 3, 16], '#frame'),
        el([1, 4, 1], [3, 15, 3], '#post'), el([13, 4, 1], [15, 15, 3], '#post'),
        el([1, 4, 13], [3, 15, 15], '#post'), el([13, 4, 13], [15, 15, 15], '#post'),
        el([1, 13, 1], [15, 15, 3], '#post'), el([1, 13, 13], [15, 15, 15], '#post'),
    ] + chute + extra
    model(name, {'parent': 'minecraft:block/block', 'textures': {'particle': frame_tex, 'frame': frame_tex, 'post': LOG,
                                                                  'spout': WOOD}, 'elements': elements})


# The screw's head is an open timber gearbox: the bevel gears where the cross shaft meets the screw turn inside it, and the
# screw leaves it through the open lower back, so it has no floor, only rails round the bottom edge.
model('archimedes_screw', {'parent': 'minecraft:block/block', 'textures': {'particle': WOOD, 'frame': WOOD, 'post': LOG, 'spout': WOOD},
                           'elements': [
    el([1, 0, 1], [3, 15, 3], '#post'), el([13, 0, 1], [15, 15, 3], '#post'),
    el([1, 0, 13], [3, 15, 15], '#post'), el([13, 0, 13], [15, 15, 15], '#post'),
    el([0, 0, 0], [4, 2, 2], '#frame'), el([12, 0, 0], [16, 2, 2], '#frame'),  # (the chute passes between)
    el([0, 0, 2], [2, 2, 16], '#frame'), el([14, 0, 2], [16, 2, 16], '#frame'),
    el([1, 13, 1], [15, 15, 3], '#post'), el([1, 13, 13], [15, 15, 15], '#post'),
    el([1, 13, 3], [3, 15, 13], '#post'), el([13, 13, 3], [15, 15, 13], '#post'),
] + [el(a, b, '#spout', uv=uv) for a, b, uv in [
    # the chute: from under the screw's top end, out through the front, over the aqueduct below and in front
    ([5, 0, -6], [11, 1, 8], [0, 0, 6, 14]), ([4, 0, -6], [5, 3, 5], [0, 0, 11, 3]), ([11, 0, -6], [12, 3, 5], [0, 0, 11, 3])]]})
# Chutes out of the front (north = facing), pouring into the aqueduct one block down. The chain pump's runs along the
# floor from under its chain wheel (walls only in front of the wheel, where the paddles don't pass); the bucket chain's
# sits at mid height, in front of the buckets, which tip forward onto it over the drum.
head_model('chain_pump', [], WOOD, [el([5, 0, -6], [11, 1, 8], '#spout', uv=[0, 0, 6, 14]),
                                    el([4, 0, -6], [5, 3, 2], '#spout', uv=[0, 0, 8, 3]),
                                    el([11, 0, -6], [12, 3, 2], '#spout', uv=[0, 0, 8, 3])])
# the bucket chain's head has no roof: the buckets turn over the top of the drum inside it
head_model('bucket_chain', [], LOG, [el([5, 6, -6], [11, 7, 1], '#spout', uv=[0, 0, 6, 7]),
                                     el([4, 6, -6], [5, 9, 1], '#spout', uv=[0, 0, 7, 3]),
                                     el([11, 6, -6], [12, 9, 1], '#spout', uv=[0, 0, 7, 3])])
for name in ('archimedes_screw', 'chain_pump', 'bucket_chain'):
    blockstate(name, {'variants': {f'facing={f}': {'model': f'{MOD}:block/{name}', 'y': y} for f, y in FACING_Y.items()}})
    item_model(name, f'{MOD}:block/{name}')

# ---------------------------------------------------------------- segments
# Archimedes screw: an open wooden trough tilted 45 degrees, rising to the north (the head's side)
rot45 = {'origin': [8, 8, 8], 'axis': 'x', 'angle': 45}
# (no end faces: neighbouring sections overlap there, and a 45-degree end face shows a stretched texture)
SIDES = ['up', 'down', 'east', 'west']
# explicit UVs: automatic ones would reach past the block and sample the neighbouring atlas textures
# low walls (3 pixels over the floor), so the pockets of water riding up the screw show over them from the side
screw = [
    el([2, 1, -3.3], [14, 2, 19.3], '#t', rot45, SIDES, uv=[0, 0, 16, 16]),
    el([1, 1, -3.3], [2, 5, 19.3], '#t', rot45, SIDES, uv=[0, 0, 16, 16]),
    el([14, 1, -3.3], [15, 5, 19.3], '#t', rot45, SIDES, uv=[0, 0, 16, 16]),
]
model('archimedes_screw_segment', {'parent': 'minecraft:block/block', 'textures': {'particle': WOOD, 't': WOOD},
                                   'elements': screw})

# Chain pump: the trough, paddles, chains and the trestles under it are all drawn by the head's renderer along the true
# 1-in-2 slope, so the sections show nothing of their own (the item shows a piece of trough).
def chain_trough(base):
    els = []
    for i in range(4):
        z0, z1 = i * 4, i * 4 + 4
        floor = base + 8 - (i + 1) * 2
        els.append(el([2, floor, z0], [14, floor + 1, z1], '#t'))
        els.append(el([1, floor, z0], [2, floor + 6, z1], '#t'))
        els.append(el([14, floor, z0], [15, floor + 6, z1], '#t'))
    return els


model('chain_pump_segment_lower', {'parent': 'minecraft:block/block', 'textures': {'particle': WOOD}, 'elements': []})
# (the trestles under the trough are drawn by the renderer too, so they reach exactly up to its sloping underside)
model('chain_pump_segment_upper', {'parent': 'minecraft:block/block', 'textures': {'particle': WOOD}, 'elements': []})
model('chain_pump_segment_item', {'parent': 'minecraft:block/block', 'textures': {'particle': WOOD, 't': WOOD},
                                  'elements': chain_trough(0)})

# Bucket chain: a timber shaft frame
# (crossbars on the sides only: the buckets run up and down the front and back inside the frame)
frame = [el([1, 0, 1], [3, 16, 3], '#p'), el([13, 0, 1], [15, 16, 3], '#p'), el([1, 0, 13], [3, 16, 15], '#p'),
         el([13, 0, 13], [15, 16, 15], '#p'), el([1, 7, 3], [2, 9, 13], '#p'), el([14, 7, 3], [15, 9, 13], '#p')]
model('bucket_chain_segment', {'parent': 'minecraft:block/block', 'textures': {'particle': LOG, 'p': LOG}, 'elements': frame})

for name in ('archimedes_screw_segment', 'bucket_chain_segment'):
    blockstate(name, {'variants': {f'facing={f},upper={u}': {'model': f'{MOD}:block/{name}', 'y': y}
                                   for f, y in FACING_Y.items() for u in ('false', 'true')}})
    item_model(name, f'{MOD}:block/{name}')
blockstate('chain_pump_segment', {'variants': {
    f'facing={f},upper={u}': {'model': f'{MOD}:block/chain_pump_segment_{"upper" if u == "true" else "lower"}', 'y': y}
    for f, y in FACING_Y.items() for u in ('false', 'true')}})
item_model('chain_pump_segment', f'{MOD}:block/chain_pump_segment_item')

# ---------------------------------------------------------------- noria hub (axle along x)
model('noria', {'parent': 'minecraft:block/block', 'textures': {'particle': LOG, 'a': LOG, 'b': DARK},
                'elements': [el([0, 5, 5], [16, 11, 11], '#a'), el([6, 3, 3], [10, 13, 13], '#b')]})
blockstate('noria', {'variants': {'axis=x': {'model': f'{MOD}:block/noria'}, 'axis=z': {'model': f'{MOD}:block/noria', 'y': 90}}})
# the item draws the whole wheel (NoriaItemRenderer), not just the hub
write(os.path.join(A, 'models', 'item', 'noria.json'), {
    'parent': 'minecraft:builtin/entity',
    'textures': {'particle': LOG},
    'display': {
        'gui': {'rotation': [15, -30, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
        'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.5, 0.5, 0.5]},
        'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
        'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.5, 0.5, 0.5]},
        'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.5, 0.5, 0.5]},
        'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.6, 0.6, 0.6]},
        'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.6, 0.6, 0.6]},
        'head': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]}}})

# the invisible stopper a machine puts at the open end of the aqueduct it feeds (no item; only its particle is ever seen)
model('aqueduct_stopper', {'textures': {'particle': 'minecraft:block/water_still'}})
blockstate('aqueduct_stopper', {'variants': {'': {'model': f'{MOD}:block/aqueduct_stopper'}}})

# ---------------------------------------------------------------- cistern
model('cistern', {'parent': 'minecraft:block/block', 'textures': {'particle': BRICK, 's': BRICK},
                  'elements': [el([0, 0, 0], [16, 2, 16], '#s'), el([0, 2, 0], [16, 16, 2], '#s'), el([0, 2, 14], [16, 16, 16], '#s'),
                               el([0, 2, 2], [2, 16, 14], '#s'), el([14, 2, 2], [16, 16, 14], '#s')]})
blockstate('cistern', {'variants': {'': {'model': f'{MOD}:block/cistern'}}})
item_model('cistern', f'{MOD}:block/cistern')

# ---------------------------------------------------------------- loot tables
BLOCKS = ['archimedes_screw', 'archimedes_screw_segment', 'chain_pump', 'chain_pump_segment', 'bucket_chain',
          'bucket_chain_segment', 'noria', 'cistern']
for b in BLOCKS:
    write(os.path.join(D, 'loot_table', 'blocks', b + '.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{b}'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

# ---------------------------------------------------------------- tags
WOODEN = ['archimedes_screw', 'archimedes_screw_segment', 'chain_pump', 'chain_pump_segment', 'bucket_chain',
          'bucket_chain_segment', 'noria']
STONEY = ['cistern']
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


# TFC. The cistern and the noria: bronze age, no Create needed. (Aqueducts themselves are TFC's own.)
shaped('tfc', TFC, 'cistern', ['B B', 'BMB', 'BBB'], {'B': 'aqueduct_bricks', 'M': 'mortar'})
shaped('tfc', TFC, 'noria', ['PLP', 'LAL', 'PLP'], {'P': 'noria_pots', 'L': 'lumber', 'A': 'axles'})
# Screw and chain pump: wood and bronze. Bucket chain: wrought iron chain and wooden buckets.
shaped('tfc', TFC, 'archimedes_screw', ['LSL', 'LAL'], {'L': 'lumber', 'S': 'bronze_sheets', 'A': 'axles'})
shaped('tfc', TFC, 'archimedes_screw_segment', ['L', 'S', 'L'], {'L': 'lumber', 'S': 'bronze_sheets'}, 2)
shaped('tfc', TFC, 'chain_pump', ['LRL', 'SAS'], {'L': 'lumber', 'R': 'ropes', 'S': 'bronze_sheets', 'A': 'axles'})
shaped('tfc', TFC, 'chain_pump_segment', ['L L', 'LRL'], {'L': 'lumber', 'R': 'ropes'}, 4)
shaped('tfc', TFC, 'bucket_chain', ['CAC', 'LBL'], {'C': 'lifter_chains', 'A': 'axles', 'L': 'lumber', 'B': 'lifter_buckets'})
shaped('tfc', TFC, 'bucket_chain_segment', ['C', 'B', 'C'], {'C': 'lifter_chains', 'B': 'lifter_buckets'}, 2)

# Without TFC
shaped('vanilla', NO_TFC, 'cistern', ['S S', 'S S', 'SSS'], {'S': 'minecraft:stone_bricks'})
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
write(os.path.join(D, 'aquaeductus', 'cistern.json'), {'capacity': 8000})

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
    'block.createaquaeductus.aqueduct_stopper': 'Aqueduct Stopper',
    'block.createaquaeductus.cistern': 'Cistern',
    'createaquaeductus.status.working': 'Lifting water',
    'createaquaeductus.status.no_rotation': 'Needs rotation',
    'createaquaeductus.status.no_body': 'No sections below the head',
    'createaquaeductus.status.too_tall': 'Too tall for one stage',
    'createaquaeductus.status.no_water': 'The bottom end is not in water',
    'createaquaeductus.status.no_outlet': 'Nothing in front to pour into (an aqueduct, a tank or a pipe)',
    'createaquaeductus.status.outlet_full': 'Waiting: the tank in front is full',
    'createaquaeductus.status.overstressed': 'Overstressed',
    'createaquaeductus.status.backwards': 'Turning backwards: reverse the rotation',
    'createaquaeductus.noria.turning': 'Turning in the current',
    'createaquaeductus.noria.no_current': 'Needs moving water 3 blocks below the hub',
    'createaquaeductus.noria.blocked': 'The wheel is blocked',
    'createaquaeductus.noria.no_outlet': 'No aqueduct or tank beside the top of the wheel',
    'createaquaeductus.goggles.lift': 'Lift: %s blocks',
    'createaquaeductus.goggles.flow': 'Flow: %s mB/s',
    'createaquaeductus.tooltip.lifter': 'Hold a section and right-click the head to extend the body downwards.',
}
write(os.path.join(A, 'lang', 'en_us.json'), LANG)
print('resources generated')

# ================================================================ De Aquaeductu (Patchouli guide book)
# Names and paths that differ between the 1.21.1 and 1.20.1 branches
V = {'recipe_dir': 'recipe', 'adv_dir': 'advancement', 'tag_items': 'item',
     'book_result': {'id': 'patchouli:guide_book'},
     'icon': lambda i: {'id': i}}
BOOK = 'de_aquaeductu'
PB = os.path.join(A, 'patchouli_books', BOOK, 'en_us')
write(os.path.join(A, 'models', 'item', BOOK + '.json'),
      {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{BOOK}'}})

# Any machine or aqueduct piece crafts the book and stays in the grid
CATALYSTS = ['archimedes_screw', 'archimedes_screw_segment', 'chain_pump', 'chain_pump_segment', 'bucket_chain',
             'bucket_chain_segment', 'noria', 'cistern']
write(os.path.join(D, 'tags', V['tag_items'], 'guide_catalysts.json'), {'values': [f'{MOD}:{c}' for c in CATALYSTS]})
write(os.path.join(D, V['recipe_dir'], BOOK + '.json'), {
    'type': f'{MOD}:crafting_shapeless_keep_catalyst', 'category': 'misc',
    'ingredients': [{'item': 'minecraft:book'}, {'tag': f'{MOD}:guide_catalysts'}],
    'catalyst': {'tag': f'{MOD}:guide_catalysts'},
    'result': V['book_result'],
    # the result is built by PatchouliAPI.get().getBookStack(book)
    'book': f'{MOD}:{BOOK}'})
write(os.path.join(D, 'patchouli_books', BOOK, 'book.json'), {
    'name': 'De Aquaeductu',
    'subtitle': 'On lifting and carrying water',
    'landing_text': 'Frontinus, water commissioner of Rome, wrote a book on its aqueducts. This one is for a smaller '
                    'province: how to lift river water and carry it where you need it.',
    # The book is generated (it needs its item for its title) but Patchouli never hands it out: it is only crafted.
    'use_resource_pack': True, 'dont_generate_book': False, 'show_progress': True,
    # an original icon (tools/bookicon.py), Patchouli's red cover, and terracotta and water-blue colours
    'model': f'{MOD}:{BOOK}', 'book_texture': 'patchouli:textures/gui/book_red.png',
    'nameplate_color': 'b5532a', 'header_color': '5a2a14', 'link_color': '2f6f8f', 'link_hover_color': '3f8fd0',
    'progress_bar_color': '3f8fd0', 'progress_bar_background': '3a2418', 'macros': {'$(item)': '$(#2f6f8f)'},
    'show_toasts': True,
    'creative_tab': f'{MOD}:main', 'version': 1})

# Milestones: advancements fired by the machines (criterion createaquaeductus:waterworks). Some entries unlock with them.
MILESTONES = {
    'noria_turning': ('noria', 'Turned by the River', 'Watch a noria turn in a river current'),
    'water_lifted': ('archimedes_screw', 'Water Raised', 'Lift water with a Create-powered lifter'),
    'aqueduct_fed': ('cistern', 'Aqua Ducta', 'Fill an aqueduct with a running machine'),
    'staged_lift': ('cistern', 'In Stages', 'Feed a lifter from a cistern'),
    'lifted_high': ('bucket_chain', 'Higher Still', 'Lift water 10 blocks or more with one machine'),
}
write(os.path.join(D, V['adv_dir'], 'root.json'), {
    'display': {'icon': V['icon'](f'{MOD}:archimedes_screw'), 'title': {'translate': 'advancements.createaquaeductus.root.title'},
                'description': {'translate': 'advancements.createaquaeductus.root.description'},
                'background': 'minecraft:textures/block/stone_bricks.png', 'show_toast': False, 'announce_to_chat': False},
    'criteria': {'piece': {'trigger': 'minecraft:inventory_changed',
                           'conditions': {'items': [{'items': f'#{MOD}:guide_catalysts'}] if V['adv_dir'] == 'advancement'
                                          else [{'tag': f'{MOD}:guide_catalysts'}]}}}})
LANG['advancements.createaquaeductus.root.title'] = 'Aquaeductus'
LANG['advancements.createaquaeductus.root.description'] = 'Get a water lifter or a cistern'
for e, (icon, title, desc) in MILESTONES.items():
    LANG[f'advancements.createaquaeductus.{e}.title'] = title
    LANG[f'advancements.createaquaeductus.{e}.description'] = desc
    write(os.path.join(D, V['adv_dir'], e + '.json'), {
        'parent': f'{MOD}:root',
        'display': {'icon': V['icon'](f'{MOD}:{icon}'),
                    'title': {'translate': f'advancements.createaquaeductus.{e}.title'},
                    'description': {'translate': f'advancements.createaquaeductus.{e}.description'},
                    'show_toast': True, 'announce_to_chat': False},
        'criteria': {'event': {'trigger': f'{MOD}:waterworks', 'conditions': {'event': e}}}})


def recipe_pages(*blocks):
    """Crafting pages: the TFC recipes when TerraFirmaCraft is loaded, the vanilla ones otherwise."""
    pages = []
    for folder, flag in (('tfc', 'mod:tfc'), ('vanilla', '!mod:tfc')):
        for k in range(0, len(blocks), 2):
            page = {'type': 'patchouli:crafting', 'recipe': f'{MOD}:{folder}/{blocks[k]}', 'flag': flag}
            if k + 1 < len(blocks):
                page['recipe2'] = f'{MOD}:{folder}/{blocks[k + 1]}'
            pages.append(page)
    return pages


CATEGORIES = [
    ('basics', 'Getting Started', 'How water gets uphill.', f'{MOD}:archimedes_screw'),
    ('lifting', 'Lifting Water', 'Screws, chains and wheels that raise water out of a river.', f'{MOD}:archimedes_screw'),
    ('aqueduct', 'Carrying Water', 'Aqueducts, cisterns and pipes that take the water on.', f'{MOD}:cistern'),
    ('water', 'Water and the Land', 'River water, salt water, and what the machines need.', 'minecraft:water_bucket'),
]
# (category, id, name, icon, advancement or None, paragraphs, recipe blocks)
ENTRIES = [
    ('basics', 'introduction', 'De Aquaeductu', 'minecraft:book', None, [
        'This book explains how to lift water out of a river with screws, chains and wheels, and how to send it on to '
        'where you need it. None of it needs you to pick up water with a bucket.',
        'You can make a new copy at any time: a book and any machine or cistern from this mod. The piece stays in the '
        'crafting grid.'], []),
    ('basics', 'getting_started', 'Getting Started', f'{MOD}:archimedes_screw', None, [
        'Water only flows downhill. To bring it up to a field or a house on a hill, you need a lifter at the river and '
        'something at the top of the lifter to carry the water on.',
        'With TerraFirmaCraft, that is an $(l)aqueduct$(): every lifter pours down a chute out of its head into the '
        'block in front and one down, so start the line there and run it to where you want water. While the machine runs it keeps the whole line full, and the water spills out of the '
        'far end.',
        'Without it, pour into a $(l)Cistern$(), a Create fluid tank, or Create pipes. Without Create power yet? A '
        '$(l)Noria$() turns in the river current by itself.'], []),
    ('lifting', 'archimedes_screw', 'Archimedes Screw', f'{MOD}:archimedes_screw', None, [
        'A wooden screw in a sloped trough. Each turn traps a pocket of water between its flights and carries it one '
        'step up the slope. It rises one block for every block back, up to 6 blocks.',
        'Place the head facing the way the water should go: it pours down its chute into the block in front and one '
        'down, where the aqueduct or tank goes. Then hold screw sections and '
        'right-click the head: each click adds a section at the bottom end, until it reaches the water.',
        'Turn it with a shaft into either side of the head: a pair of bevel gears inside turns the screw. It needs 1 '
        'stress unit per RPM for each block it lifts, and moves 2 mB per tick for each RPM.'],
     ['archimedes_screw', 'archimedes_screw_segment']),
    ('lifting', 'chain_pump', 'Chain Pump', f'{MOD}:chain_pump', None, [
        'The square-pallet chain pump of Chinese farmers, the dragon backbone. Wooden paddles between two endless chains '
        'climb a long sloping trough, each pushing water up in front of it, and come back down above it.',
        'The trough rises one block for every two blocks back, up to 8 blocks. Build it the same way as the screw, by '
        'right-clicking the head with trough sections.',
        'Shafts go into the sides of the head, where the chain wheel turns. It only lifts when the paddles climb the '
        'trough: if Engineer\'s Goggles say it is turning backwards, reverse the rotation. It moves 1.25 mB per tick for '
        'each RPM.'], ['chain_pump', 'chain_pump_segment']),
    ('lifting', 'noria', 'Noria', f'{MOD}:noria', None, [
        'A great wheel turned by the river itself, with bamboo tubes lashed to its rim at a slant. It needs no Create '
        'power at all.',
        'Place the hub 3 blocks above moving water, such as a river. The current pushes the bottom of the wheel '
        'downstream. The wheel is 7 blocks across and its disc must be free of solid blocks. Still water will not turn it.',
        'Each tube fills as it sweeps through the river, climbs mouth up, and dumps sideways at the top into a funnel. The '
        'funnel stands on an aqueduct or tank beside the wheel, one block below its top (2 blocks above the hub), on '
        'either side along the axle. It lifts water 5 blocks.'], ['noria']),
    ('lifting', 'intake', 'The Intake', 'minecraft:water_bucket', None, [
        'The bottom of a lifter must sit in or just above water, with at least 2 water blocks around it. A river or a '
        'pond is never used up.',
        'Wear Engineer\'s Goggles to see what a machine is doing, and why it stopped.'], []),
    ('lifting', 'bucket_chain', 'Bucket Chain', f'{MOD}:bucket_chain', f'{MOD}:water_lifted', [
        'A chain of buckets running over a drum, as the Romans used in wells and mines. It lifts straight up, up to 16 '
        'blocks, the highest of all, but it is the slowest.',
        'Stand the shaft blocks in a column under the head. Shafts go into the sides of the head. The buckets hang between '
        'two chains; they rise at the back and tip forward over the top onto the chute, which pours into the block in '
        'front and one down. Turned the other way it lifts nothing. It moves 0.5 mB per tick for each RPM, and needs 1.5 '
        'stress units per RPM for each block.'], ['bucket_chain', 'bucket_chain_segment']),
    ('lifting', 'stages', 'Lifting in Stages', f'{MOD}:cistern', f'{MOD}:water_lifted', [
        'One lifter not high enough? Let it pour into a $(l)Cistern$(), and stand the bottom of the next lifter beside '
        'that cistern. It will draw from the cistern instead of the river.',
        'Each stage needs its own power. A tall hill may take a screw, then a bucket chain, then another.'], []),
    ('aqueduct', 'aqueducts', 'Aqueducts', 'minecraft:water_bucket', None, [
        'TerraFirmaCraft\'s stone aqueducts carry water along their whole length from a source at one open end, and '
        'pour it out of the other. A working lifter or noria is that source.',
        'Put the first aqueduct in front of the head of a lifter and one block down, under the end of its chute, or beside a '
        'noria one block below the top of its wheel, and lead the line away from it. While the machine runs, the line stays full and its far end spills water: into a pond, a ditch in a field '
        'or a barrel. Water near the line keeps farmland moist.',
        'When the machine stops, the line drains.'], []),
    ('aqueduct', 'cisterns', 'Cisterns', f'{MOD}:cistern', None, [
        'A stone basin that holds 8 buckets. Use it between two lifters, or at the end of a line. Create pipes can draw '
        'from it, and a comparator reads how full it is.'], ['cistern']),
    ('water', 'kinds_of_water', 'Kinds of Water', 'minecraft:water_bucket', None, [
        'River water and flowing water are collected as plain fresh water. Salt water stays salt water, and hot spring '
        'water stays spring water.',
        'Each cistern and lifter holds one kind of water at a time, so salt water never spoils a line of fresh water.'], []),
    ('water', 'pack_makers', 'For Pack Makers', 'minecraft:writable_book', f'{MOD}:aqueduct_fed', [
        'Every number in this book can be changed by datapack or KubeJS: lift heights, flow, stress, and the size of '
        'cisterns. Recipes use item tags for their ingredients.',
        'See the mod\'s README for the file names and fields.'], []),
]

for n, (cid, name, desc, icon) in enumerate(CATEGORIES):
    write(os.path.join(PB, 'categories', cid + '.json'), {'name': name, 'description': desc, 'icon': icon, 'sortnum': n})
for n, (cat, eid, name, icon, adv, paras, blocks) in enumerate(ENTRIES):
    first = paras[0]
    if icon.startswith(MOD + ':'):
        pages = [{'type': 'patchouli:spotlight', 'item': icon, 'text': first}]
    else:
        pages = [{'type': 'patchouli:text', 'text': first}]
    for para in paras[1:]:
        pages.append({'type': 'patchouli:text', 'text': para})
    pages += recipe_pages(*blocks)
    entry = {'name': name, 'icon': icon, 'category': f'{MOD}:{cat}', 'sortnum': n, 'pages': pages}
    if adv:
        entry['advancement'] = adv
    if eid == 'introduction':
        entry['priority'] = True
    write(os.path.join(PB, 'entries', cat, eid + '.json'), entry)

# ================================================================ Ponder scene text
# Ponder looks its text up in the lang file: <mod>.ponder.<scene>.header for the title, then text_1, text_2, ... in the
# order the scene shows them. Read them straight from the scene code so there is one copy of each sentence.
PONDER_JAVA = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'java', 'dev', 'travelboy',
                           MOD, 'ponder', 'AqPonderScenes.java')
with open(PONDER_JAVA, encoding='utf-8') as f:
    _src = f.read()
for _chunk in _src.split('scene.title(')[1:]:
    _m = re.match(r'"([a-z_]+)", "([^"]+)"\)', _chunk)
    _scene = _m.group(1)
    LANG[f'{MOD}.ponder.{_scene}.header'] = _m.group(2)
    for _i, _t in enumerate(re.findall(r'\.text\("([^"]*)"\)', _chunk), 1):
        LANG[f'{MOD}.ponder.{_scene}.text_{_i}'] = _t
LANG[f'{MOD}.ponder.tag.aqueductus'] = 'Aquaeductus'
LANG[f'{MOD}.ponder.tag.aqueductus.description'] = 'Ancient ways to lift water and carry it in aqueducts'

for k, v in LANG.items():
    for bad in ('\u2014', '\u2013'):
        assert bad not in v, k
for cat, eid, name, icon, adv, paras, blocks in ENTRIES:
    for t in paras:
        assert '\u2014' not in t and '\u2013' not in t, eid
write(os.path.join(A, 'lang', 'en_us.json'), LANG)
print('book generated')
