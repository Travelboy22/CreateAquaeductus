"""Generates the Ponder scene structures (assets/createaquaeductus/ponder/*.nbt).

Run from the project folder:  python -I tools/genponder.py
Each scene is a small build on a square base plate (layer y = 0). The scene code in
src/main/java/.../ponder/AqPonderScenes.java shows these blocks step by step, so the positions here and there match.
"""
import gzip
import io
import os
import re
import struct

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, '..')
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'createaquaeductus', 'ponder')
MOD = 'createaquaeductus'

with open(os.path.join(ROOT, 'gradle.properties'), encoding='utf-8') as f:
    MC = re.search(r'^minecraft_version=(\S+)', f.read(), re.M).group(1)
DATA_VERSION = {'1.21.1': 3955, '1.20.1': 3465}[MC]


# ---------------------------------------------------------------- a tiny NBT writer
class Int(int):
    pass


class Byte(int):
    pass


class Float(float):
    pass


class List(list):
    def __init__(self, tag, items):
        super().__init__(items)
        self.tag = tag


def _tag_id(v):
    if isinstance(v, Byte):
        return 1
    if isinstance(v, Float):
        return 5
    if isinstance(v, (Int, int)) and not isinstance(v, bool):
        return 3
    if isinstance(v, str):
        return 8
    if isinstance(v, List):
        return 9
    if isinstance(v, dict):
        return 10
    raise TypeError(v)


def _str(out, s):
    b = s.encode('utf-8')
    out.write(struct.pack('>H', len(b)))
    out.write(b)


def _payload(out, v):
    t = _tag_id(v)
    if t == 1:
        out.write(struct.pack('>b', v))
    elif t == 3:
        out.write(struct.pack('>i', v))
    elif t == 5:
        out.write(struct.pack('>f', v))
    elif t == 8:
        _str(out, v)
    elif t == 9:
        out.write(struct.pack('>bi', v.tag if v else 0, len(v)))
        for item in v:
            _payload(out, item)
    elif t == 10:
        for k, item in v.items():
            out.write(struct.pack('>b', _tag_id(item)))
            _str(out, k)
            _payload(out, item)
        out.write(b'\x00')


def write_nbt(path, root):
    buf = io.BytesIO()
    buf.write(b'\x0a')
    _str(buf, '')
    _payload(buf, root)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        # a fixed mtime keeps the file identical between runs
        with gzip.GzipFile(fileobj=f, mode='wb', mtime=0) as g:
            g.write(buf.getvalue())


# ---------------------------------------------------------------- building a scene
def state(name, **props):
    if ':' not in name:
        name = 'minecraft:' + name
    return (name, tuple(sorted((k, str(v).lower()) for k, v in props.items())))


class Build:
    def __init__(self, size, plate='grass_block'):
        self.size = size
        self.blocks = {}
        self.nbt = {}  # block entity data by position (signs and such)
        for x in range(size[0]):
            for z in range(size[2]):
                self.blocks[(x, 0, z)] = state(plate) if plate != 'checker' else state(
                    'white_concrete' if (x + z) % 2 else 'light_gray_concrete')

    def set(self, pos, st):
        self.blocks[tuple(pos)] = st

    def fill(self, a, b, st):
        for x in range(min(a[0], b[0]), max(a[0], b[0]) + 1):
            for y in range(min(a[1], b[1]), max(a[1], b[1]) + 1):
                for z in range(min(a[2], b[2]), max(a[2], b[2]) + 1):
                    self.set((x, y, z), st)

    def name(self, pos):
        st = self.blocks.get(tuple(pos))
        return st[0] if st else None

    def prop(self, pos, key):
        st = self.blocks.get(tuple(pos))
        return dict(st[1]).get(key) if st else None

    # ---- the mod's blocks
    def lifter(self, kind, head, facing, sections, waterlogged_below=None):
        """A head and its body, walked down the way LifterKind.next does."""
        back = OPP[facing]
        self.set(head, state(f'{MOD}:{kind}', facing=facing))
        # the chain pump's head counts as a lower half, so its first section is one back and one down
        pos, upper = head, kind != 'chain_pump'
        placed = []
        for _ in range(sections):
            if kind == 'archimedes_screw':
                pos = step(step(pos, back), 'down')
            elif kind == 'bucket_chain':
                pos = step(pos, 'down')
            else:
                pos = step(pos, back) if upper else step(step(pos, back), 'down')
            upper = kind == 'chain_pump' and not upper
            wl = waterlogged_below is not None and pos[1] <= waterlogged_below
            self.set(pos, state(f'{MOD}:{kind}_segment', facing=facing, upper=upper, waterlogged=wl))
            placed.append(pos)
        return placed

    def save(self, name, flip=False, out=OUT):
        if flip:
            # turn the build half round, so the machine climbs away from Ponder's camera (which looks from the north-east)
            # and the posts and shafts behind it don't hide it. The scene code turns its positions the same way.
            w, d = self.size[0], self.size[2]
            turned = {}
            for (x, y, z), (n, props) in self.blocks.items():
                props = tuple((k, OPP[v] if k in ('facing', 'chute') and v in OPP and v not in ('up', 'down') else v) for k, v in props)
                turned[(w - 1 - x, y, d - 1 - z)] = (n, props)
            self.blocks = turned
        palette, index, blocks = [], {}, []
        for pos in sorted(self.blocks, key=lambda p: (p[1], p[2], p[0])):
            st = self.blocks[pos]
            if st not in index:
                index[st] = len(palette)
                entry = {'Name': st[0]}
                if st[1]:
                    entry['Properties'] = {k: v for k, v in st[1]}
                palette.append(entry)
            entry = {'pos': List(3, [Int(c) for c in pos]), 'state': Int(index[st])}
            if pos in self.nbt:
                entry['nbt'] = self.nbt[pos]
            blocks.append(entry)
        root = {
            'DataVersion': Int(DATA_VERSION),
            'size': List(3, [Int(c) for c in self.size]),
            'palette': List(10, palette),
            'blocks': List(10, blocks),
            'entities': List(0, []),
        }
        write_nbt(os.path.join(out, name + '.nbt'), root)


LIFTER_HEADS = ('archimedes_screw', 'chain_pump', 'bucket_chain')
TANKS = (f'{MOD}:cistern', 'create:fluid_tank', 'create:basin')
OPP = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east', 'up': 'down', 'down': 'up'}
DIRS = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}


def step(pos, d):
    o = DIRS[d]
    return (pos[0] + o[0], pos[1] + o[1], pos[2] + o[2])


WATER = state('water', level=0)
BRICKS = state('stone_bricks')
GRASS = state('grass_block')
SAND = state('sand')
CISTERN = state(f'{MOD}:cistern')


def shaft(axis):
    return state('create:shaft', axis=axis)


def pool(b, x0, x1, z0, z1, y=1):
    """Water source blocks, keeping whatever already stands there (the lifter's waterlogged bottom)."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x, y, z) not in b.blocks:
                b.set((x, y, z), WATER)
    # a sandy bed under the water
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b.set((x, 0, z), SAND)


# ---------------------------------------------------------------- the scenes
# Every lifter pours down its chute into the block in front of its head and one down. The structures hold a cistern there; with TerraFirmaCraft
# loaded the scene swaps it for a short line of TFC aqueducts (AqPonderScenes.outlet), which is what you would really use.
def archimedes_screw():
    # head at the top facing north (out to the cistern); the body runs south and down into the pond; shafts come in from the east
    b = Build((7, 7, 7))
    b.lifter('archimedes_screw', (3, 5, 1), 'north', 4, waterlogged_below=1)
    pool(b, 1, 5, 5, 6)
    b.fill((3, 1, 0), (3, 3, 0), BRICKS)
    b.set((3, 4, 0), CISTERN)
    for x in range(4, 7):
        b.set((x, 5, 1), shaft('x'))
    b.save('archimedes_screw', flip=True)


def chain_pump():
    b = Build((7, 6, 7))
    # head (3,4,1); sections (3,3,2) upper, (3,3,3), (3,2,4) upper, (3,2,5), (3,1,6) upper in the pond
    b.lifter('chain_pump', (3, 4, 1), 'north', 5, waterlogged_below=1)
    pool(b, 1, 5, 5, 6)
    b.fill((3, 1, 0), (3, 2, 0), BRICKS)
    b.set((3, 3, 0), CISTERN)
    for x in range(4, 7):
        b.set((x, 4, 1), shaft('x'))
    b.save('chain_pump', flip=True)


def bucket_chain():
    b = Build((7, 7, 7))
    b.lifter('bucket_chain', (3, 5, 3), 'north', 4, waterlogged_below=1)
    # a stone well around the shaft, with water at the bottom
    for x in range(1, 6):
        for z in range(1, 6):
            if x in (1, 5) or z in (1, 5):
                b.set((x, 1, z), BRICKS)
    pool(b, 2, 4, 2, 4)
    b.fill((3, 1, 2), (3, 3, 2), BRICKS)
    b.set((3, 4, 2), CISTERN)
    for x in range(4, 7):
        b.set((x, 5, 3), shaft('x'))
    b.save('bucket_chain', flip=True)


def noria():
    # axle along x; the wheel turns in the north-south plane over a stream running south
    b = Build((9, 8, 9))
    for z in range(9):
        b.set((2, 1, z), GRASS)
        b.fill((5, 1, z), (8, 1, z), GRASS)
        for x in (3, 4):
            b.set((x, 0, z), SAND)
            # flowing water, falling a little along the stream
            b.set((x, 1, z), state('water', level=min(7, 1 + z // 3)))
    b.set((4, 4, 4), state(f'{MOD}:noria', axis='x'))
    # the outlet: one block below the top of the wheel, beside it (the funnel stands on it)
    b.fill((5, 2, 4), (5, 5, 4), BRICKS)
    b.set((5, 6, 4), CISTERN)
    b.save('noria')


def cistern():
    # A screw lifts water from the pond and pours down its chute into a cistern; a bucket chain built down into the
    # cistern (it is the chain's bottom section) lifts it a stage higher, pouring down its own chute in front.
    b = Build((9, 7, 9))
    b.lifter('archimedes_screw', (4, 3, 5), 'north', 2, waterlogged_below=1)
    pool(b, 2, 6, 7, 8)
    b.set((4, 1, 4), BRICKS)
    # the bucket chain stands right in front of the screw's head, so its chute stops at the head's face
    b.set((4, 3, 5), state(f'{MOD}:archimedes_screw', facing='north', short_chute=True))
    b.set((4, 2, 4), CISTERN)
    b.set((4, 5, 4), state(f'{MOD}:bucket_chain', facing='north'))
    for y in (3, 4):
        b.set((4, y, 4), state(f'{MOD}:bucket_chain_segment', facing='north'))
    # the screw's chute points into the lower section from the south: that side's bottom beam is left out
    b.set((4, 3, 4), state(f'{MOD}:bucket_chain_segment', facing='north', chute='south'))
    b.fill((4, 1, 3), (4, 3, 3), BRICKS)
    b.set((4, 4, 3), CISTERN)
    for x in range(5, 9):
        b.set((x, 3, 5), shaft('x'))
        b.set((x, 5, 4), shaft('x'))
    # a comparator reading how full the cistern is
    b.set((3, 1, 4), BRICKS)
    b.set((3, 2, 4), state('comparator', facing='east', mode='compare', powered=False))
    b.set((2, 1, 4), BRICKS)
    b.set((2, 2, 4), state('redstone_lamp', lit=False))
    b.save('cistern', flip=True)


def aqueduct_well():
    # an aqueduct line (laid by the scene with TerraFirmaCraft) runs into a well; a bucket chain stands in the well
    b = Build((7, 6, 7))
    b.set((3, 1, 3), state(f'{MOD}:aqueduct_well', axis='x', fed=False))
    b.set((3, 4, 3), state(f'{MOD}:bucket_chain', facing='north'))
    for y in (2, 3):
        b.set((3, y, 3), state(f'{MOD}:bucket_chain_segment', facing='north'))
    b.fill((3, 1, 2), (3, 2, 2), BRICKS)
    b.set((3, 3, 2), CISTERN)
    for x in range(4, 7):
        b.set((x, 4, 3), shaft('x'))
    b.save('aqueduct_well')


if __name__ == '__main__':
    for scene in (archimedes_screw, chain_pump, bucket_chain, noria, cistern, aqueduct_well):
        scene()
    print('ponder structures generated for', MC)
