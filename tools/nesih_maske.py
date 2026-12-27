"""n-*.png (siyah/beyaz) -> saydam maske: nesih_maske.py <çıktı klasörü> <nesih|rika>"""
import glob, sys
from PIL import Image, ImageOps
from concurrent.futures import ProcessPoolExecutor
def f(a):
    i, p = a; al = ImageOps.invert(Image.open(p).convert('L')); z = Image.new('L', al.size, 0)
    Image.merge('RGBA', (z, z, z, al)).save(f'{sys.argv[1]}/{sys.argv[2]}_{i:02d}.png')
if __name__ == '__main__':
    with ProcessPoolExecutor(4) as ex: list(ex.map(f, enumerate(sorted(glob.glob('n-*.png')), 1)))
