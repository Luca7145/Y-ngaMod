"""Dibuja la textura del muerdeolas (32x32) y la de sus ojos brillantes.
Uso (desde la carpeta del repositorio): python herramientas/dibujar_muerdeolas.py"""
import os
from PIL import Image

AQUI = os.path.dirname(os.path.abspath(__file__))
SALIDA = os.path.join(AQUI, '..', 'forge-1.20.1-47.4.10-mdk', 'src', 'main', 'resources', 'assets', 'yonga', 'textures', 'entity')

OSCURO = [(22, 16, 30), (32, 22, 44), (44, 30, 60), (60, 40, 82)]
VIENTRE = [(92, 14, 26), (120, 22, 34), (146, 34, 44)]
ALETA = [(70, 30, 110), (96, 46, 140), (124, 66, 170)]
DIENTE = (236, 230, 214)
BOCA = (70, 8, 18)

def ruido(x, y, s):
    n = (x * 374761393 + y * 668265263 + s * 982451653) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 0xFFFF

def main():
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    p = im.load()

    def rect(x0, y0, x1, y1, f):
        for y in range(y0, y1):
            for x in range(x0, x1):
                p[x, y] = f(x, y) + (255,)

    escamas = lambda x, y: OSCURO[1 + (ruido(x, y, 1) > 0.6) + ((x + y) % 3 == 0 and ruido(x, y, 2) > 0.5)]
    # Cuerpo (3x5x6 en 0,0): arriba, abajo y lados (con el vientre rojo en la parte baja)
    rect(6, 0, 9, 6, escamas)
    rect(9, 0, 12, 6, lambda x, y: VIENTRE[1 + (ruido(x, y, 3) > 0.6)])
    rect(0, 6, 18, 11, lambda x, y: VIENTRE[(ruido(x, y, 4) > 0.5) + 1] if y >= 9 else escamas(x, y))
    for x in (1, 3, 10, 12):                      # rayas moradas en los costados
        p[x, 7] = OSCURO[3] + (255,)
    # Cabeza (3x3x3 en 0,11)
    rect(3, 11, 6, 14, escamas)
    rect(6, 11, 9, 14, lambda x, y: BOCA)         # paladar (se ve al abrir la boca)
    rect(0, 14, 12, 17, escamas)
    for x in range(0, 12):                        # dientes de arriba, en la fila de abajo de la cabeza
        if x % 2 == 0: p[x, 16] = DIENTE + (255,)
    p[1, 15] = (10, 6, 10, 255); p[7, 15] = (10, 6, 10, 255)   # ojos (los brillos van en la otra textura)
    # Mandíbula (3x2x3 en 12,11)
    rect(15, 11, 18, 14, lambda x, y: BOCA)       # lengua / dentro
    for x in range(15, 18):
        p[x, 11] = DIENTE + (255,)
    rect(18, 11, 21, 14, lambda x, y: VIENTRE[0])
    rect(12, 14, 24, 16, lambda x, y: VIENTRE[1] if y == 15 else escamas(x, y))
    for x in range(12, 24):                       # dientes de abajo
        if x % 2 == 1: p[x, 14] = DIENTE + (255,)
    # Cola (0x5x4 en 18,0): lados en y 4..9
    rect(18, 4, 26, 9, lambda x, y: ALETA[(ruido(x, y, 5) > 0.5) + ((y - 4) in (0, 4))])
    # Aleta dorsal (0x2x4 en 0,17) y aletillas (0x1x2 en 8,17)
    rect(0, 21, 8, 23, lambda x, y: ALETA[1 + (y == 21)])
    rect(8, 19, 12, 20, lambda x, y: ALETA[2])
    im.save(os.path.join(SALIDA, 'muerdeolas.png'))

    ojos = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    o = ojos.load()
    o[1, 15] = (255, 60, 90, 255)
    o[7, 15] = (255, 60, 90, 255)
    ojos.save(os.path.join(SALIDA, 'muerdeolas_ojos.png'))

if __name__ == '__main__':
    main()
