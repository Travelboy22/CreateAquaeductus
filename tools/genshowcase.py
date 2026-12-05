"""Generates a showcase structure with every machine of the mod, working, for a creative test world.

Run from the project folder:  python -I tools/genshowcase.py <output folder>
It writes showcase.nbt. Copy it to <world>/generated/createaquaeductus/structures/ and place it on a superflat
world, one block below the grass:
    /place template createaquaeductus:showcase 0 -62 0      (1.21.1 superflat, grass at y = -61)
Layer y = 0 is dirt, layer y = 1 is the ground (grass, a path along the north edge, ponds dug into it).
Create creative motors drive the lifters; the noria turns on its own in a stream. The lifters and the noria fill
TerraFirmaCraft aqueducts (TFC must be loaded), which spill into basins; the chain pump fills a Create fluid tank.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genponder import (MOD, BRICKS, CISTERN, SAND, WATER, Build, Byte, List, state, shaft)  # noqa: E402

W, H, D = 84, 11, 24
b = Build((W, H, D), plate='dirt')

GRASS = state('grass_block')
PATH = state('dirt_path')
AIR = state('air')


def at(ox, p):
    return (ox + p[0], p[1], p[2])


def pillar(ox, x, z, top, bottom=2):
    b.fill(at(ox, (x, bottom, z)), at(ox, (x, top, z)), BRICKS)


def pond(ox, x0, x1, z0, z1):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            p = at(ox, (x, 1, z))
            if p not in b.blocks:
                b.set(p, WATER)
            b.set(at(ox, (x, 0, z)), SAND)


def motor(ox, p, facing):
    b.set(at(ox, p), state('create:creative_motor', facing=facing))


def lifter(ox, kind, head, sections):
    b.lifter(kind, at(ox, head), 'north', sections, waterlogged_below=1)


def sign(x, z, *lines):
    """A standing oak sign at ground level, its text facing north (towards the path)."""
    pos = (x, 2, z)
    b.set(pos, state('oak_sign', rotation=8))
    msgs = [json.dumps(t) for t in (list(lines) + [''] * 4)[:4]]
    side = {'messages': List(8, msgs), 'color': 'black', 'has_glowing_text': Byte(0)}
    b.nbt[pos] = {'id': 'minecraft:sign', 'front_text': side, 'back_text': dict(side), 'is_waxed': Byte(1)}


# ---------------------------------------------------------------- the path along the north edge
for x in range(W):
    for z in (1, 2):
        b.set((x, 1, z), PATH)
sign(1, 3, 'Aquaeductus', 'Showcase', 'Hold W over an', 'item to Ponder')

def aqueduct_line(ox, cells, along):
    """A TerraFirmaCraft aqueduct line on stone pillars, open along its length. The machine at its start fills it."""
    ns = along in ('north', 'south')
    for (x, y, z) in cells:
        b.set(at(ox, (x, y, z)), state('tfc:rock/aqueduct/granite', north=ns, south=ns, east=not ns, west=not ns,
                                       facing=along, fluid='empty'))
        pillar(ox, x, z, y - 1)


def basin(ox, x0, x1, z0, z1):
    """A pool two deep under the end of an aqueduct: water at the bottom, room above, so what spills in stays in it."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b.set(at(ox, (x, 0, z)), WATER)
            b.set(at(ox, (x, 1, z)), AIR)


# Every lifter pours down a chute out of its head into the block in front and one down, where its aqueduct starts.

# ---------------------------------------------------------------- A: Archimedes screw into a TFC aqueduct
ox = 2
lifter(ox, 'archimedes_screw', (4, 5, 10), 4)          # bottom end at (4, 1, 14)
pond(ox, 2, 6, 13, 16)
for x in range(5, 8):                                    # the shaft comes in from the side, to the bevel gears
    b.set(at(ox, (x, 5, 10)), shaft('x'))
motor(ox, (8, 5, 10), 'west')
pillar(ox, 8, 10, 4)
aqueduct_line(ox, [(4, 4, z) for z in range(9, 5, -1)], 'north')
basin(ox, 3, 5, 4, 5)
sign(ox + 7, 3, 'Archimedes Screw', 'Bevel gears turn', 'it; it fills a', 'TFC aqueduct')

# ---------------------------------------------------------------- B: chain pump into a Create fluid tank
ox = 18
lifter(ox, 'chain_pump', (4, 4, 10), 6)                # bottom end at (4, 1, 16)
pond(ox, 2, 6, 14, 18)                                   # (also under the low section at (4, 2, 14): no ground under its trough)
for x in range(1, 4):
    b.set(at(ox, (x, 4, 10)), shaft('x'))
motor(ox, (0, 4, 10), 'east')
pillar(ox, 0, 10, 3)
b.set(at(ox, (4, 3, 9)), state('create:fluid_tank', bottom=True, top=True, shape='window'))
pillar(ox, 4, 9, 2)
sign(ox + 7, 3, 'Chain Pump', 'Paddles climb', 'the trough into', 'a Create tank')

# ---------------------------------------------------------------- C: bucket chain up a well into an aqueduct
ox = 30
lifter(ox, 'bucket_chain', (4, 6, 12), 5)              # bottom end at (4, 1, 12)
for x in range(2, 7):
    for z in range(11, 15):
        if x in (2, 6) or z in (11, 14):
            b.set(at(ox, (x, 2, z)), BRICKS)            # the well's rim
pond(ox, 3, 5, 12, 13)
for x in range(5, 8):
    b.set(at(ox, (x, 6, 12)), shaft('x'))
motor(ox, (8, 6, 12), 'west')                           # turning so the buckets rise at the back
pillar(ox, 8, 12, 5)
aqueduct_line(ox, [(4, 5, z) for z in range(11, 7, -1)], 'north')
basin(ox, 3, 5, 6, 7)
sign(ox + 7, 3, 'Bucket Chain', 'Buckets tip over', 'onto the chute,', 'into an aqueduct')

# ---------------------------------------------------------------- D: screw into a cistern, a bucket chain on from it
ox = 42
lifter(ox, 'archimedes_screw', (4, 3, 13), 2)          # bottom end at (4, 1, 15)
pond(ox, 2, 6, 14, 17)
# a bucket chain stands right in front of this head: its chute stops at the head's face
b.set(at(ox, (4, 3, 13)), state(f'{MOD}:archimedes_screw', facing='north', short_chute=True))                                   # (reaching under the screw's slant: no ground in its way)
b.set(at(ox, (4, 2, 12)), CISTERN)                       # under the screw's chute; also the bucket chain's bottom section
lifter(ox, 'bucket_chain', (4, 6, 12), 3)              # (4, 5..3, 12), then the cistern
b.set(at(ox, (4, 3, 12)), state(f'{MOD}:bucket_chain_segment', facing='north', chute='south'))  # the screw's chute meets it
for x in range(5, 8):
    b.set(at(ox, (x, 3, 13)), shaft('x'))
    b.set(at(ox, (x, 6, 12)), shaft('x'))
motor(ox, (8, 3, 13), 'west')
pillar(ox, 8, 13, 2)
motor(ox, (8, 6, 12), 'west')
pillar(ox, 8, 12, 5)
aqueduct_line(ox, [(4, 5, z) for z in range(11, 7, -1)], 'north')
basin(ox, 3, 5, 6, 7)
# a comparator reading how full the cistern is
b.set(at(ox, (3, 2, 12)), state('comparator', facing='east', mode='compare', powered=False))
b.set(at(ox, (2, 2, 12)), state('redstone_lamp', lit=False))
sign(ox + 7, 3, 'Cistern', 'A bucket chain', 'stands in it and', 'lifts it higher')

# ---------------------------------------------------------------- F: screw into an aqueduct, a well, a bucket chain on
ox = 68
lifter(ox, 'archimedes_screw', (4, 5, 10), 4)          # bottom end at (4, 1, 14)
pond(ox, 2, 6, 13, 16)
for x in range(5, 8):
    b.set(at(ox, (x, 5, 10)), shaft('x'))
motor(ox, (8, 5, 10), 'west')
pillar(ox, 8, 10, 4)
aqueduct_line(ox, [(4, 4, 9), (4, 4, 8)], 'north')
b.set(at(ox, (4, 4, 7)), state(f'{MOD}:aqueduct_well', axis='z', fed=False))
pillar(ox, 4, 7, 3)
b.set(at(ox, (4, 8, 7)), state(f'{MOD}:bucket_chain', facing='east'))
for y in (5, 6, 7):
    b.set(at(ox, (4, y, 7)), state(f'{MOD}:bucket_chain_segment', facing='east'))
b.set(at(ox, (4, 8, 8)), shaft('z'))                     # (this side turns it so the buckets rise at the back)
motor(ox, (4, 8, 9), 'north')
aqueduct_line(ox, [(x, 7, 7) for x in range(5, 8)], 'east')
basin(ox, 8, 10, 6, 8)
sign(ox + 1, 3, 'Aqueduct Well', 'A line runs in;', 'a bucket chain', 'lifts it higher')

# ---------------------------------------------------------------- E: noria in a stream, into an aqueduct
ox = 54
for z in range(3, 11):
    for x in (3, 4):
        b.set(at(ox, (x, 0, z)), SAND)
        # two source blocks at the head of the stream; the rest flows, falling one level a block
        b.set(at(ox, (x, 1, z)), state('water', level=z - 3))
b.set(at(ox, (4, 4, 7)), state(f'{MOD}:noria', axis='x'))
# the tubes pour into a funnel standing on an aqueduct beside the wheel, one block below its top
aqueduct_line(ox, [(x, 6, 7) for x in range(5, 8)], 'east')
basin(ox, 8, 10, 6, 8)
sign(ox + 7, 3, 'Noria', 'The stream turns', 'it; tubes dump', 'into a funnel')

# ---------------------------------------------------------------- how to build each one (two signs beside each name)
HOW = {
    9: (['Build: place', 'the head, then', 'right-click it', 'with sections'],
        ['Shaft into a', 'side. Aqueduct', 'goes in front,', 'one block down']),
    25: (['Build: place', 'the head, then', 'right-click it', 'with troughs'],
         ['Shaft into a', 'side; paddles', 'must climb. Tank', 'in front, 1 down']),
    37: (['Build: place', 'the head, then', 'right-click it', 'with shafts'],
         ['Shaft into a', 'side; buckets', 'rise at the back', 'Aqueduct 1 down']),
    49: (['Screw pours into', 'the cistern;', 'build a bucket', 'chain down into'],
         ['it from above:', 'the cistern is', 'its bottom', 'section']),
    61: (['Hub 3 blocks', 'above moving', 'water, facing', 'across stream'],
         ['Aqueduct beside', 'the wheel, two', 'above the hub', '']),
    69: (['Aqueduct line', 'runs into the', "well's open end", ''],
         ['Build a bucket', 'chain down into', 'the well', '']),
}
# (facing the signs from the path you look south, so east is on your left: the signs run west from each name)
for x, (first, second) in HOW.items():
    sign(x - 1, 3, *first)
    sign(x - 2, 3, *second)
sign(0, 3, "Each station's", 'signs tell you', 'how to build it', '')

# ---------------------------------------------------------------- the ground everywhere else
for x in range(W):
    for z in range(D):
        if (x, 1, z) not in b.blocks:
            b.set((x, 1, z), GRASS)

out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'build', 'showcase')
b.save('showcase', out=out)
print('showcase written to', os.path.abspath(os.path.join(out, 'showcase.nbt')))
