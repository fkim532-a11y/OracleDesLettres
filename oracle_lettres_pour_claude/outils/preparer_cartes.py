#!/usr/bin/env python3
"""
Prépare les images des cartes de l'Oracle des Lettres Hébraïques.

- Coupe les bords de parchemin irréguliers (7,5 % à gauche et à droite,
  un peu en haut et en bas) pour que toutes les cartes aient le même bord.
- Met chaque carte au format 1:2 (640 x 1280 pixels).
- Enregistre en WebP, avec le même nom, dans le dossier « cartes_pretes ».

Le cadre (coins arrondis, filet doré) est dessiné ensuite par l'application.

Utilisation : placer ce fichier dans le dossier qui contient les images
(card_01_aleph.jpg, card_02_beth.jpg, ...) puis lancer :  python3 preparer_cartes.py
"""
from pathlib import Path
from PIL import Image

MARGE_COTES = 0.075   # part coupée à gauche et à droite
MARGE_BAS = 0.035     # part coupée en bas
TAILLE = (640, 1280)  # format 1:2

dossier = Path(__file__).parent
sortie = dossier / "cartes_pretes"
sortie.mkdir(exist_ok=True)

images = sorted(p for p in dossier.iterdir()
                if p.name.startswith("card_") and p.suffix.lower() in (".jpg", ".jpeg", ".png", ".webp"))
if not images:
    print("Aucune image card_... trouvée dans ce dossier.")

for chemin in images:
    im = Image.open(chemin).convert("RGB")
    largeur, hauteur = im.size
    gauche = int(largeur * MARGE_COTES)
    droite = largeur - gauche
    h = (droite - gauche) * 2
    bas = hauteur - int(hauteur * MARGE_BAS)
    haut = max(0, bas - h)
    carte = im.crop((gauche, haut, droite, bas)).resize(TAILLE, Image.LANCZOS)
    cible = sortie / (chemin.stem + ".webp")
    carte.save(cible, "WEBP", quality=88)
    print("OK :", cible.name)

print("Terminé. Vérifiez qu'aucun bord de parchemin ne reste visible.")
