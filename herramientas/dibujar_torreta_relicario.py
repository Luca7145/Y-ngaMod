# -*- coding: utf-8 -*-
"""Texturas de la torreta (Ingeniero Maestro) y del relicario (Sacerdote Maestro)."""
import os
from PIL import Image

RAIZ = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'forge-1.20.1-47.4.10-mdk', 'src', 'main',
                    'resources', 'assets', 'yonga', 'textures')

ACERO = [(58, 62, 70), (76, 81, 90), (96, 102, 112), (120, 126, 136), (150, 156, 166)]
LUC = [(99, 49, 1), (143, 69, 0), (209, 130, 56), (247, 149, 57)]
ORO = [(110, 70, 10), (180, 120, 20), (235, 180, 40), (255, 225, 110), (255, 250, 200)]


def lienzo():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def guardar(im, ruta):
    ruta = os.path.join(RAIZ, ruta)
    os.makedirs(os.path.dirname(ruta), exist_ok=True)
    im.save(ruta)


def metal():
    """Plancha de acero con remaches y una franja de lucarita."""
    im = lienzo()
    for y in range(16):
        for x in range(16):
            c = ACERO[2] if (x + y * 3) % 7 else ACERO[1]
            if x in (0, 15) or y in (0, 15):
                c = ACERO[0]
            elif x == 1 or y == 1:
                c = ACERO[3]
            im.putpixel((x, y), c + (255,))
    for y in (6, 7, 8, 9):
        for x in range(1, 15):
            im.putpixel((x, y), LUC[1 if y in (6, 9) else (3 if (x // 2) % 2 else 2)] + (255,))
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        im.putpixel((x, y), ACERO[4] + (255,))
        im.putpixel((x + 1, y + 1), ACERO[0] + (255,))
    return im


def cabeza():
    """Arriba a la izquierda: chapa del cabezal. Arriba a la derecha: el visor. Abajo: el cañón."""
    im = lienzo()
    for y in range(8):
        for x in range(8):
            c = ACERO[3] if y == 0 else ACERO[2] if (x + y) % 5 else ACERO[1]
            if y == 7 or x == 0:
                c = ACERO[0]
            im.putpixel((x, y), c + (255,))
    for y in range(8):
        for x in range(8, 16):
            c = ACERO[1]
            if 1 <= y <= 3 and 9 <= x <= 14:
                c = (40, 10, 5) if y != 2 else LUC[3]
                if y == 2 and x in (11, 12):
                    c = (255, 240, 200)
            im.putpixel((x, y), c + (255,))
    for y in range(8, 16):
        for x in range(16):
            c = ACERO[0] if x % 4 == 0 else ACERO[1]
            if y in (8, 15):
                c = (30, 32, 36)
            im.putpixel((x, y), c + (255,))
    return im


def relicario_objeto():
    """Un relicario de oro con una gema de lucarita y una cadenita."""
    im = lienzo()
    forma = [
        "......c..c......",
        ".....c....c.....",
        "......c..c......",
        ".......cc.......",
        "......oOOo......",
        ".....oOhhOo.....",
        "....oOhLLhOo....",
        "....OhLllLhO....",
        "....OhLlgLhO....",
        "....OhLllLhO....",
        "....oOhLLhOo....",
        ".....oOhhOo.....",
        "......oOOo......",
        ".......oo.......",
        "................",
        "................",
    ]
    col = {'c': ORO[1], 'o': ORO[0], 'O': ORO[2], 'h': ORO[3], 'L': LUC[1], 'l': LUC[2], 'g': LUC[3]}
    for y, fila in enumerate(forma):
        for x, ch in enumerate(fila):
            if ch in col:
                im.putpixel((x, y), col[ch] + (255,))
    im.putpixel((7, 7), (255, 240, 200, 255))
    return im


def relicario_pin():
    """Textura del pin en el pecho (caja de 3x3x1, como la de los medallones)."""
    im = lienzo()
    for y in range(5):
        for x in range(8):
            im.putpixel((x, y), ORO[1] + (255,))
    # la cara de delante (1,1)-(3,3)
    for y in range(1, 4):
        for x in range(1, 4):
            im.putpixel((x, y), ORO[2] + (255,))
    im.putpixel((2, 2), LUC[3] + (255,))
    im.putpixel((1, 1), ORO[4] + (255,))
    return im


guardar(metal(), 'block/torreta_metal.png')
guardar(cabeza(), 'block/torreta_cabeza.png')
guardar(relicario_objeto(), 'item/relicario.png')
guardar(relicario_pin(), 'entity/relicario.png')
print('ok')
