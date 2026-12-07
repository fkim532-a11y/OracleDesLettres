#!/usr/bin/env python3
"""
Prépare les symboles de l'Oracle des Lettres Hébraïques (tirage sans carte).

Pour chaque image symbol_XX_nom (dessin doré sur fond noir, créé avec Gemini) :
- le fond noir devient transparent (même s'il n'est pas parfaitement noir) ;
- le dessin passe en argenté ;
- l'image est recadrée au plus près du dessin, avec un bord fondu ;
- elle est enregistrée en WebP transparent dans le dossier « symboles_prets ».

Utilisation : placer ce fichier dans le dossier des images
(symbol_01_aleph.jpg, symbol_02_beth.jpg, ...) puis lancer :  python3 preparer_symboles.py
"""
from pathlib import Path
import numpy as np
from scipy import ndimage
from PIL import Image, ImageFilter

SEUIL_NOIR = 0.07              # en dessous : considéré comme fond noir
DOUCEUR = 0.45                 # plus grand = dessin plus transparent
ARGENT = (0.84, 0.88, 1.00)    # teinte argentée légèrement bleutée
LARGEUR_MAX = 900

# Lettres dont les zones de lumière (porte éclairée, graine, étincelle...) restent dorées.
# Ajoutez ou retirez des noms ici, puis relancez le programme.
LETTRES_LUMIERE_DOREE = ["beth", "daleth", "teth", "yod", "kaph", "tav"]
SEUIL_LUMIERE = (0.28, 0.48)   # à partir de quelle densité de lumière on garde l'or

dossier = Path(__file__).parent
sortie = dossier / "symboles_prets"
sortie.mkdir(exist_ok=True)

images = sorted(p for p in dossier.iterdir()
                if p.name.startswith("symbol_") and p.suffix.lower() in (".jpg", ".jpeg", ".png", ".webp"))
if not images:
    print("Aucune image symbol_... trouvée dans ce dossier.")

for chemin in images:
    im = Image.open(chemin).convert("RGB")
    if im.width > LARGEUR_MAX:
        im = im.resize((LARGEUR_MAX, round(im.height * LARGEUR_MAX / im.width)), Image.LANCZOS)
    a = np.asarray(im).astype(float) / 255
    lum = a.max(axis=2)
    alpha = np.clip((lum - SEUIL_NOIR) / DOUCEUR, 0, 1)
    # bords de l'image fondus, pour qu'aucun rectangle ne se voie
    h, w = lum.shape
    yy, xx = np.mgrid[0:h, 0:w]
    bord = np.minimum.reduce([xx / (w * .05), (w - 1 - xx) / (w * .05),
                              yy / (h * .04), (h - 1 - yy) / (h * .04), np.ones_like(lum)]).clip(0, 1)
    alpha *= bord
    # argenté : la clarté du dessin, avec une teinte froide
    gris = (0.3 * a[..., 0] + 0.59 * a[..., 1] + 0.11 * a[..., 2]) / np.maximum(lum, 1e-3)
    gris = np.clip(0.55 + 0.45 * gris, 0, 1)
    rgb = np.dstack([gris * ARGENT[0], gris * ARGENT[1], gris * ARGENT[2]])
    nom = chemin.stem.split("_", 2)[-1].lower()
    if nom in LETTRES_LUMIERE_DOREE:
        # les zones de lumière (larges et brillantes) gardent leur or ; les traits fins restent argentés
        flou = np.asarray(Image.fromarray((lum * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(7))).astype(float) / 255
        bas, haut = SEUIL_LUMIERE
        poids = np.clip((flou - bas) / (haut - bas), 0, 1)[..., None]
        poids = poids * poids * (3 - 2 * poids)
        # ne garder que la plus grande zone de lumière (les petites taches de feuille d'or restent argentées)
        zones, n = ndimage.label(poids[..., 0] > 0.15)
        if n > 1:
            tailles = ndimage.sum(np.ones_like(lum), zones, range(1, n + 1))
            garder = [i + 1 for i, t in enumerate(tailles) if t >= 0.4 * tailles.max()]
            masque = np.isin(zones, garder)
            masque = ndimage.binary_dilation(masque, iterations=4)
            poids = poids * masque[..., None]
        or_ = np.clip(a / np.maximum(lum[..., None], 1e-3), 0, 1)
        rgb = rgb * (1 - poids) + or_ * poids
    img = Image.fromarray((np.dstack([rgb, alpha]) * 255).astype("uint8"), "RGBA")
    boite = img.getbbox()
    if boite:
        img = img.crop(boite)
    cible = sortie / (chemin.stem + ".webp")
    img.save(cible, "WEBP", quality=88)
    print("OK :", cible.name, img.size)

print("Terminé.")
