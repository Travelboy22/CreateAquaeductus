"""Writes a datapack that builds the Create: Aquaeductus showcase in a superflat world (grass top at y=-61).

Usage:  python -I CreateAquaeductus-showcase-build.py <createaquaeductus/1.21.1 folder> <world folder>
(Give the 1.20.1 folder instead to write the same build for a 1.20.1 world.)
Then in game: /reload and /function createaquaeductus_showcase:build

Needs TerraFirmaCraft and Create loaded (the stations feed TFC aqueducts and use Create creative motors).
The stations come from the mod's own tools/genshowcase.py, turned into commands, laid out west to east along a path at
z = 1..2, with two signs beside each station saying how to build it:
  x =  2  A  Archimedes screw out of a pond into a TFC aqueduct that spills into a basin
  x = 18  B  chain pump into a Create fluid tank
  x = 30  C  bucket chain up out of a stone well into an aqueduct
  x = 42  D  a screw pouring into a cistern; a bucket chain stands in the cistern and lifts it on into an aqueduct
            (a comparator and lamp read how full the cistern is)
  x = 54  E  noria in a flowing stream, pouring through its funnel into an aqueduct
  x = 68  F  screw into an aqueduct line that runs into an Aqueduct Well; a bucket chain in the well lifts it higher
Spawn is on the path at the west end (x = -4), with chests of every machine, section, cistern, well, TFC aqueducts,
Create motors and shafts, goggles, and the guide book De Aquaeductu.
"""
import json
import os
import runpy
import sys

NS = 'createaquaeductus_showcase'
OX, OY, OZ = 0, -62, 0          # where the generator's (0, 0, 0) goes: its dirt plate at y = -62, ground at -61
repo, world = sys.argv[1], sys.argv[2]

# --- run the mod's generator, keeping its blocks instead of saving a structure
sys.path.insert(0, os.path.join(repo, 'tools'))
import genponder  # noqa: E402

captured = {}
genponder.Build.save = lambda self, name, flip=False, out=None: captured.update(b=self)
sys.argv = ['genshowcase.py']
runpy.run_path(os.path.join(repo, 'tools', 'genshowcase.py'), run_name='__main__')
b = captured['b']
W, H, D = b.size
OLD = genponder.MC == '1.20.1'   # 1.20.1: item NBT with Count and tag, a 'functions' folder, pack format 15


def st(s):
    name, props = s
    return name + ('[' + ','.join(f'{k}={v}' for k, v in props) + ']' if props else '')


def snbt(v):
    if isinstance(v, dict):
        return '{' + ','.join(f'{k}:{snbt(x)}' for k, x in v.items()) + '}'
    if isinstance(v, genponder.Byte):
        return f'{int(v)}b'
    if isinstance(v, (list, tuple)):
        return '[' + ','.join(snbt(x) for x in v) + ']'
    if isinstance(v, str):
        return "'" + v.replace('\\', '\\\\').replace("'", "\\'") + "'"
    return str(v)


cmds = ['# Create: Aquaeductus showcase. Clears the area, then builds every station.']
# clear one layer at a time: a single fill may change at most 32768 blocks
cmds += [f'fill {OX - 8} {y} {OZ - 4} {OX + W + 2} {y} {OZ + D + 2} minecraft:air' for y in range(OY, OY + H + 5)]
cmds += [
        f'fill {OX - 8} {OY} {OZ - 4} {OX + W + 2} {OY} {OZ + D + 2} minecraft:dirt',
        f'fill {OX - 8} {OY + 1} {OZ - 4} {OX + W + 2} {OY + 1} {OZ + D + 2} minecraft:grass_block']
fluids, rest = [], []
for pos, s in b.blocks.items():
    x, y, z = pos
    if (y == 0 and s[0] == 'minecraft:dirt') or (y == 1 and s[0] == 'minecraft:grass_block'):
        continue
    (fluids if s[0] == 'minecraft:water' else rest).append((pos, s))
# solid blocks bottom up, then the water, so nothing flows before its banks are in place
for (x, y, z), s in sorted(rest, key=lambda e: (e[0][1], e[0][2], e[0][0])):
    line = f'setblock {OX + x} {OY + y} {OZ + z} {st(s)}'
    if (x, y, z) in b.nbt:
        data = {k: v for k, v in b.nbt[(x, y, z)].items() if k != 'id'}
        line += snbt(data)
    cmds.append(line)
for (x, y, z), s in sorted(fluids, key=lambda e: (e[0][1], e[0][2], e[0][0])):
    cmds.append(f'setblock {OX + x} {OY + y} {OZ + z} {st(s)}')

# --- spawn: a path west of the stations, chests and a lectern with the book
G = OY + 2   # the first air layer above the grass
cmds += [f'fill {OX - 7} {OY + 1} {OZ + 1} {OX - 1} {OY + 1} {OZ + 2} minecraft:dirt_path',
         f'setworldspawn {OX - 4} {G} {OZ + 1}']


def chest(x, z, facing, items):
    if OLD:
        slots = ','.join('{Slot:%db,id:"%s",Count:%db%s}' % (i, it, n, (',tag:' + comp) if comp else '')
                         for i, (it, n, comp) in enumerate(items))
    else:
        slots = ','.join('{Slot:%db,id:"%s",count:%d%s}' % (i, it, n, (',components:' + comp) if comp else '')
                         for i, (it, n, comp) in enumerate(items))
    cmds.append(f'setblock {x} {G} {z} minecraft:chest[facing={facing}]{{Items:[{slots}]}}')


M = 'createaquaeductus'
BOOK = '{"patchouli:book":"createaquaeductus:de_aquaeductu"}'
chest(OX - 6, OZ + 3, 'north', [
    (f'{M}:archimedes_screw', 4, None), (f'{M}:archimedes_screw_segment', 32, None),
    (f'{M}:chain_pump', 4, None), (f'{M}:chain_pump_segment', 32, None),
    (f'{M}:bucket_chain', 4, None), (f'{M}:bucket_chain_segment', 32, None),
    (f'{M}:noria', 4, None), (f'{M}:cistern', 8, None), (f'{M}:aqueduct_well', 8, None),
    ('patchouli:guide_book', 1, BOOK)])
chest(OX - 4, OZ + 3, 'north', [
    ('tfc:rock/aqueduct/granite', 64, None), ('tfc:rock/aqueduct/granite', 64, None),
    ('minecraft:stone_bricks', 64, None), ('minecraft:water_bucket', 1, None), ('minecraft:bucket', 4, None)])
chest(OX - 2, OZ + 3, 'north', [
    ('create:creative_motor', 8, None), ('create:shaft', 64, None), ('create:cogwheel', 16, None),
    ('create:large_cogwheel', 8, None), ('create:goggles', 1, None), ('create:wrench', 1, None),
    ('create:fluid_tank', 8, None), ('create:fluid_pipe', 32, None), ('create:mechanical_pump', 4, None),
    ('minecraft:comparator', 4, None), ('minecraft:redstone_lamp', 4, None)])
book = ('{id:"patchouli:guide_book",Count:1b,tag:' if OLD else '{id:"patchouli:guide_book",count:1,components:') + BOOK + '}'
cmds.append(f'setblock {OX - 4} {G} {OZ - 1} minecraft:lectern[facing=south,has_book=true]{{Book:{book}}}')
cmds.append(f'setblock {OX - 5} {G} {OZ - 1} minecraft:oak_sign[rotation=0]'
            "{front_text:{messages:['\"Welcome!\"','\"Chests: every\"','\"machine and\"','\"what it needs\"']},is_waxed:1b}")

# --- write the datapack
dp = os.path.join(world, 'datapacks', NS)
fn = os.path.join(dp, 'data', NS, 'functions' if OLD else 'function')
os.makedirs(fn, exist_ok=True)
with open(os.path.join(dp, 'pack.mcmeta'), 'w', encoding='utf-8') as f:
    json.dump({'pack': {'pack_format': 15 if OLD else 48, 'description': 'Create: Aquaeductus showcase'}}, f, indent=2)
with open(os.path.join(fn, 'build.mcfunction'), 'w', encoding='utf-8', newline='\n') as f:
    f.write('\n'.join(cmds) + '\n')
print(len(cmds), 'commands written to', os.path.join(fn, 'build.mcfunction'))
