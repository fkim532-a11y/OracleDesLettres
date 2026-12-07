package com.kim.oraclelettres.data.model

/** Le thème choisi avant le tirage (Message général par défaut). Gardé avec le tirage dans le journal. */
enum class DrawTheme { GENERAL, LOVE, WORK, WELLBEING, SPIRITUAL }

/** Les quatre sortes de tirages. */
enum class DrawType { DAILY, ROOT, NAME, BIRTH }

/** Les rythmes de respiration de la méditation (étape 5). */
enum class MeditationRhythm { GENTLE, COHERENCE, SQUARE, DEEP }

/** Le fond sonore de la méditation (sons de l'Oracle de Marie, CC0). */
enum class MeditationAmbiance { SILENCE, WATER, BIRDS }
