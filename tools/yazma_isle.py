"""El yazması tarama sayfalarını (JPG) saydam zeminli kılavuz maskelerine çevirir.
Kullanım: python3 yazma_isle.py <jpg klasörü> <çıktı klasörü>"""
import sys, glob, os, cv2, numpy as np
from concurrent.futures import ProcessPoolExecutor
S = 2                       # büyütme
X0, X1, Y0, Y1 = 16, 1238, 40, 2136   # sayfa çerçevesi (cilt dışı kenarlar atılır)

def isle(a):
    src, out = a
    g = cv2.imread(src, cv2.IMREAD_GRAYSCALE)[Y0:Y1, X0:X1].astype(np.float32)
    bg = cv2.morphologyEx(g, cv2.MORPH_CLOSE, np.ones((25, 25)))
    bg = cv2.GaussianBlur(bg, (0, 0), 15)
    d = np.clip(1 - g / np.maximum(bg, 1), 0, 1)          # mürekkep koyuluğu
    d = cv2.resize(d, None, fx=S, fy=S, interpolation=cv2.INTER_CUBIC)
    d = cv2.GaussianBlur(d, (0, 0), 1.0)
    # çift eşik: zayıf çizgiler ancak güçlü mürekkebe bağlıysa kalır
    n, lab, st, _ = cv2.connectedComponentsWithStats((d > .21).astype(np.uint8), connectivity=8)
    mx = np.zeros(n); np.maximum.at(mx, lab.ravel(), d.ravel())
    ok = (mx > .36) & (st[:, 4] >= 22)
    ok[0] = False
    H, W = d.shape
    for i in range(1, n):                                 # sayfa kenarı gölgeleri
        x, y, w, h, _a = st[i]
        if (x <= 1 or x + w >= W - 1 or y <= 1 or y+h >= H-1) and (h > 110 or w > 110): ok[i] = False
    al = np.clip((d - .17) / .13, 0, 1) * cv2.dilate(ok[lab].astype(np.uint8), np.ones((3, 3)))
    al = (al * 255).astype(np.uint8)
    cv2.imwrite(out, np.dstack([np.zeros_like(al)] * 3 + [al]), [cv2.IMWRITE_PNG_COMPRESSION, 9])
    return out, al.shape, os.path.getsize(out) // 1024, round(float((al > 127).mean()), 4)

if __name__ == '__main__':
    fs = sorted(glob.glob(sys.argv[1] + '/*.jpg')); os.makedirs(sys.argv[2], exist_ok=True)
    with ProcessPoolExecutor(4) as ex:
        for r in ex.map(isle, [(f, f'{sys.argv[2]}/yazma_{i:02d}.png') for i, f in enumerate(fs, 1)]): print(*r)
