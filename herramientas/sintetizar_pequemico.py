"""Sonidos del pequemico (setita que camina): una CRIATURITA de carne de seta. Su voz son chillidos pequeños y
vivos, como los de una cobaya o un pollito (CHILLIDO: tono que tiembla y se tuerce, armónicos suaves, aire de la
respiración y un arranque con un crujidito húmedo), mezclados con "materia" de seta:
  - CRUJIDO: el roce de la carne de seta, gomosa (como frotar un champiñón): muchos chasquidos muy seguidos e
    irregulares (pega-y-suelta) que resuenan en un cuerpo blandito.
  - CHOF: algo húmedo que se aplasta (golpe sordo + ruido que cambia de color + burbujitas).
  - PUF: una nubecita de esporas que sale (soplo de ruido suave, sin tono).
  - BURBUJAS: gorgoteos diminutos (pequeños "plip" que suben de tono, como al apretar algo empapado).

  pequemico_ambiente_1..4  su "voz": un crujido curioso, un puf de esporas, un gorgoteo, un crujidito doble
  pequemico_herido_1..2    crujido tenso + chof
  pequemico_muerte         se desinfla (soplo largo que se apaga, crujidos) y cae blandito (chof + puf)
  pequemico_paso_1..4      pasito blandito y húmedo, distinto cada vez
Uso: python3 sintetizar_pequemico.py <carpeta_salida>"""
import importlib.util
import os
import subprocess
import sys

import numpy as np
from scipy.io import wavfile
from scipy.signal import lfilter

_ruta = os.path.join(os.path.dirname(os.path.abspath(__file__)), "sintetizar_astado.py")
_spec = importlib.util.spec_from_file_location("sintetizar_astado", _ruta)
A = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(A)
SR = A.SR


def resonador(x, frec, ancho):
    """Un filtro resonante (como la caja de un cuerpo pequeño y húmedo)."""
    r = np.exp(-np.pi * ancho / SR)
    w = 2 * np.pi * frec / SR
    b = [1 - r]
    a = [1, -2 * r * np.cos(w), r * r]
    return lfilter(b, a, x)


def crujido(dur, rapidez=(90, 160), resonancias=((1300, 260), (2600, 500), (700, 180)), semilla=0, tension=0.0):
    """Roce gomoso: impulsos pega-y-suelta con ritmo irregular, que pasan por las resonancias del cuerpo."""
    rng = np.random.default_rng(semilla)
    n = int(SR * dur)
    x = np.zeros(n)
    pos = 0.0
    while pos < n:
        p = pos / n
        tasa = rapidez[0] + (rapidez[1] - rapidez[0]) * p + tension * 200 * p
        pos += SR / max(20.0, tasa * rng.uniform(0.55, 1.6))
        i = int(pos)
        if i < n:
            x[i] += rng.uniform(0.3, 1.0) * (1 if rng.random() < 0.8 else -0.6)
    salida = np.zeros(n)
    for f, ancho in resonancias:
        salida += resonador(x, f * rng.uniform(0.92, 1.08), ancho)
    salida += A.banda(A.ruido(dur), 1500, 6000) * 0.04                      # el "siseo" del roce
    return salida


def burbujas(dur, cuantas, semilla=0, grave=700, agudo=1700):
    """Plips: cada burbuja es un tono que sube rápido y se apaga en milisegundos."""
    rng = np.random.default_rng(semilla)
    n = int(SR * dur)
    x = np.zeros(n)
    for _ in range(cuantas):
        d = rng.uniform(0.012, 0.03)
        f0 = rng.uniform(grave, agudo)
        tt = np.arange(int(SR * d)) / SR
        b = np.sin(2 * np.pi * (f0 * tt + f0 * 6 * tt * tt)) * np.exp(-tt * rng.uniform(140, 260))
        i = int(rng.uniform(0, max(1, n - len(b))))
        x[i:i + len(b)] += b * rng.uniform(0.3, 1.0)
    return x


def chof(dur=0.12, fuerza=1.0, semilla=0):
    """Algo blando y húmedo que se aplasta."""
    rng = np.random.default_rng(semilla)
    tt = A.t(dur)
    golpe = np.sin(2 * np.pi * (rng.uniform(90, 140) * tt - 120 * tt * tt)) * np.exp(-tt * 38)
    ruido = A.ruido(dur)
    # el color del ruido baja deprisa (de "ch" a "f"): mezcla de bandas con envolventes distintas
    humedo = (A.banda(ruido, 1800, 5000) * np.exp(-tt * 90) + A.banda(ruido, 300, 1400) * np.exp(-tt * 30))
    plips = burbujas(dur, 3, semilla + 11)
    return (golpe * 0.9 + humedo * 0.8 + plips * 0.25) * fuerza


def puf(dur=0.35, semilla=0, brillo=2200):
    """Nubecita de esporas: un soplo suave sin tono."""
    n = int(SR * dur)
    r = A.paso_bajo(A.ruido(dur), brillo)
    r = A.paso_alto(r, 250)
    env = A.envolvente(n, [(0, 0), (0.06, 1), (0.3, 0.45), (1, 0)])
    pff = A.banda(A.ruido(dur), 3000, 7000) * A.envolvente(n, [(0, 0), (0.03, 0.5), (0.15, 0), (1, 0)])
    return r * env + pff * 0.3


def mezclar(*pistas):
    n = max(int(desde * SR) + len(p) for desde, p in pistas)
    out = np.zeros(n)
    for desde, p in pistas:
        i = int(desde * SR)
        out[i:i + len(p)] += p
    return out


def final(x, pico=0.85):
    return A.fundido(A.normalizar(x, pico), 6)


def chillido(dur, contorno, semilla=0, vibrato=9.0, temblor=0.035, aire=0.18, brillo=1.6, arranque=True):
    """Chillido de bicho pequeño, nada robótico: el tono tiembla (vibrato + deriva al azar), los armónicos se
    abren cuando suena más fuerte, lleva el aire de la respiración y empieza con un crujidito húmedo."""
    rng = np.random.default_rng(semilla)
    n = int(SR * dur)
    tt = np.arange(n) / SR
    f = A.envolvente(n, contorno)
    deriva = A.paso_bajo(rng.normal(0, 1, n), 12)
    deriva = deriva / (np.max(np.abs(deriva)) + 1e-9)
    f = f * (1 + temblor * np.sin(2 * np.pi * vibrato * tt + rng.uniform(0, 6)) + 0.02 * deriva)
    fase = 2 * np.pi * np.cumsum(f) / SR
    env = A.envolvente(n, [(0, 0), (0.07, 1), (0.6, 0.85), (1, 0)])
    env = env * (0.85 + 0.15 * A.paso_bajo(rng.normal(0, 1, n), 30) / 0.3)      # el volumen tampoco es fijo
    onda = np.zeros(n)
    for k in range(1, 7):
        onda += np.sin(k * fase + rng.uniform(0, 6)) * (env ** (0.5 * k)) / k ** brillo
    respiro = A.banda(A.ruido(dur), 1800, 5500) * env * aire
    x = onda * env + respiro
    if arranque:
        x[:int(SR * 0.04)] += crujido(0.04, (180, 260), semilla=semilla + 3)[:int(SR * 0.04)] * 0.25
    return x


def ambiente(k):
    if k == 0:      # "¿mip?": sube como preguntando
        x = chillido(0.2, [(0, 1100), (0.5, 1250), (1, 1650)], semilla=1)
        return final(mezclar((0, x), (0.17, burbujas(0.05, 2, 2) * 0.15)), 0.75)
    if k == 1:      # "pu-pí": dos chillidos, el segundo más agudo
        a = chillido(0.09, [(0, 1250), (1, 1150)], semilla=3, arranque=True)
        b = chillido(0.15, [(0, 1350), (0.4, 1700), (1, 1550)], semilla=4, arranque=False)
        return final(mezclar((0, a), (0.13, b)), 0.75)
    if k == 2:      # ronroneo contento ("brrrr") con un gorgoteo de seta
        x = chillido(0.45, [(0, 820), (0.5, 900), (1, 760)], semilla=5, vibrato=5, aire=0.25, brillo=1.3)
        brr = 0.55 + 0.45 * np.sign(np.sin(2 * np.pi * 26 * A.t(0.45)))
        brr = A.paso_bajo(brr, 120)
        return final(mezclar((0, x * brr), (0.1, burbujas(0.3, 6, 6, 500, 1200) * 0.2)), 0.7)
    # bostezo dormilón que acaba soltando unas esporas
    x = chillido(0.32, [(0, 1300), (0.3, 1100), (1, 700)], semilla=7, vibrato=6, aire=0.3)
    return final(mezclar((0, x), (0.26, puf(0.4, 8) * 0.45)), 0.7)


def herido(k):
    x = chillido(0.2, [(0, 1900 + 200 * k), (0.2, 2300 + 150 * k), (1, 1400)], semilla=20 + k, vibrato=14,
                 temblor=0.05, aire=0.25)
    return final(mezclar((0, chof(0.12, 0.9, 30 + k)), (0.0, x)), 0.9)


def muerte():
    # un quejido largo que cae temblando y se rompe en aire…
    q = chillido(0.85, [(0, 1500), (0.15, 1650), (0.7, 800), (1, 450)], semilla=40, vibrato=11, temblor=0.06, aire=0.35)
    soplo = puf(0.7, 41, 1500)                                       # …se desinfla…
    caida = chof(0.2, 1.3, 42)                                        # …cae blandito…
    esporas = puf(0.6, 43, 2600)                                      # …y suelta sus esporas
    return final(mezclar((0, q), (0.55, soplo * 0.7), (1.15, caida), (1.2, esporas * 0.5)), 0.85)


def paso(k):
    return final(chof(0.07 + 0.01 * (k % 2), 0.8, 60 + k) * np.exp(-A.t(0.08 + 0.01 * (k % 2))[:int(SR * (0.07 + 0.01 * (k % 2)))] * 10), 0.45)


SONIDOS = {f"pequemico_ambiente_{i + 1}": (lambda i=i: ambiente(i)) for i in range(4)}
SONIDOS.update({f"pequemico_herido_{i + 1}": (lambda i=i: herido(i)) for i in range(2)})
SONIDOS["pequemico_muerte"] = muerte
SONIDOS.update({f"pequemico_paso_{i + 1}": (lambda i=i: paso(i)) for i in range(4)})

if __name__ == "__main__":
    salida = sys.argv[1] if len(sys.argv) > 1 else "."
    for nombre, funcion in SONIDOS.items():
        audio = funcion()
        wav = os.path.join(salida, nombre + ".wav")
        wavfile.write(wav, SR, (audio * 32767).astype(np.int16))
        try:
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1", "-c:a", "libvorbis",
                            "-q:a", "5", os.path.join(salida, nombre + ".ogg")], check=True)
            os.remove(wav)
        except (OSError, subprocess.CalledProcessError):
            print("Sin ffmpeg: convierte los .wav a .ogg mono a mano")
