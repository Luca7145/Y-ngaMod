"""Texturas del Anverso (el jefe final): la cara (128x128) y su brillo, la mano (64x64) y su brillo, y el objeto
de la corona rota. Piedra negra agrietada de rojo, como el cielo de la invocación.

    python herramientas/dibujar_anverso.py
"""
import math
import os
import random

from PIL import Image

RAIZ = os.path.join(os.path.dirname(__file__), '..', 'forge-1.20.1-47.4.10-mdk', 'src', 'main', 'resources',
                    'assets', 'yonga', 'textures')
PIEDRA = [(14, 11, 16), (22, 18, 25), (31, 26, 35), (42, 36, 46), (55, 48, 60)]
ROJO = [(120, 10, 24), (200, 24, 40), (255, 70, 70), (255, 170, 150)]
NEGRO = (6, 3, 8)


def piedra(img, x0, y0, w, h, azar, luz=0.5):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            v = luz + azar.uniform(-0.25, 0.25)
            borde = min(x - x0, y - y0, x0 + w - 1 - x, y0 + h - 1 - y)
            if borde == 0:
                v -= 0.2
            i = max(0, min(len(PIEDRA) - 1, int(v * len(PIEDRA))))
            img.putpixel((x, y), PIEDRA[i] + (255,))


def grieta(img, brillo, x, y, pasos, azar, caja, dx=0, dy=1):
    x0, y0, x1, y1 = caja
    for _ in range(pasos):
        if not (x0 <= x < x1 and y0 <= y < y1):
            return
        img.putpixel((x, y), ROJO[1] + (255,))
        brillo.putpixel((x, y), ROJO[2] + (255,))
        # el borde de la grieta, más oscuro
        for ox, oy in ((1, 0), (-1, 0)):
            if x0 <= x + ox < x1 and img.getpixel((x + ox, y))[:3] in PIEDRA:
                img.putpixel((x + ox, y), PIEDRA[0] + (255,))
        x += dx + azar.choice((-1, 0, 0, 1))
        y += dy
        if azar.random() < 0.15:
            dx = azar.choice((-1, 0, 1))


def cara():
    azar = random.Random(11)
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    brillo = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    # la cabeza: todas las caras de la caja (0,0) 24x28x10
    piedra(img, 0, 0, 68, 38, azar, 0.45)
    piedra(img, 10, 10, 24, 28, azar, 0.5)             # delante, algo más clara
    fx, fy = 10, 10
    # cuencas de los ojos y pupilas encendidas
    for ox in (3, 14):
        for y in range(9, 13):
            for x in range(ox, ox + 7):
                if (y == 9 or y == 12) and x in (ox, ox + 6):
                    continue
                img.putpixel((fx + x, fy + y), NEGRO + (255,))
        for x, y in ((ox + 3, 10), (ox + 4, 10), (ox + 3, 11), (ox + 4, 11)):
            img.putpixel((fx + x, fy + y), ROJO[2] + (255,))
            brillo.putpixel((fx + x, fy + y), ROJO[3] + (255,))
        # lágrimas rojas que bajan de cada ojo
        grieta(img, brillo, fx + ox + 2, fy + 13, 7, azar, (fx, fy, fx + 24, fy + 28))
    # pómulos
    for x in list(range(2, 8)) + list(range(16, 22)):
        img.putpixel((fx + x, fy + 15), PIEDRA[3] + (255,))
    # la boca: una raja negra con el fuego dentro
    for x in range(5, 19):
        img.putpixel((fx + x, fy + 21), NEGRO + (255,))
        img.putpixel((fx + x, fy + 22), NEGRO + (255,))
        if 6 <= x <= 17:
            img.putpixel((fx + x, fy + 22), ROJO[1] + (255,))
            brillo.putpixel((fx + x, fy + 22), ROJO[2] + (255,))
    # grietas que bajan de la frente (como las del cielo)
    for x in (4, 11, 19):
        grieta(img, brillo, fx + x, fy, 9 + azar.randint(0, 6), azar, (fx, fy, fx + 24, fy + 28))
    # grietas por los lados y detrás
    for x0, ancho in ((0, 10), (34, 10), (44, 24)):
        for _ in range(2):
            grieta(img, brillo, x0 + azar.randint(1, ancho - 2), 10, 12 + azar.randint(0, 10), azar, (x0, 10, x0 + ancho, 38))
    for _ in range(3):
        grieta(img, brillo, azar.randint(11, 33), 0, 8, azar, (10, 0, 34, 10), dy=1)
    # la nariz, la frente y la barbilla (piedra en relieve)
    piedra(img, 0, 40, 12, 9, azar, 0.6)
    piedra(img, 0, 52, 48, 4, azar, 0.62)
    piedra(img, 0, 58, 30, 4, azar, 0.55)
    # la corona: esquirlas de obsidiana con la punta encendida
    for y in range(14):
        for x in range(72, 80):
            img.putpixel((x, y), (30 + y * 2, 8, 44 + y) + (255,))
    for x in range(72, 80):
        for y in (0, 1, 2):
            img.putpixel((x, y), ROJO[2] + (255,))
            brillo.putpixel((x, y), ROJO[3] + (255,))
    img.save(os.path.join(RAIZ, 'entity', 'anverso.png'))
    brillo.save(os.path.join(RAIZ, 'entity', 'anverso_brillo.png'))
    return img


def mano():
    azar = random.Random(23)
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    brillo = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    piedra(img, 0, 0, 48, 16, azar, 0.5)        # la palma
    piedra(img, 28, 16, 18, 6, azar, 0.5)       # el pulgar
    piedra(img, 0, 16, 22, 12, azar, 0.55)      # los dedos
    for _ in range(4):
        grieta(img, brillo, azar.randint(1, 46), azar.randint(0, 4), 10, azar, (0, 0, 48, 16))
    for x0 in range(0, 22, 2):
        grieta(img, brillo, x0 + 1, 18, 4, azar, (0, 16, 22, 28))
    # las uñas: garras encendidas en la punta de los dedos (la cara de delante del dedo)
    for x in (9, 10):
        for y in range(25, 28):
            img.putpixel((x, y), ROJO[2] + (255,))
            brillo.putpixel((x, y), ROJO[3] + (255,))
    img.save(os.path.join(RAIZ, 'entity', 'anverso_mano.png'))
    brillo.save(os.path.join(RAIZ, 'entity', 'anverso_mano_brillo.png'))


def corona():
    """El objeto: la corona rota (cinco puntas de obsidiana, una partida, con las grietas encendidas)."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    forma = [
        "................",
        "..x.....x.......",
        "..xx...xxx...x..",
        ".xxx..xxxxx.xx..",
        ".xxxx.xxxxx.xxx.",
        ".xxxxxxxxxxxxxx.",
        ".xxxxxxxxxxxxxx.",
        ".bbbbbbbbbbbbbb.",
        ".bbbbbbbbbbbbbb.",
        ".xxxxxxxxxxxxxx.",
        "..xxxxxxxxxxxx..",
        "................",
    ]
    for y, fila in enumerate(forma):
        for x, ch in enumerate(fila):
            if ch == 'x':
                v = 40 + (14 - y) * 3 + (8 if x < 8 else 0)
                img.putpixel((x, y + 2), (v // 2 + 10, 8, v + 14, 255))
            elif ch == 'b':
                img.putpixel((x, y + 2), (ROJO[1] if (x + y) % 3 else ROJO[2]) + (255,))
    for x, y in ((3, 6), (4, 7), (9, 5), (9, 6), (10, 7), (13, 6)):
        img.putpixel((x, y), ROJO[2] + (255,))
    for x, y in ((2, 3), (8, 3), (13, 4)):
        img.putpixel((x, y), ROJO[3] + (255,))
    # contorno
    px = img.load()
    nuevos = []
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and px[nx, ny][3]:
                        nuevos.append((x, y))
                        break
    for x, y in nuevos:
        px[x, y] = (4, 2, 6, 255)
    img.save(os.path.join(RAIZ, 'item', 'corona_anverso.png'))
    return img


if __name__ == '__main__':
    cara()
    mano()
    corona()
    print('Anverso dibujado')
