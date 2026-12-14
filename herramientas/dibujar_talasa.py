"""Dibuja la textura de Tálasa (128x128) y la de lo que le brilla (ojos, manchas y ventosas).
Uso (desde la carpeta del repositorio): python herramientas/dibujar_talasa.py"""
import math, os
from PIL import Image

AQUI = os.path.dirname(os.path.abspath(__file__))
SALIDA = os.path.join(AQUI, '..', 'forge-1.20.1-47.4.10-mdk', 'src', 'main', 'resources', 'assets', 'yonga', 'textures', 'entity')

AGUA = [(6, 10, 20), (10, 18, 32), (16, 28, 46), (24, 42, 64), (34, 60, 84)]
VIENTRE = [(28, 34, 52), (40, 48, 70), (54, 64, 90)]
BRILLO = (43, 212, 200)
OJO = (180, 255, 240)

def ruido(x, y, s):
    n = (x * 374761393 + y * 668265263 + s * 982451653) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 0xFFFF

def agua(x, y, s=1):
    # agua negra con vetas que se mueven (como corrientes)
    v = math.sin(x * 0.35 + math.sin(y * 0.2) * 2.0 + s) * 0.5 + 0.5
    i = 1 + (v > 0.7) + (v > 0.9) - (ruido(x, y, s) < 0.15)
    return AGUA[max(0, min(4, i))]

def caja(p, u, v, w, h, d, cara):
    """Pinta las 6 caras de una caja (u, v, w, h, d) con cara(nombre, x, y, cx, cy) → color (cx, cy: dentro de la cara)."""
    zonas = {
        'arriba': (u + d, v, w, d), 'abajo': (u + d + w, v, w, d),
        'derecha': (u, v + d, d, h), 'frente': (u + d, v + d, w, h),
        'izquierda': (u + d + w, v + d, d, h), 'atras': (u + 2 * d + w, v + d, w, h),
    }
    for nombre, (x0, y0, ancho, alto) in zonas.items():
        for y in range(alto):
            for x in range(ancho):
                c = cara(nombre, x0 + x, y0 + y, x, y, ancho, alto)
                if c is not None:
                    p[x0 + x, y0 + y] = c + (255,)

def main():
    im = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    br = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    p, b = im.load(), br.load()

    # Manto (28x26x28 en 0,0): agua negra con manchas que brillan
    def manto(nombre, x, y, cx, cy, ancho, alto):
        if ruido(cx // 3, cy // 3, 7) > 0.88 and nombre != 'abajo':
            b[x, y] = BRILLO + (255,)
            return (20, 120, 120)
        return agua(x, y, 2)
    caja(p, 0, 0, 28, 26, 28, manto)

    # Cabeza (24x10x24 en 0,56) con los ojos a los lados de delante
    def cabeza(nombre, x, y, cx, cy, ancho, alto):
        if nombre == 'abajo':
            return VIENTRE[1 + (ruido(x, y, 3) > 0.7)]
        if nombre in ('frente', 'derecha', 'izquierda'):
            # un ojo grande en cada lado de delante: en el frente, dos; a los lados, uno
            centros = [(5, 4), (ancho - 6, 4)] if nombre == 'frente' else [(ancho // 4, 4)] if nombre == 'derecha' else [(ancho - ancho // 4 - 1, 4)]
            for (ox, oy) in centros:
                d = math.hypot((cx - ox) / 2.6, (cy - oy) / 2.2)
                if d < 1.0:
                    if abs(cx - ox) < 1 and abs(cy - oy) < 2:
                        return (4, 6, 8)                    # la pupila, una raja
                    b[x, y] = OJO + (255,)
                    return OJO
                if d < 1.35:
                    return (8, 12, 18)
        return agua(x, y, 3)
    caja(p, 0, 56, 24, 10, 24, cabeza)

    # Pico (6x4x6 en 96,56)
    caja(p, 96, 56, 6, 4, 6, lambda n, x, y, cx, cy, a, h: (30, 26, 30) if (cx + cy) % 3 else (54, 48, 52))

    # Tramo de tentáculo (12x12x22 en 0,92): arriba oscuro, abajo con ventosas que brillan un poco
    def tramo(nombre, x, y, cx, cy, ancho, alto):
        if nombre == 'abajo':
            if (cx % 4 in (1, 2)) and (cy % 5 in (1, 2, 3)):
                if (cx % 4 == 1 and cy % 5 == 2):
                    b[x, y] = BRILLO + (200,)
                return (70, 80, 110)
            return VIENTRE[0]
        if nombre in ('derecha', 'izquierda') and cy > alto - 3:
            return VIENTRE[1]
        if ruido(cx // 2, cy // 2, 11) > 0.92:
            b[x, y] = BRILLO + (255,)
            return (20, 120, 120)
        return agua(x, y, 4)
    caja(p, 0, 92, 12, 12, 22, tramo)

    im.save(os.path.join(SALIDA, 'talasa.png'))
    br.save(os.path.join(SALIDA, 'talasa_brillo.png'))

if __name__ == '__main__':
    main()
