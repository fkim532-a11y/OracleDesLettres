"""Fabrique l'icône de l'appli : Shin en feuille d'or sur le ciel (choix D, fond 2, 22/11/2026).

Gemini déforme les lettres hébraïques : il ne fournit que le fond
(reference/icone_fond.jpg, consigne n° 2 de reference/prompts_icone.md).
La lettre est écrite ici avec Frank Ruhl Libre 700, remplie de la feuille d'or
de la révélation, avec un halo doré et une ombre sombre décalée vers le bas.

Usage, depuis la racine du projet :
    python3 oracle_lettres_pour_claude/outils/preparer_icone.py

Produit :
- res/mipmap-*/ic_launcher_background.webp  (calque du fond, 108 dp)
- res/mipmap-*/ic_launcher_foreground.webp  (la lettre, fond transparent, 108 dp)
- res/mipmap-*/ic_launcher_monochrome.webp  (silhouette, pour les icônes à thème d'Android 13+)
- res/mipmap-*/ic_launcher.webp et ic_launcher_round.webp (anciennes icônes, 48 dp)
- oracle_lettres_pour_claude/icone_play_512.png (fiche du Play Store)
"""
import os
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageChops

RACINE = os.getcwd()
RES = os.path.join(RACINE, 'app/src/main/res')
FOND = os.path.join(RACINE, 'oracle_lettres_pour_claude/reference/icone_fond.jpg')
OR = os.path.join(RES, 'drawable-nodpi/gold_leaf.webp')
POLICE = os.path.join(RES, 'font/frank_ruhl_libre.ttf')

S = 1080            # travail : un calque de 108 dp = 1080 px
HAUTEUR = 0.34      # hauteur de la lettre / côté du calque
HALO = 0.40         # opacité du halo doré
OMBRE = 1.0         # opacité de l'ombre
OMBRE_FLOU = 0.018  # flou de l'ombre / côté
OMBRE_DECALAGE = 0.02  # décalage vers le bas (et moitié vers la droite)
OR_HALO = (238, 212, 138)
NUIT = (4, 4, 14)

DENSITES = {'mdpi': 1, 'hdpi': 1.5, 'xhdpi': 2, 'xxhdpi': 3, 'xxxhdpi': 4}


def police(taille):
    f = ImageFont.truetype(POLICE, taille)
    f.set_variation_by_axes([700])
    return f


def masque_lettre():
    m = Image.new('L', (S, S), 0)
    d = ImageDraw.Draw(m)
    f = police(int(S * HAUTEUR * 1.6))
    bb = d.textbbox((0, 0), 'ש', font=f)
    f = police(int(S * HAUTEUR * 1.6 * (S * HAUTEUR / (bb[3] - bb[1]))))
    bb = d.textbbox((0, 0), 'ש', font=f)
    w, h = bb[2] - bb[0], bb[3] - bb[1]
    d.text(((S - w) / 2 - bb[0], (S - h) / 2 - bb[1]), 'ש', font=f, fill=255)
    return m


def calque(couleur, alpha):
    c = Image.new('RGBA', (S, S), couleur + (0,))
    c.putalpha(alpha)
    return c


def main():
    m = masque_lettre()
    fond = Image.open(FOND).convert('RGB').resize((S, S), Image.LANCZOS)

    halo = m.filter(ImageFilter.GaussianBlur(S * 0.03)).point(lambda v: int(v * HALO))
    o = int(S * OMBRE_DECALAGE)
    ombre = (ImageChops.offset(m, o // 2, o)
             .filter(ImageFilter.GaussianBlur(S * OMBRE_FLOU))
             .point(lambda v: int(v * OMBRE)))
    or_feuille = Image.open(OR).convert('RGB').resize((S, S), Image.LANCZOS).convert('RGBA')
    or_feuille.putalpha(m)

    avant = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    for c in (calque(OR_HALO, halo), calque(NUIT, ombre), or_feuille):
        avant = Image.alpha_composite(avant, c)
    mono = calque((255, 255, 255), m)
    complet = Image.alpha_composite(fond.convert('RGBA'), avant)

    # Zone visible d'une icône adaptative : 72 dp sur 108, au centre
    c = int(S * (1 - 72 / 108) / 2)
    visible = complet.crop((c, c, S - c, S - c))

    for nom, k in DENSITES.items():
        dossier = os.path.join(RES, 'mipmap-' + nom)
        n = round(108 * k)
        fond.resize((n, n), Image.LANCZOS).save(os.path.join(dossier, 'ic_launcher_background.webp'), quality=92)
        avant.resize((n, n), Image.LANCZOS).save(os.path.join(dossier, 'ic_launcher_foreground.webp'), lossless=True)
        mono.resize((n, n), Image.LANCZOS).save(os.path.join(dossier, 'ic_launcher_monochrome.webp'), lossless=True)
        p = round(48 * k)
        petit = visible.resize((p, p), Image.LANCZOS)
        for forme, fichier in (('carre', 'ic_launcher.webp'), ('rond', 'ic_launcher_round.webp')):
            mq = Image.new('L', (p * 4, p * 4), 0)
            dm = ImageDraw.Draw(mq)
            if forme == 'rond':
                dm.ellipse((0, 0, p * 4 - 1, p * 4 - 1), fill=255)
            else:
                dm.rounded_rectangle((0, 0, p * 4 - 1, p * 4 - 1), radius=p * 4 * 0.2, fill=255)
            img = petit.copy()
            img.putalpha(mq.resize((p, p), Image.LANCZOS))
            img.save(os.path.join(dossier, fichier), lossless=True)

    # Play Store : 512 x 512, carré plein (Google arrondit lui-même les coins)
    visible.convert('RGB').resize((512, 512), Image.LANCZOS).save(
        os.path.join(RACINE, 'oracle_lettres_pour_claude/icone_play_512.png'))
    print('icône prête')


if __name__ == '__main__':
    main()
