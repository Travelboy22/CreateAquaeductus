"""Generates a showcase structure with every machine of the mod, working, for a creative test world.

Run from the project folder:  python -I tools/genshowcase.py <output folder>
It writes showcase.nbt. Copy it to <world>/generated/createaquaeductus/structures/ and place it on a superflat
world, one block below the grass:
    /place template createaquaeductus:showcase 0 -62 0      (1.21.1 superflat, grass at y = -61)
Layer y = 0 is dirt, layer y = 1 is the ground (grass, a path along the north edge, ponds dug into it).
Create creative motors drive the lifters; the noria turns on its own in a stream.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genponder import (MOD, BRICKS, CHANNEL, CISTERN, OUTLET, SAND, WATER, Build, Byte, List, state, shaft)  # noqa: E402

W, H, D = 76, 10, 24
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


def arch(ox, x, y, z, shape):
    b.set(at(ox, (x, y, z)), state(f'{MOD}:aqueduct_arch', axis='x', shape=shape))


# ---------------------------------------------------------------- the path along the north edge
for x in range(W):
    for z in (1, 2):
        b.set((x, 1, z), PATH)
sign(1, 3, 'Aquaeductus', 'Showcase', 'Hold W over an', 'item to Ponder')

# ---------------------------------------------------------------- A: Archimedes screw into an aqueduct on arches
ox = 2
lifter(ox, 'archimedes_screw', (4, 5, 10), 4)          # bottom end at (4, 1, 14)
pond(ox, 2, 6, 13, 16)
for z in range(11, 17):
    b.set(at(ox, (4, 5, z)), shaft('z'))
motor(ox, (4, 5, 17), 'north')
pillar(ox, 4, 17, 4)
b.set(at(ox, (4, 5, 9)), CHANNEL)                       # in front of the head
pillar(ox, 4, 9, 4)
for x in range(5, 9):
    b.set(at(ox, (x, 5, 9)), CHANNEL)
pillar(ox, 6, 9, 4)
arch(ox, 5, 4, 9, 'single')
arch(ox, 7, 4, 9, 'left')
arch(ox, 8, 4, 9, 'right')
b.set(at(ox, (9, 4, 9)), CHANNEL)                       # one step down
pillar(ox, 9, 9, 3)
b.set(at(ox, (10, 4, 9)), CHANNEL)
pillar(ox, 10, 9, 3)
b.set(at(ox, (11, 4, 9)), CISTERN)
pillar(ox, 11, 9, 3)
b.set(at(ox, (11, 4, 8)), state('comparator', facing='south', mode='compare', powered=False))
pillar(ox, 11, 8, 3)
b.set(at(ox, (11, 4, 7)), state('redstone_lamp', lit=False))
pillar(ox, 11, 7, 3)
sign(ox + 4, 3, 'Archimedes Screw', 'Create rotation', 'lifts pond water', 'to an aqueduct')

# ---------------------------------------------------------------- B: chain pump straight into a Create fluid tank
ox = 18
lifter(ox, 'chain_pump', (4, 3, 10), 5)                # bottom end at (4, 1, 15)
pond(ox, 2, 6, 14, 17)
for x in range(5, 8):
    b.set(at(ox, (x, 3, 10)), shaft('x'))
motor(ox, (8, 3, 10), 'west')
pillar(ox, 8, 10, 2)
b.set(at(ox, (4, 3, 9)), state('create:fluid_tank', bottom=True, top=True, shape='window'))
pillar(ox, 4, 9, 2)
sign(ox + 4, 3, 'Chain Pump', 'Pours straight', 'into a Create', 'fluid tank')

# ---------------------------------------------------------------- C: bucket chain up a well, then steps down to a basin
ox = 30
lifter(ox, 'bucket_chain', (4, 6, 12), 5)              # bottom end at (4, 1, 12)
for x in range(2, 7):
    for z in range(11, 15):
        if x in (2, 6) or z in (11, 14):
            b.set(at(ox, (x, 2, z)), BRICKS)            # the well's rim
pond(ox, 3, 5, 12, 13)
for x in range(5, 8):
    b.set(at(ox, (x, 6, 12)), shaft('x'))
motor(ox, (8, 6, 12), 'west')
pillar(ox, 8, 12, 5)
# a stepped aqueduct: each channel pours over its edge into the next one down, and the outlet fills a basin
b.set(at(ox, (4, 6, 11)), CHANNEL)
pillar(ox, 4, 11, 5)
b.set(at(ox, (4, 5, 10)), CHANNEL)
pillar(ox, 4, 10, 4)
b.set(at(ox, (4, 4, 9)), CHANNEL)
pillar(ox, 4, 9, 3)
b.set(at(ox, (4, 3, 8)), CHANNEL)
pillar(ox, 4, 8, 2)
b.set(at(ox, (4, 2, 7)), OUTLET)
b.set(at(ox, (4, 1, 7)), state('create:basin', facing='down'))
sign(ox + 6, 3, 'Bucket Chain', 'Lifts up a well,', 'steps down to', 'a Create basin')

# ---------------------------------------------------------------- D: two screws in stages, a cistern between them
ox = 42
lifter(ox, 'archimedes_screw', (4, 3, 13), 2)          # first stage, bottom end at (4, 1, 15)
pond(ox, 2, 6, 15, 17)
b.set(at(ox, (4, 3, 12)), CISTERN)
pillar(ox, 4, 12, 2)
lifter(ox, 'archimedes_screw', (4, 5, 9), 2)           # second stage draws from the cistern beside its bottom end
for z in range(14, 18):
    b.set(at(ox, (4, 3, z)), shaft('z'))
motor(ox, (4, 3, 18), 'north')
pillar(ox, 4, 18, 2)
for z in range(10, 18):
    b.set(at(ox, (4, 5, z)), shaft('z'))
motor(ox, (4, 5, 18), 'north')
b.set(at(ox, (4, 4, 18)), BRICKS)
b.set(at(ox, (4, 5, 8)), CHANNEL)
pillar(ox, 4, 8, 4)
b.set(at(ox, (4, 5, 7)), OUTLET)
b.set(at(ox, (4, 4, 7)), state('create:basin', facing='down'))
pillar(ox, 4, 7, 3)
# a comparator reading how full the cistern is
b.set(at(ox, (3, 3, 12)), state('comparator', facing='east', mode='compare', powered=False))
pillar(ox, 3, 12, 2)
b.set(at(ox, (2, 3, 12)), state('redstone_lamp', lit=False))
pillar(ox, 2, 12, 2)
sign(ox + 4, 3, 'Cistern', 'Two screws in', 'stages; a lamp', 'shows the level')

# ---------------------------------------------------------------- E: noria in a stream, an aqueduct and a fountain
ox = 54
for z in range(3, 11):
    for x in (3, 4):
        b.set(at(ox, (x, 0, z)), SAND)
        # two source blocks at the head of the stream; the rest flows, falling one level a block
        b.set(at(ox, (x, 1, z)), state('water', level=z - 3))
b.set(at(ox, (4, 4, 7)), state(f'{MOD}:noria', axis='x'))
# the pots empty into a channel three blocks above the hub, beside the wheel
b.set(at(ox, (5, 7, 7)), CHANNEL)
pillar(ox, 5, 7, 6)
b.set(at(ox, (6, 7, 7)), CHANNEL)
arch(ox, 6, 6, 7, 'single')
b.set(at(ox, (7, 7, 7)), CHANNEL)
pillar(ox, 7, 7, 6)
b.set(at(ox, (8, 7, 7)), CHANNEL)
b.set(at(ox, (9, 7, 7)), CHANNEL)
arch(ox, 8, 6, 7, 'left')
arch(ox, 9, 6, 7, 'right')
b.set(at(ox, (10, 7, 7)), CHANNEL)
pillar(ox, 10, 7, 6)
for i, x in enumerate(range(11, 15)):                  # steps down
    y = 6 - i
    b.set(at(ox, (x, y, 7)), CHANNEL)
    pillar(ox, x, 7, y - 1)
b.set(at(ox, (15, 2, 7)), OUTLET)
b.set(at(ox, (15, 1, 7)), AIR)                           # the fountain basin, dug into the ground
for p in ((16, 6), (16, 7), (16, 8), (15, 6), (15, 8)):
    b.set(at(ox, (p[0], 2, p[1])), state('stone_brick_slab', type='bottom'))
sign(ox + 7, 3, 'Noria', 'Turned by the', 'stream alone', 'Outlet fountain')

# ---------------------------------------------------------------- the ground everywhere else
for x in range(W):
    for z in range(D):
        if (x, 1, z) not in b.blocks:
            b.set((x, 1, z), GRASS)

out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'build', 'showcase')
b.save('showcase', out=out)
print('showcase written to', os.path.abspath(os.path.join(out, 'showcase.nbt')))
