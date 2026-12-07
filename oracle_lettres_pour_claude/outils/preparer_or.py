"""Prépare la texture « feuille d'or » de la grande lettre de la révélation (20/11/2026).

Source : une photo de feuille d'or faite par Gemini (consigne 1 de reference/prompts_or.md,
photo n° 4 de l'essai), gardée dans reference/or_feuille.jpg.
Sortie : app/src/main/res/drawable-nodpi/gold_leaf.webp (1024 × 1024), un peu éclaircie
pour briller autant que l'or poli sur le ciel.
Relancer : python3 oracle_lettres_pour_claude/outils/preparer_or.py
"""
import numpy as np
from PIL import Image

SOURCE = 'oracle_lettres_pour_claude/reference/or_feuille.jpg'
SORTIE = 'app/src/main/res/drawable-nodpi/gold_leaf.webp'
ECLAT = 1.15     # éclaircissement
GAMMA = 0.92     # < 1 : relève les tons moyens

im = Image.open(SOURCE).convert('RGB').resize((1024, 1024), Image.LANCZOS)
a = np.asarray(im, np.float32) / 255
a = np.clip((a ** GAMMA) * ECLAT, 0, 1)
Image.fromarray((a * 255).astype(np.uint8)).save(SORTIE, quality=90)
print(SORTIE, 'écrit')
