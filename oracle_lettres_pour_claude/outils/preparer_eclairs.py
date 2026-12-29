# Fabrique res/drawable-nodpi/lightning_3.webp et lightning_4.webp : les éclairs de la grille d'Ahitophel (images de
# François, fond noir) rendus transparents pour se poser sur le ciel. 3 = l'éclair qui descend (l'appli le découvre de
# haut en bas) ; 4 = un autre éclair, qui frappe d'un coup. 1 et 2 (le même éclair que 3 à mi-course) : écartés le 08/12.
# La transparence vient de la luminosité : le noir disparaît, le trait blanc reste opaque, le halo bleu reste léger.
# Lancer : python3 preparer_eclairs.py <dossier des eclairN.jpeg> <dossier res/drawable-nodpi>
import sys
import numpy as np
from PIL import Image

W, H = 720, 1280          # 1512 × 2688 d'origine, même rapport 9:16
NOIR = 0.04               # en dessous : transparent (le fond n'est pas tout à fait noir)

src, dst = sys.argv[1], sys.argv[2]
for i in (3, 4):
    im = Image.open(f"{src}/eclair{i}.jpeg").convert("RGB").resize((W, H), Image.LANCZOS)
    rgb = np.asarray(im).astype(np.float32) / 255
    lum = rgb.max(axis=2)
    alpha = np.clip((lum - NOIR) / (1 - NOIR), 0, 1)
    # couleur « dé-mélangée » du noir : un pixel faible garde sa teinte bleutée au lieu de virer au gris
    col = np.where(lum[..., None] > 1e-3, rgb / np.maximum(lum[..., None], 1e-3), 1)
    out = np.dstack([col, alpha])
    Image.fromarray((out * 255).round().astype(np.uint8), "RGBA").save(f"{dst}/lightning_{i}.webp", quality=88, method=6)
    print(f"lightning_{i}.webp")
