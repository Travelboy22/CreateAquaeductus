"""Generates the mod's JSON resources (blockstates, models, loot tables, tags, recipes, lang, guide book).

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
# Each head is an open timber frame: four corner posts with dark caps, a square of beams round the top with knee braces
# at the front and back, sills along the bottom of the sides, and on each side a bearing cradle round the drive shaft
# (two beams with cheek blocks between them, leaving the shaft's square opening). No floor and no roof: the gears, the
# chain wheel or the drum and its buckets turn inside. A chute leads out of the front, down to the block in front and
# one down; the bucket chain's chute rests on a crossbeam between its front posts.
BEARING = 'minecraft:block/stripped_dark_oak_log'


def knee(x0, x1, y0, y1, z0, z1, angle):
    return el([x0, y0, z0], [x1, y1, z1], '#post', {'origin': [(x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2], 'axis': 'z', 'angle': angle})


def short(chute):
    """The same chute stopping at the head's front face (for a head with a bucket chain right in front of it)."""
    # The floor stops at the face; the walls reach one pixel further, up against the bucket chain's frame, and the water
    # drops through that gap onto the cistern's rim.
    out = []
    for e in chute:
        e = json.loads(json.dumps(e))
        if e['from'][2] < 0:
            stop = -1 if e['to'][1] - e['from'][1] > 1 else 0
            cut = stop - e['from'][2]
            e['from'][2] = stop
            for f in e['faces'].values():
                if 'uv' in f:
                    f['uv'] = [f['uv'][0], f['uv'][1], f['uv'][2], max(f['uv'][1] + 1, f['uv'][3] - cut)]
        out.append(e)
    return out


def timber_head(name, chute):
    els = []
    for x in (1, 13):
        for z in (1, 13):
            # the post stops under its cap, so no two faces lie in the same plane (no flickering)
            els.append(el([x, 0, z], [x + 2, 14, z + 2], '#post'))
            els.append(el([x - 0.5, 14, z - 0.5], [x + 2.5, 16, z + 2.5], '#cap'))
    # top beams
    els += [el([3, 13, 1], [13, 15, 3], '#frame'), el([3, 13, 13], [13, 15, 15], '#frame'),
            el([1, 13, 3], [3, 15, 13], '#frame'), el([13, 13, 3], [15, 15, 13], '#frame')]
    # knee braces under the top beams, front and back
    for z0 in (1.25, 13.25):
        els += [knee(3, 7, 11, 12.5, z0, z0 + 1.5, 45), knee(9, 13, 11, 12.5, z0, z0 + 1.5, -45)]
    # sills along the bottom of the sides
    els += [el([1, 0, 3], [3, 2, 13], '#frame'), el([13, 0, 3], [15, 2, 13], '#frame')]
    # bearing cradles round the shaft on both sides
    for x0, x1 in ((0.5, 3), (13, 15.5)):
        els += [el([x0, 4, 3], [x1, 6, 13], '#bearing'), el([x0, 10, 3], [x1, 12, 13], '#bearing'),
                el([x0, 6, 4.5], [x1, 10, 6], '#bearing'), el([x0, 6, 10], [x1, 10, 11.5], '#bearing')]
    for suffix, c in (('', chute), ('_short', short(chute))):
        model(name + suffix, {'parent': 'minecraft:block/block',
                              'textures': {'particle': WOOD, 'frame': WOOD, 'post': LOG, 'cap': BEARING, 'bearing': BEARING, 'spout': WOOD},
                              'elements': els + c})


def spout(a, b, uv):
    return el(a, b, '#spout', uv=uv)


# the screw and the chain pump: a chute along the floor, from under the screw's top end (or the chain wheel) out
# through the front; walls only in front, where nothing turns
FLOOR_CHUTE = [spout([5, 0, -6], [11, 1, 8], [0, 0, 6, 14]), spout([4, 0, -6], [5, 3, 2], [0, 0, 8, 3]),
               spout([11, 0, -6], [12, 3, 2], [0, 0, 8, 3]),
               # front sills between the posts and the chute walls, touching both but sharing no face with either
               el([3, 0, 1], [4, 2, 3], '#frame'), el([12, 0, 1], [13, 2, 3], '#frame')]
# The screw's head also holds the top of its trough, on the screw's axis through the middle of the head, from just
# below the chute down to where the first section's trough begins (0.707 blocks along the axis): the same pieces and
# shading as the sections', so the two meet without a seam. (Defined with the sections' trough_piece, below.)
SCREW_HEAD_TROUGH = []
timber_head('archimedes_screw', FLOOR_CHUTE)
timber_head('chain_pump', FLOOR_CHUTE)
# the bucket chain: a chute at mid height in front of the buckets, which tip forward onto it over the drum; it rests on
# a crossbeam between the front posts
timber_head('bucket_chain', [spout([5, 6, -6], [11, 7, 1], [0, 0, 6, 7]), spout([4, 6, -6], [5, 9, 1], [0, 0, 7, 3]),
                             spout([11, 6, -6], [12, 9, 1], [0, 0, 7, 3]), el([3, 4, 0], [13, 6, 2], '#bearing')])
for name in ('archimedes_screw', 'chain_pump', 'bucket_chain'):
    blockstate(name, {'variants': {f'facing={f},short_chute={sc}': {'model': f'{MOD}:block/{name}' + ('_short' if sc == 'true' else ''), 'y': y}
                                   for f, y in FACING_Y.items() for sc in ('false', 'true')}})
    item_model(name, f'{MOD}:block/{name}')

# ---------------------------------------------------------------- segments
# Archimedes screw: an open wooden trough tilted 45 degrees, rising to the north (the head's side)
rot45 = {'origin': [8, 8, 8], 'axis': 'x', 'angle': 45}
# (no end faces: neighbouring sections overlap there, and a 45-degree end face shows a stretched texture)
SIDES = ['up', 'down', 'east', 'west']
# explicit UVs: automatic ones would reach past the block and sample the neighbouring atlas textures
# low walls (3 pixels over the floor), so the pockets of water riding up the screw show over them from the side
# Each section's length along the slope is 22.6 pixels (a block's diagonal), so the trough is made of two halves of 11.3
# with UVs at true scale: the planks are not stretched, and they repeat the same way in every section.
def trough_piece(z0, z1):
    L = z1 - z0
    def faces(w, h):
        # up/down: w wide across, L long; east/west: L long, h high
        return {'up': {'texture': '#t', 'uv': [0, 0, w, L]}, 'down': {'texture': '#t', 'uv': [0, 0, w, L]},
                'east': {'texture': '#t', 'uv': [0, 0, L, h]}, 'west': {'texture': '#t', 'uv': [0, 0, L, h]}}
    out = []
    # floor at the bottom of the block (between the walls), walls at its very sides: the flights (radius 6.9 pixels) turn
    # clear inside them
    for frm, to in (([1, 0, z0], [15, 1, z1]), ([0, 0, z0], [1, 5, z1]), ([15, 0, z0], [16, 5, z1])):
        out.append({'from': frm, 'to': to, 'rotation': rot45, 'faces': faces(to[0] - frm[0], to[1] - frm[1])})
    return out


screw = trough_piece(-3.3137, 8) + trough_piece(8, 19.3137)
# the head's piece: along the same axis, from 0.32 to 0.707 blocks behind the head's middle
SCREW_HEAD_TROUGH = trough_piece(8 + 0.32 * 16, 8 + 0.70711 * 16)
# its upper end is closed: the floor and walls get end faces, and a board stands across the end, below the lip the water
# spills over onto the chute
for e in SCREW_HEAD_TROUGH:
    h = e['to'][1] - e['from'][1]
    e['faces']['north'] = {'texture': '#t', 'uv': [0, 0, e['to'][0] - e['from'][0], h]}
_z0 = 8 + 0.32 * 16
SCREW_HEAD_TROUGH.append({'from': [1, 0, _z0], 'to': [15, 3, _z0 + 1], 'rotation': rot45,
                          'faces': {f: {'texture': '#t', 'uv': [0, 0, 14 if f in ('north', 'south', 'up', 'down') else 1, 3 if f in ('north', 'south', 'east', 'west') else 1]}
                                    for f in ('north', 'south', 'east', 'west', 'up', 'down')}})
_head = json.load(open(os.path.join(A, 'models', 'block', 'archimedes_screw.json')))
for suffix in ('', '_short'):
    path = os.path.join(A, 'models', 'block', 'archimedes_screw' + suffix + '.json')
    m = json.load(open(path))
    m['textures']['t'] = WOOD
    m['elements'] += SCREW_HEAD_TROUGH
    model('archimedes_screw' + suffix, m)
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
# a loose section (not yet leading up to a chain pump head) shows its own stepped piece of trough
model('chain_pump_segment_loose_lower', {'parent': 'minecraft:block/block', 'textures': {'particle': WOOD, 't': WOOD},
                                         'elements': chain_trough(0)})
model('chain_pump_segment_loose_upper', {'parent': 'minecraft:block/block', 'textures': {'particle': WOOD, 't': WOOD},
                                         'elements': chain_trough(8)})

# Bucket chain: a timber shaft frame
# A timber shaft set like a mine's: corner posts, girts round the top and bottom (thin at the front and back, where the
# buckets pass close by), and a diagonal brace on each side.
frame = [el([x, 0, z], [x + 2, 16, z + 2], '#p') for x in (1, 13) for z in (1, 13)]
frame += [el([1, 14, 3], [3, 16, 13], '#g'), el([13, 14, 3], [15, 16, 13], '#g'),
          el([3, 14, 1], [13, 16, 2], '#g'), el([3, 14, 14], [13, 16, 15], '#g')]
frame += [el([1.5, 7.25, 1.5], [2.5, 8.75, 14.5], '#g', {'origin': [2, 8, 8], 'axis': 'x', 'angle': 45}),
          el([13.5, 7.25, 1.5], [14.5, 8.75, 14.5], '#g', {'origin': [14, 8, 8], 'axis': 'x', 'angle': -45})]
# The bottom girts are separate pieces, so the one on the side where a lifter head's chute points in can be left out
# (blockstate property chute): the chute then meets the frame instead of a beam across its mouth.
GIRTS = {'north': el([3, 0, 1], [13, 2, 2], '#g'), 'south': el([3, 0, 14], [13, 2, 15], '#g'),
         'west': el([1, 0, 3], [3, 2, 13], '#g'), 'east': el([13, 0, 3], [15, 2, 13], '#g')}
TEX = {'particle': LOG, 'p': LOG, 'g': WOOD}
model('bucket_chain_segment', {'parent': 'minecraft:block/block', 'textures': TEX, 'elements': frame})
for side, g in GIRTS.items():
    model(f'bucket_chain_segment_girt_{side}', {'parent': 'minecraft:block/block', 'textures': TEX, 'elements': [g]})
model('bucket_chain_segment_item', {'parent': 'minecraft:block/block', 'textures': TEX, 'elements': frame + list(GIRTS.values())})

blockstate('archimedes_screw_segment', {'variants': {f'facing={f},upper={u}': {'model': f'{MOD}:block/archimedes_screw_segment', 'y': y}
                                                     for f, y in FACING_Y.items() for u in ('false', 'true')}})
item_model('archimedes_screw_segment', f'{MOD}:block/archimedes_screw_segment')
TURN = ['north', 'east', 'south', 'west']
parts = []
for f, y in FACING_Y.items():
    parts.append({'when': {'facing': f}, 'apply': {'model': f'{MOD}:block/bucket_chain_segment', 'y': y}})
    for local in TURN:
        world = TURN[(TURN.index(local) + TURN.index(f)) % 4]
        others = '|'.join(v for v in ('none', 'north', 'east', 'south', 'west') if v != world)
        parts.append({'when': {'facing': f, 'chute': others},
                      'apply': {'model': f'{MOD}:block/bucket_chain_segment_girt_{local}', 'y': y}})
blockstate('bucket_chain_segment', {'multipart': parts})
item_model('bucket_chain_segment', f'{MOD}:block/bucket_chain_segment_item')
blockstate('chain_pump_segment', {'variants': {
    f'facing={f},linked={l},upper={u}': {'model': f'{MOD}:block/chain_pump_segment_' + ('' if l == 'true' else 'loose_')
                                                  + ('upper' if u == 'true' else 'lower'), 'y': y}
    for f, y in FACING_Y.items() for u in ('false', 'true') for l in ('false', 'true')}})
item_model('chain_pump_segment', f'{MOD}:block/chain_pump_segment_item')

# ---------------------------------------------------------------- noria hub (axle along x)
# the hub and the whole wheel are drawn turning by the renderer; the block itself shows nothing (no faces to fight with)
model('noria', {'parent': 'minecraft:block/block', 'textures': {'particle': LOG}, 'elements': []})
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

# ---------------------------------------------------------------- aqueduct well (a bucket chain's bottom in an aqueduct line)
# a deep stone channel open at both ends along its axis (x here), where the aqueducts meet it
model('aqueduct_well', {'parent': 'minecraft:block/block', 'textures': {'particle': BRICK, 's': BRICK, 'f': STONE},
                        'elements': [el([0, 0, 0], [16, 2, 16], '#f'), el([0, 2, 0], [16, 16, 2], '#s'), el([0, 2, 14], [16, 16, 16], '#s'),
                                     el([0, 14, 0], [2, 16, 16], '#s', faces=['up', 'down', 'east', 'west']),
                                     el([14, 14, 0], [16, 16, 16], '#s', faces=['up', 'down', 'east', 'west'])]})
blockstate('aqueduct_well', {'variants': {f'axis={a},fed={f}': ({'model': f'{MOD}:block/aqueduct_well'} if a == 'x' else
                                                                {'model': f'{MOD}:block/aqueduct_well', 'y': 90})
                                          for a in ('x', 'z') for f in ('false', 'true')}})
item_model('aqueduct_well', f'{MOD}:block/aqueduct_well')

# ---------------------------------------------------------------- loot tables
BLOCKS = ['archimedes_screw', 'archimedes_screw_segment', 'chain_pump', 'chain_pump_segment', 'bucket_chain',
          'bucket_chain_segment', 'noria', 'cistern', 'aqueduct_well']
for b in BLOCKS:
    write(os.path.join(D, 'loot_table', 'blocks', b + '.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{b}'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

# ---------------------------------------------------------------- tags
WOODEN = ['archimedes_screw', 'archimedes_screw_segment', 'chain_pump', 'chain_pump_segment', 'bucket_chain',
          'bucket_chain_segment', 'noria']
STONEY = ['cistern', 'aqueduct_well']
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
shaped('tfc', TFC, 'aqueduct_well', ['B B', 'B B', 'BMB'], {'B': 'aqueduct_bricks', 'M': 'mortar'})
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
shaped('vanilla', NO_TFC, 'aqueduct_well', ['S S', 'S S', 'SCS'], {'S': 'minecraft:stone_bricks', 'C': 'minecraft:cobblestone'})
shaped('vanilla', NO_TFC, 'noria', ['PLP', 'LAL', 'PLP'], {'P': 'minecraft:flower_pot', 'L': '#minecraft:planks', 'A': 'create:shaft'})
shaped('vanilla', NO_TFC, 'archimedes_screw', ['LSL', 'LAL'], {'L': '#minecraft:planks', 'S': 'minecraft:copper_ingot', 'A': 'create:shaft'})
shaped('vanilla', NO_TFC, 'archimedes_screw_segment', ['L', 'S', 'L'], {'L': '#minecraft:planks', 'S': 'minecraft:copper_ingot'}, 2)
shaped('vanilla', NO_TFC, 'chain_pump', ['LRL', 'SAS'], {'L': '#minecraft:planks', 'R': 'minecraft:string', 'S': 'minecraft:copper_ingot', 'A': 'create:shaft'})
shaped('vanilla', NO_TFC, 'chain_pump_segment', ['L L', 'LRL'], {'L': '#minecraft:planks', 'R': 'minecraft:string'}, 4)
shaped('vanilla', NO_TFC, 'bucket_chain', ['CAC', 'LBL'], {'C': 'minecraft:chain', 'A': 'create:shaft', 'L': '#minecraft:planks', 'B': 'minecraft:bucket'})
shaped('vanilla', NO_TFC, 'bucket_chain_segment', ['C', 'B', 'C'], {'C': 'minecraft:chain', 'B': 'minecraft:bucket'}, 2)

# Machine values come from the common config (AqConfig). The mod ships no data/createaquaeductus/aquaeductus files:
# a pack adds them only to override single fields per world (see the README).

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
    'block.createaquaeductus.aqueduct_well': 'Aqueduct Well',
    'createaquaeductus.status.working': 'Lifting water',
    'createaquaeductus.status.no_rotation': 'Needs rotation',
    'createaquaeductus.status.no_body': 'No sections below the head',
    'createaquaeductus.status.too_tall': 'Too tall for one stage',
    'createaquaeductus.status.no_water': 'The bottom end is not in water',
    'createaquaeductus.status.no_outlet': 'Nothing in front to pour into (an aqueduct, a tank or a pipe)',
    'createaquaeductus.status.outlet_full': 'Waiting: the tank in front is full',
    'createaquaeductus.status.overstressed': 'Overstressed',
    'createaquaeductus.status.backwards': 'Turning backwards: reverse the rotation',
    'createaquaeductus.status.obstructed': 'Blocked: a solid block stands in the way of the slope',
    'createaquaeductus.noria.turning': 'Turning in the current',
    'createaquaeductus.noria.no_current': 'Needs moving water 3 blocks below the hub',
    'createaquaeductus.noria.blocked': 'The wheel is blocked',
    'createaquaeductus.noria.no_outlet': 'No aqueduct or tank beside the top of the wheel',
    'createaquaeductus.goggles.lift': 'Lift: %s blocks',
    'createaquaeductus.goggles.flow': 'Flow: %s mB/s',
    'createaquaeductus.tooltip.lifter': 'Hold a section and right-click the head to extend the body downwards.',
}
# names on NeoForge's config screen (Mods list, Config); the tooltips there are the comments in the config files
for _k, _v in {
    'machines': 'Machines', 'archimedes_screw': 'Archimedes Screw', 'chain_pump': 'Chain Pump', 'bucket_chain': 'Bucket Chain',
    'noria': 'Noria', 'cistern': 'Cistern', 'rules': 'Rules', 'visuals': 'Visuals',
    'maxLift': 'Max lift (blocks)', 'flowPerRpm': 'Flow per RPM (mB/t)', 'stressPerBlock': 'Stress per block',
    'minWaterBlocks': 'Water blocks needed', 'drainWorldWater': 'Use up world water',
    'flow': 'Flow (mB/t)', 'minCurrentBlocks': 'Current blocks needed', 'rpm': 'Drawn speed (RPM)',
    'capacity': 'Capacity (mB)', 'intakeSourceBlocksOnly': 'Source blocks only',
    'feedTfcAqueducts': 'Feed TFC aqueducts', 'bucketChainFromCisterns': 'Chains use cisterns',
    'bucketChainFromAqueductWells': 'Chains use wells',
    'waterEffects': 'Water effects', 'noriaDrips': 'Noria drips',
}.items():
    LANG[f'createaquaeductus.configuration.{_k}'] = _v
LANG['createaquaeductus.configuration.title'] = 'Create: Aquaeductus'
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
             'bucket_chain_segment', 'noria', 'cistern', 'aqueduct_well']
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


# recipe titles too wide for a book page (the item name runs past the page edge)
SHORT_TITLES = {'archimedes_screw_segment': 'Screw Section'}


def recipe_pages(*blocks):
    """Crafting pages: the TFC recipes when TerraFirmaCraft is loaded, the vanilla ones otherwise. Two recipes share a
    page, except one with a short title: Patchouli only lets the first recipe of a page take a custom title."""
    pages = []
    for folder, flag in (('tfc', 'mod:tfc'), ('vanilla', '!mod:tfc')):
        k = 0
        while k < len(blocks):
            page = {'type': 'patchouli:crafting', 'recipe': f'{MOD}:{folder}/{blocks[k]}', 'flag': flag}
            if blocks[k] in SHORT_TITLES:
                page['title'] = SHORT_TITLES[blocks[k]]
            if k + 1 < len(blocks) and blocks[k + 1] not in SHORT_TITLES:
                page['recipe2'] = f'{MOD}:{folder}/{blocks[k + 1]}'
                k += 1
            k += 1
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
        'stress unit per RPM for each block it lifts, and moves 2 mB per tick for each RPM. The screw slants past the '
        'corners of the blocks beside its slope: keep them clear of anything solid, or it will not turn.'],
     ['archimedes_screw', 'archimedes_screw_segment']),
    ('lifting', 'chain_pump', 'Chain Pump', f'{MOD}:chain_pump', None, [
        'The square-pallet chain pump of Chinese farmers, the dragon backbone. Wooden paddles between two endless chains '
        'climb a long sloping trough, each pushing water up in front of it, and come back down above it.',
        'The trough rises one block for every two blocks back, up to 8 blocks. Build it the same way as the screw, by '
        'right-clicking the head with trough sections. Under each low section, leave the block below free of anything '
        'solid: the trough dips into it.',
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
        'The bottom end of a lifter must sit in or just above water in the world, with at least 2 water blocks around '
        'it: a river, a pond or a well. A river or a pond is never used up. Screws and chain pumps never take water out '
        'of a tank; only a bucket chain can stand in a cistern or an Aqueduct Well (see Lifting in Stages).',
        'Wear Engineer' + "'" + 's Goggles to see what a machine is doing, and why it stopped.'], []),
    ('lifting', 'bucket_chain', 'Bucket Chain', f'{MOD}:bucket_chain', f'{MOD}:water_lifted', [
        'A chain of buckets running over a drum, as the Romans used in wells and mines. It lifts straight up, up to 16 '
        'blocks, the highest of all, but it is the slowest.',
        'Stand the shaft blocks in a column under the head. Shafts go into the sides of the head. The buckets hang between '
        'two chains; they rise at the back and tip forward over the top onto the chute, which pours into the block in '
        'front and one down. Turned the other way it lifts nothing. It moves 0.5 mB per tick for each RPM, and needs 1.5 '
        'stress units per RPM for each block.'], ['bucket_chain', 'bucket_chain_segment']),
    ('lifting', 'stages', 'Lifting in Stages', f'{MOD}:cistern', f'{MOD}:water_lifted', [
        'One lifter not high enough? A bucket chain can take the next stage. Let the first lifter pour into a '
        '$(l)Cistern$(), and build the bucket chain down into it: the cistern is its bottom section, and the buckets '
        'dip into its water.',
        'Or lead an aqueduct line into an $(l)Aqueduct Well$() and build the bucket chain down into that: it scoops up '
        'the water of the line and lifts it into a higher one. Each stage needs its own power.'], []),
    ('aqueduct', 'aqueduct_well', 'Aqueduct Wells', f'{MOD}:aqueduct_well', None, [
        'A deep stone channel piece for the bottom of a bucket chain. Run an aqueduct line into one of its open ends; '
        'while the line is full, the well fills, and a bucket chain standing in it lifts that water on.',
        'The well never lets the line spill into it, and it holds no water of its own.'], ['aqueduct_well']),
    ('aqueduct', 'aqueducts', 'Aqueducts', 'minecraft:water_bucket', None, [
        'TerraFirmaCraft\'s stone aqueducts carry water along their whole length from a source at one open end, and '
        'pour it out of the other. A working lifter or noria is that source.',
        'Put the first aqueduct in front of the head of a lifter and one block down, under the end of its chute, or beside a '
        'noria one block below the top of its wheel, and lead the line away from it. While the machine runs, the line stays full and its far end spills water: into a pond, a ditch in a field '
        'or a barrel. Water near the line keeps farmland moist.',
        'When the machine stops, the line drains.'], []),
    ('aqueduct', 'cisterns', 'Cisterns', f'{MOD}:cistern', None, [
        'A stone basin that holds 8 buckets. Lifters and norias pour into it; a bucket chain built down into it lifts '
        'its water on. A comparator reads how full it is. Create pipes and tanks are Create' + "'" + 's business: the machines pour into a '
        'Create tank but never take water out of one.'], ['cistern']),
    ('water', 'kinds_of_water', 'Kinds of Water', 'minecraft:water_bucket', None, [
        'River water and flowing water are collected as plain fresh water. Salt water stays salt water, and hot spring '
        'water stays spring water.',
        'Each cistern and lifter holds one kind of water at a time, so salt water never spoils a line of fresh water.'], []),
    ('water', 'pack_makers', 'For Pack Makers', 'minecraft:writable_book', f'{MOD}:aqueduct_fed', [
        'The numbers in this book are the defaults. Lift heights, flow, stress, the size of cisterns and a few rules '
        'are in the config file createaquaeductus-common.toml, and a datapack can change them for one world.',
        'Recipes use item tags for their ingredients. With KubeJS, scripts can also change or stop the water a machine '
        'lifts, and react when a machine starts or stops. See the mod' + "'" + 's README for every option.'], []),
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
