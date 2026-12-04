"""Draws the 16x16 icon of De Aquaeductu: a terracotta codex with a stone aqueduct arch and a line of water.
Original pixel art. Run from the project folder:  python -I tools/bookicon.py"""
import os
import struct
import zlib

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets',
                   'createaquaeductus', 'textures', 'item', 'de_aquaeductu.png')
_ = None
C = {'o': (78, 30, 14, 255),     # outline
     'c': (168, 73, 42, 255),    # terracotta cover
     'h': (196, 98, 60, 255),    # cover highlight
     'd': (126, 50, 26, 255),    # cover shade
     's': (92, 36, 18, 255),     # spine
     'g': (217, 164, 65, 255),   # gold bands
     'p': (239, 227, 196, 255),  # page edges
     'q': (204, 190, 160, 255),  # page lines
     'w': (216, 210, 194, 255),  # stone light
     'k': (150, 143, 130, 255),  # stone shade
     'b': (63, 143, 208, 255),   # water
     'B': (110, 180, 232, 255)}  # water highlight
ART = [
    '................',
    '..ooooooooooo...',
    '.osshhhhhhhhhpo.',
    '.ogschhhhhhhcpo.',
    '.osscbBbbbBbcqo.',
    '.osscwwwwwwwcpo.',
    '.osscwkkwkkwcqo.',
    '.osscwccwccwcpo.',
    '.osscwccwccwcqo.',
    '.osscwccwccwcpo.',
    '.osscwccwccwcqo.',
    '.osscwwwwwwwcpo.',
    '.ogscccccccccpo.',
    '.ossdddddddddpo.',
    '..ooooooooooooo.',
    '................',
]


def main():
    rows = []
    for line in ART:
        assert len(line) == 16
        rows.append(b'\x00' + b''.join(bytes(C.get(ch, (0, 0, 0, 0))) for ch in line))
    raw = b''.join(rows)

    def chunk(t, body):
        return struct.pack('>I', len(body)) + t + body + struct.pack('>I', zlib.crc32(t + body) & 0xffffffff)
    png = (b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, 6, 0, 0, 0))
           + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))
    with open(OUT, 'wb') as f:
        f.write(png)
    print('wrote', OUT)


main()
