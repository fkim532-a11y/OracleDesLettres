#!/usr/bin/env python3
"""Fabrique le tintement « cristal » du toucher dans le noir (grille de la lettre du jour), 23/11.

Usage : python3 -I fabriquer_tintement.py <dossier de sortie>
Écrit tintement.wav ; le convertir ensuite en OGG :
    ffmpeg -i tintement.wav -c:a libvorbis -q:a 4 app/src/main/res/raw/tintement.ogg

Une note de verre (sol aigu, 1568 Hz) et deux harmoniques inharmoniques, comme un verre frappé,
avec un petit écho ; 1,6 s. Calculé ici : pas de question de licence.
Écartés le même jour : « petit bol » (587 Hz, 2,4 s) et « étincelle » (deux notes).
"""
import sys
import wave
import numpy as np

SR = 44100
t = np.arange(int(1.6 * SR)) / SR
x = np.zeros_like(t)
for ratio, amp, decay in [(1, 1, .55), (2.76, .35, .25), (5.40, .12, .12)]:
    x += amp * np.sin(2 * np.pi * 1568 * ratio * t) * np.exp(-t / decay)
x *= np.minimum(t / .004, 1)                      # attaque de 4 ms, sans clic
y = x.copy()                                      # petit écho
for delay, gain in [(0.031, .35), (0.047, .28), (0.071, .22), (0.113, .16), (0.167, .10)]:
    n = int(delay * SR)
    y[n:] += gain * x[:-n]
y = y / np.abs(y).max() * 0.7
fade = int(0.9 * SR)                              # fondu de fin (23/11 : 0,15 s s'arrêtait net)
y[-fade:] *= 0.5 * (1 + np.cos(np.linspace(0, np.pi, fade)))

with wave.open(f"{sys.argv[1]}/tintement.wav", "wb") as w:
    w.setnchannels(1)
    w.setsampwidth(2)
    w.setframerate(SR)
    w.writeframes((y * 32767).astype(np.int16).tobytes())
