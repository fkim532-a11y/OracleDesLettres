# Fabrique res/drawable-nodpi/nebula.webp : le « voile » (nuages violets, bleus et roses) posé sur le ciel de nuit,
# sans étoiles (l'appli dessine les siennes). L'appli l'affiche avec une opacité réglable (NEBULA_ALPHA).
# Choisi le 18/11/2026 sur planche (« Voile »). Lancer : python3 preparer_nebuleuse.py <dossier res/drawable-nodpi>
import sys
import numpy as np
from PIL import Image, ImageFilter

W, H = 720, 1560
K = W / 640                      # les tailles de bruit ont été réglées pour 640 px de large

def value_noise(cell, seed):
    r = np.random.default_rng(seed)
    g = r.random((H // cell + 2, W // cell + 2))
    y, x = np.mgrid[0:H, 0:W] / cell
    x0, y0 = x.astype(int), y.astype(int)
    fx, fy = x - x0, y - y0
    sx, sy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b, c, d = g[y0, x0], g[y0, x0 + 1], g[y0 + 1, x0], g[y0 + 1, x0 + 1]
    top, bot = a + (b - a) * sx, c + (d - c) * sx
    return top + (bot - top) * sy

def fbm(base, octaves, seed):
    out = np.zeros((H, W)); amp = 1; tot = 0
    for i in range(octaves):
        out += amp * value_noise(max(2, int(base * K / 2 ** i)), seed + i); tot += amp; amp *= 0.5
    return out / tot

def warp(n, dx, dy):
    y, x = np.mgrid[0:H, 0:W]
    return n[np.clip((y + dy).astype(int), 0, H - 1), np.clip((x + dx).astype(int), 0, W - 1)]

y, x = np.mgrid[0:H, 0:W]
# Le ciel de StarryBackground : dégradé radial centré à 35 % de la hauteur
cx, cy = W * .5, H * .35
t = np.clip(np.hypot(x - cx, y - cy) / np.hypot(max(cx, W - cx), max(cy, H - cy)), 0, 1)[..., None]
c0, c1, c2 = np.array([16, 18, 51.]), np.array([9, 10, 32.]), np.array([4, 5, 16.])
img = np.where(t < .5, c0 + (c1 - c0) * (t / .5), c1 + (c2 - c1) * ((t - .5) / .5))

wx, wy = (fbm(300, 4, 40) - .5) * 220 * K, (fbm(300, 4, 50) - .5) * 220 * K
m = warp(fbm(220, 7, 20), wx, wy)
m = np.clip((m - .36) / .34, 0, 1) ** 1.3
zone = lambda zx, zy, rx, ry: np.exp(-(((x - W * zx) / (W * rx)) ** 2 + ((y - H * zy) / (H * ry)) ** 2))
zv, zb, zr = zone(.25, .28, .55, .3), zone(.8, .65, .5, .3), zone(.35, .9, .5, .18)
img = img + (m * zv)[..., None] * np.array([120, 65, 185]) * 1.5
img = img + (m * zb)[..., None] * np.array([45, 100, 190]) * 1.5
img = img + (m * zr)[..., None] * np.array([160, 65, 130]) * 1.2
img = img + ((m ** 3) * (zv + zb))[..., None] * np.array([200, 180, 240]) * .6

out = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.2))
out.save(sys.argv[1].rstrip('/') + '/nebula.webp', quality=88, method=6)
print('nebula.webp', out.size)
