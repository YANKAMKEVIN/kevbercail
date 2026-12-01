#!/usr/bin/env python3
"""Banque de sons de Enclos du berger, synthétisée hors ligne (déterministe).

    python3 outils/sons.py      # régénère composeApp/src/commonMain/composeResources/files/sons/*.wav

Le jeu lit ces fichiers avec les lecteurs du système (SoundPool, AVAudioEngine) : aucune synthèse en
direct, donc aucun coût processeur pendant la partie. Tout est en gamme pentatonique de do : les sons
du plateau tombent juste sur la musique.
"""
import pathlib
import wave

import numpy as np

RATE = 44100
MUSIC_RATE = 22050
OUT = pathlib.Path(__file__).resolve().parent.parent / "composeApp/src/commonMain/composeResources/files/sons"
RNG = np.random.default_rng(2026)


def hz(midi: float) -> float:
    return 440.0 * 2 ** ((midi - 69) / 12)


def t(seconds: float, rate: int = RATE) -> np.ndarray:
    return np.arange(int(seconds * rate)) / rate


def lamelle(midi: float, seconds: float = 0.5, rate: int = RATE) -> np.ndarray:
    """Lamelle de sanza : attaque nette, fondamentale ronde, un harmonique qui s'éteint vite."""
    x = t(seconds, rate)
    f = hz(midi)
    body = np.sin(2 * np.pi * f * x) * np.exp(-x * 7)
    ring = 0.35 * np.sin(2 * np.pi * f * 3.01 * x) * np.exp(-x * 22)
    click = 0.25 * np.sin(2 * np.pi * f * 6.3 * x) * np.exp(-x * 90)
    return (body + ring + click) * np.minimum(1, x * 400)


def bruit(seconds: float, rate: int = RATE) -> np.ndarray:
    return RNG.uniform(-1, 1, int(seconds * rate))


def passe_bas(x: np.ndarray, alpha: float) -> np.ndarray:
    y = np.empty_like(x)
    acc = 0.0
    for i, v in enumerate(x):
        acc += alpha * (v - acc)
        y[i] = acc
    return y


def pose(mix: np.ndarray, sound: np.ndarray, at: float, gain: float = 1.0, rate: int = RATE, boucle: bool = False) -> None:
    start = int(at * rate)
    end = start + len(sound)
    if end <= len(mix):
        mix[start:end] += sound * gain
    elif boucle:
        head = len(mix) - start
        mix[start:] += sound[:head] * gain
        mix[: len(sound) - head] += sound[head:] * gain
    else:
        mix[start:] += sound[: len(mix) - start] * gain


def ecrire(name: str, samples: np.ndarray, peak: float = 0.85, rate: int = RATE) -> None:
    samples = samples / max(1e-9, np.max(np.abs(samples))) * peak
    fade = min(len(samples) // 4, int(0.004 * rate))
    if name != "musique":
        samples[-fade:] *= np.linspace(1, 0, fade)
    data = (samples * 32767).astype("<i2")
    with wave.open(str(OUT / f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(rate)
        w.writeframes(data.tobytes())


PENTA = [72, 74, 76, 79, 81, 84]  # do ré mi sol la do


def piquets() -> None:
    """Un piquet se plante : un « toc » de bois sec, puis une note de sanza qui monte le long du tracé."""
    for i, midi in enumerate(PENTA):
        mix = np.zeros(int(0.34 * RATE))
        x = t(0.08)
        toc = (np.sin(2 * np.pi * 300 * x) + 0.5 * np.sin(2 * np.pi * 710 * x)) * np.exp(-x * 60)
        pose(mix, toc + 0.2 * passe_bas(bruit(0.08), 0.4) * np.exp(-x * 90), 0.0, 0.8)
        pose(mix, lamelle(midi, 0.28), 0.025, 0.4)
        ecrire(f"piquet_{i}", mix, 0.65)


def croix() -> None:
    """Une croix posée dans l'herbe : un petit froissement, bref et feutré."""
    x = t(0.12)
    herbe = (bruit(0.12) - passe_bas(bruit(0.12), 0.2)) * np.exp(-x * 35)
    ecrire("croix", herbe + 0.3 * np.sin(2 * np.pi * 900 * x) * np.exp(-x * 80), 0.45)


def retrait() -> None:
    """Le berger arrache la clôture : un grincement de bois qui descend."""
    x = t(0.26)
    f = 420 * np.exp(-x * 7) + 160
    phase = 2 * np.pi * np.cumsum(f) / RATE
    grince = np.sin(phase) * np.exp(-x * 10) * (1 + 0.3 * np.sin(2 * np.pi * 38 * x))
    ecrire("retrait", grince + 0.25 * passe_bas(bruit(0.26), 0.15) * np.exp(-x * 18), 0.5)


def chiffres() -> None:
    """Un chiffre a son compte : six notes qui montent au fil des chiffres servis."""
    for i, midi in enumerate(PENTA):
        mix = np.zeros(int(0.42 * RATE))
        pose(mix, lamelle(midi, 0.38), 0.0)
        pose(mix, lamelle(midi + 12, 0.3), 0.02, 0.25)
        ecrire(f"chiffre_{i}", mix, 0.7)


def ferme() -> None:
    """L'enclos se referme : le loquet de la barrière, puis deux notes qui se posent."""
    mix = np.zeros(int(0.6 * RATE))
    x = t(0.06)
    pose(mix, (np.sin(2 * np.pi * 1200 * x) + 0.5 * np.sin(2 * np.pi * 2600 * x)) * np.exp(-x * 120), 0.0, 0.6)
    pose(mix, lamelle(79, 0.45), 0.06, 0.6)
    pose(mix, lamelle(84, 0.5), 0.16, 0.6)
    ecrire("ferme", mix, 0.7)


def faute() -> None:
    """Une règle enfreinte : un « bêê » doux de mouton, sans reproche."""
    x = t(0.4)
    vibrato = 1 + 0.025 * np.sin(2 * np.pi * 7 * x)
    phase = 2 * np.pi * np.cumsum(260 * vibrato) / RATE
    voix = sum(np.sin(k * phase) / k for k in range(1, 6))
    enveloppe = np.minimum(1, x * 25) * np.exp(-x * 5)
    ecrire("faute", passe_bas(voix * enveloppe, 0.25), 0.5)


def annuler() -> None:
    """Retour en arrière : deux notes qui redescendent."""
    mix = np.zeros(int(0.34 * RATE))
    pose(mix, lamelle(76, 0.2), 0.0)
    pose(mix, lamelle(72, 0.26), 0.08)
    ecrire("annuler", mix, 0.6)


def indice() -> None:
    """Indice : trois notes claires qui scintillent."""
    mix = np.zeros(int(0.55 * RATE))
    for i, midi in enumerate((84, 88, 91)):
        pose(mix, lamelle(midi, 0.4), i * 0.07, 0.8)
    ecrire("indice", mix, 0.55)


def interface() -> None:
    """Bouton : un « toc » de bois, discret."""
    x = t(0.07)
    ecrire("interface", np.sin(2 * np.pi * 620 * x) * np.exp(-x * 70) + 0.3 * np.sin(2 * np.pi * 1500 * x) * np.exp(-x * 120), 0.45)


def victoire() -> None:
    """Victoire : un arpège qui grimpe et se pose sur un accord."""
    mix = np.zeros(int(1.5 * RATE))
    for i, midi in enumerate((72, 76, 79, 84)):
        pose(mix, lamelle(midi, 0.6), i * 0.1)
    for midi in (72, 76, 79, 84, 88):
        pose(mix, lamelle(midi, 1.0), 0.46, 0.6)
    ecrire("victoire", mix, 0.8)


def coffre() -> None:
    """Coffre : une pluie de notes vers l'aigu."""
    mix = np.zeros(int(1.4 * RATE))
    for i, midi in enumerate((72, 76, 79, 84, 88, 91, 96)):
        pose(mix, lamelle(midi, 0.7), i * 0.06, 0.9 - i * 0.05)
    pose(mix, lamelle(84, 0.8), 0.5, 0.5)
    pose(mix, lamelle(96, 0.8), 0.5, 0.4)
    ecrire("coffre", mix, 0.8)


def etoiles() -> None:
    """Étoiles : trois carillons de plus en plus hauts."""
    for i, midi in enumerate((79, 84, 88)):
        mix = np.zeros(int(0.6 * RATE))
        pose(mix, lamelle(midi, 0.55), 0.0)
        pose(mix, lamelle(midi + 12, 0.5), 0.03, 0.4)
        ecrire(f"etoile_{i}", mix, 0.7)


def musique() -> None:
    """Musique d'ambiance : huit mesures dans le pré qui bouclent sans couture, sanza, basse ronde et shaker léger."""
    tempo = 92
    beat = 60 / tempo
    bars = 8
    total = bars * 4 * beat
    mix = np.zeros(int(total * MUSIC_RATE))
    chords = [(41, (60, 65, 69)), (48, (60, 64, 67)), (45, (60, 64, 69)), (43, (62, 67, 71))] * 2
    motif = [(0, 0), (0.5, 2), (1.5, 1), (2, 0), (2.5, 2), (3, 1), (3.5, 2)]
    melody = [
        [(0, 81), (1, 77), (2, 79), (2.5, 81), (3.5, 77)],
        [(0, 79), (1.5, 76), (2, 72), (3, 76)],
        [(0, 76), (0.5, 79), (1, 81), (2.5, 84), (3, 81)],
        [(0, 79), (1, 74), (2, 71), (3, 74)],
        [(0, 84), (1, 81), (1.5, 77), (3, 81)],
        [(0, 79), (0.5, 76), (1.5, 72), (3, 79)],
        [(0, 81), (1, 84), (2, 81), (3, 76)],
        [(0, 74), (1, 71), (2, 74), (3, 79)],
    ]
    for bar, (bass, chord) in enumerate(chords):
        start = bar * 4 * beat
        for at in (0, 1.5, 2.5):
            x = t(beat * 1.2, MUSIC_RATE)
            note = np.sin(2 * np.pi * hz(bass) * x) * np.exp(-x * 4) * np.minimum(1, x * 200)
            pose(mix, note, start + at * beat, 0.55, MUSIC_RATE, True)
        for at, k in motif:
            pose(mix, lamelle(chord[k], 0.5, MUSIC_RATE), start + at * beat, 0.3, MUSIC_RATE, True)
        for at, midi in melody[bar]:
            pose(mix, lamelle(midi, 0.7, MUSIC_RATE), start + at * beat, 0.42, MUSIC_RATE, True)
        for eighth in range(8):
            x = t(0.05, MUSIC_RATE)
            sh = (bruit(0.05, MUSIC_RATE) - passe_bas(bruit(0.05, MUSIC_RATE), 0.3)) * np.exp(-x * 70)
            pose(mix, sh, start + eighth * beat / 2, 0.1 if eighth % 2 else 0.05, MUSIC_RATE, True)
    ecrire("musique", mix, 0.6, MUSIC_RATE)


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for build in (piquets, croix, retrait, chiffres, ferme, faute, annuler, indice, interface, victoire, coffre, etoiles, musique):
        build()
    print(f"{len(list(OUT.glob('*.wav')))} sons écrits dans {OUT}")
