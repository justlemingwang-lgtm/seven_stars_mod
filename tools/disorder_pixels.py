"""Blazing Stone sprite for the Realm of Disorder. Run with Python 3."""
from pathlib import Path
import struct
import zlib

OUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/sevenstars/textures'


def png(file, rows, colors):
    def section(name, data):
        return struct.pack('>I', len(data)) + name + data + struct.pack('>I', zlib.crc32(name + data))
    palette = {str(i): bytes.fromhex(color + 'ff') for i, color in enumerate(colors)}
    palette['.'] = bytes(4)
    assert all(len(line) == 16 for line in rows)
    raw = b''.join(b'\x00' + b''.join(palette[p] for p in line) for line in rows)
    header = struct.pack('>2I5B', 16, len(rows), 8, 6, 0, 0, 0)
    (OUT/file).write_bytes(b'\x89PNG\r\n\x1a\n' + section(b'IHDR', header)
                           + section(b'IDAT', zlib.compress(raw, 9)) + section(b'IEND', b''))


png('item/blazing_stone.png', [
    '................',
    '.........4......',
    '.......345...4..',
    '......3454..4...',
    '.....34544......',
    '....345654.2....',
    '...2456654322...',
    '..13565432221...',
    '..12354321.12...',
    '.01223219.821...',
    '.001121997721...',
    '.00011987710....',
    '..001887710.....',
    '...0177710......',
    '....00000.......',
    '................',
], ['3c2841','743347','b83d35','eb532c','ff9c36','ffdc65','fff9bf','525870','838da2','c1d9da'])
