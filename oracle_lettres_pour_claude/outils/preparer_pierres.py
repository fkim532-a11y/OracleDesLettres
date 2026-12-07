#!/usr/bin/env python3
"""Prépare les pierres du pectoral faites par Gemini.

Usage : python3 -I preparer_pierres.py <image source> <numéro de la pierre> <dossier res/drawable-nodpi>

Trouve la pierre dans l'image (ce qui diffère de la couleur des coins), la recadre en carré
centré sur elle, la met à 320 px et l'enregistre en WebP sous stone_NN.webp.
L'application la découpe ensuite en rond dans le contour d'or du médaillon.
"""
import sys
from PIL import Image, ImageChops

src, num, out_dir = sys.argv[1], int(sys.argv[2]), sys.argv[3]
im = Image.open(src).convert("RGB")
w, h = im.size

# Couleur du fond : moyenne des quatre coins
corners = [im.getpixel(p) for p in [(2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)]]
bg = tuple(sum(c[i] for c in corners) // 4 for i in range(3))
diff = ImageChops.difference(im, Image.new("RGB", im.size, bg)).convert("L").point(lambda v: 255 if v > 40 else 0)
box = diff.getbbox() or (0, 0, w, h)

# Carré centré sur la pierre, un peu à l'intérieur de son bord (le fond ne doit pas se voir)
cx, cy = (box[0] + box[2]) / 2, (box[1] + box[3]) / 2
half = min(box[2] - box[0], box[3] - box[1]) / 2 * 0.94
crop = im.crop((int(cx - half), int(cy - half), int(cx + half), int(cy + half))).resize((320, 320), Image.LANCZOS)
dest = f"{out_dir}/stone_{num:02d}.webp"
crop.save(dest, "WEBP", quality=90)
print(dest, "fond", bg, "pierre", box)
