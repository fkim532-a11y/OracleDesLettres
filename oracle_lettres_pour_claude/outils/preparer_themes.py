#!/usr/bin/env python3
"""Prépare les icônes des thèmes (liste « Sur quoi porte votre question ? »).

Usage : python3 -I preparer_themes.py <image> <nom> <dossier res/drawable-nodpi>
   ex. : python3 -I preparer_themes.py etoile4.jpg general app/src/main/res/drawable-nodpi

- Image de Gemini sur fond noir (.jpg) : le noir devient transparent, l'or reste plein.
- PNG de l'Oracle de Marie (déjà transparent) : on retire le voile presque invisible
  qui l'entoure (sinon l'icône paraît plus petite que sa place).
Recadre en carré sur l'objet, 192 px, et enregistre theme_<nom>.webp.
"""
import sys
import numpy as np
from PIL import Image

src, name, out_dir = sys.argv[1], sys.argv[2], sys.argv[3]
im = Image.open(src)

if im.mode == "RGBA":
    a = np.asarray(im).copy()
    a[..., 3] = np.where(a[..., 3] < 90, 0, a[..., 3])
    im = Image.fromarray(a, "RGBA")
else:
    rgb = np.asarray(im.convert("RGB")).astype(float)
    alpha = np.clip((rgb.max(axis=2) - 12) / (110 - 12), 0, 1)   # noir -> transparent
    rgb = np.clip(rgb / np.maximum(alpha, 1e-3)[..., None], 0, 255) * (alpha[..., None] > 0)
    im = Image.fromarray(np.dstack([rgb, alpha * 255]).astype(np.uint8), "RGBA")

box = im.split()[3].point(lambda v: 255 if v > 128 else 0).getbbox()
crop = im.crop(box)
side = max(crop.size)
square = Image.new("RGBA", (side, side))
square.paste(crop, ((side - crop.width) // 2, (side - crop.height) // 2))
square = square.resize((192, 192), Image.LANCZOS)
dest = f"{out_dir}/theme_{name}.webp"
square.save(dest, "WEBP", quality=90)
print(dest, "objet", box)
