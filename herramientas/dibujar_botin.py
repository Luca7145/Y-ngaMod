"""Texturas (16x16) del botín: dardos, cerbatana, hebra de barba, muerdeolas (crudo/asado), diente y las piezas de los
jefes. Estilo vanilla: rampas de 4-5 tonos con luz desde arriba a la izquierda y contorno oscuro."""
import math
import os
from PIL import Image

SALIDA = os.path.join(os.path.dirname(__file__), '..', 'forge-1.20.1-47.4.10-mdk', 'src', 'main', 'resources',
                      'assets', 'yonga', 'textures', 'item')
LUZ = (-0.55, -0.65, 0.52)


def lienzo():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def pon(img, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16 and c is not None:
        img.putpixel((x, y), tuple(c[:3]) + ((c[3],) if len(c) > 3 else (255,)))


def oscuro(c, f):
    return tuple(max(0, int(v * f)) for v in c[:3])


def rampa(ramp, t):
    """t en 0..1 (0 = sombra, 1 = brillo)."""
    t = min(0.999, max(0.0, t))
    return ramp[int(t * len(ramp))]


def contorno(img, f=0.32, diagonal=False):
    """Contorno oscuro por fuera: cada hueco que toca la figura toma el tono de su vecino, muy oscurecido."""
    px = img.load()
    nuevos = []
    vec = [(1, 0), (-1, 0), (0, 1), (0, -1)] + ([(1, 1), (-1, -1), (1, -1), (-1, 1)] if diagonal else [])
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0:
                for dx, dy in vec:
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and px[nx, ny][3] > 0:
                        nuevos.append((x, y, oscuro(px[nx, ny], f)))
                        break
    for x, y, c in nuevos:
        pon(img, x, y, c)


def rejilla(img, filas, paleta):
    for y, fila in enumerate(filas):
        for x, ch in enumerate(fila):
            if ch in paleta:
                pon(img, x, y, paleta[ch])


def esfera(img, cx, cy, r, ramp, brillo=None, borde=None):
    for y in range(16):
        for x in range(16):
            dx, dy = (x + .5 - cx) / r, (y + .5 - cy) / r
            d2 = dx * dx + dy * dy
            if d2 <= 1:
                dz = math.sqrt(1 - d2)
                i = max(0, dx * LUZ[0] + dy * LUZ[1] + dz * LUZ[2])
                c = rampa(ramp, i)
                if borde and d2 > 0.72 and dx + dy > 0.2:
                    c = borde
                pon(img, x, y, c)
    if brillo:
        for x, y in brillo:
            pon(img, x, y, (255, 255, 255))


# ------------------------------------------------------------------ dardos
MADERA = [(92, 62, 34), (128, 90, 52), (164, 120, 72), (196, 152, 98)]
PELUSA = [(176, 160, 128), (214, 202, 172), (240, 232, 210), (255, 252, 240)]


def dardo(veneno):
    """Dardo de cerbatana: penacho de pelusa (como los de verdad), caña fina y punta untada con su veneno."""
    img = lienzo()
    ramp_v = [oscuro(veneno, .55), veneno, tuple(min(255, int(v * 1.25 + 30)) for v in veneno)]
    # caña (2 px en diagonal: luz arriba, sombra abajo)
    for i in range(8):
        x, y = 5 + i, 10 - i
        pon(img, x, y, MADERA[2] if i % 3 else MADERA[3])
        pon(img, x, y + 1, MADERA[1])
    # punta de hueso afilada con el veneno
    for x, y, c in [(13, 3, ramp_v[1]), (12, 3, ramp_v[0]), (13, 2, ramp_v[2]), (14, 2, (226, 222, 205)),
                    (14, 1, (245, 242, 230)), (13, 4, ramp_v[0]), (12, 4, MADERA[1])]:
        pon(img, x, y, c)
    pon(img, 11, 6, ramp_v[1])                                   # gota que resbala
    # penacho cónico de pelusa
    cono = ["....b",
            "..bcb",
            ".bcdcb",
            "acddc.",
            "bccdb.",
            "abcb..",
            ".a.a.."]
    for j, fila in enumerate(cono):
        for i, ch in enumerate(fila):
            if ch in 'abcd':
                pon(img, 0 + i, 8 + j, PELUSA['abcd'.index(ch)])
    pon(img, 5, 10, (150, 40, 40))                               # hilo rojo atando el penacho
    pon(img, 4, 11, (110, 28, 28))
    contorno(img)
    return img


# ------------------------------------------------------------------ cerbatana
CANA = [(70, 88, 34), (98, 122, 48), (130, 156, 66), (168, 190, 98), (206, 220, 140)]


def cerbatana():
    img = lienzo()
    for i in range(13):
        x, y = 1 + i, 14 - i
        pon(img, x, y - 1, CANA[3] if i % 4 else CANA[4])          # brillo
        pon(img, x, y, CANA[2])
        pon(img, x + 1, y, CANA[1])
        pon(img, x + 1, y + 1, CANA[0]) if i < 12 else None
    for i in (2, 6, 10):                                         # nudos del bambú
        x, y = 1 + i, 14 - i
        for d in [(0, -1), (0, 0), (1, 0), (1, 1)]:
            pon(img, x + d[0], y + d[1], CANA[0] if d != (0, -1) else CANA[2])
    # boquilla oscura arriba
    for x, y, c in [(14, 0, (30, 24, 16)), (14, 1, (52, 40, 26)), (15, 1, (30, 24, 16)), (13, 1, (70, 56, 36))]:
        pon(img, x, y, c)
    # vendaje de tela del duende, a rayas
    for k, (x, y) in enumerate([(3, 11), (4, 11), (4, 12), (5, 12), (3, 12), (5, 10), (4, 10)]):
        pon(img, x, y, (186, 46, 42) if k % 2 else (230, 196, 70))
    # colgante: cordel y cuenta
    for x, y in [(6, 12), (6, 13), (7, 14)]:
        pon(img, x, y, (200, 190, 160))
    pon(img, 7, 15, (60, 140, 160))
    contorno(img)
    return img


# ------------------------------------------------------------------ hebra de barba
CANA_BL = [(150, 150, 166), (196, 196, 210), (228, 228, 238), (250, 250, 255)]


def hebra():
    """Un mechón ondulado de barba blanca, atado arriba con la cinta roja del gorro de gnomo."""
    img = lienzo()
    dibujo = [
        "................",
        "...rr.....rr....",
        "..rRRr...rRRr...",
        "...rRRkkkRRr....",
        "....rkRRRkr.....",
        ".....WHLLM......",
        "....WHWLMLM.....",
        "....WWLHLMMD....",
        ".....WHLLMLD....",
        "......WWHLMMD...",
        "......WHWLLMD...",
        ".....WWHLMLD....",
        "....WHLLMMD.....",
        "...WHLMMD.WL....",
        "...WL.LMD..WM...",
        "....W...M...M...",
    ]
    rejilla(img, dibujo, {'r': (232, 74, 62), 'R': (178, 40, 38), 'k': (118, 22, 22),
                          'H': (255, 255, 255), 'W': (238, 238, 246), 'L': (206, 206, 218),
                          'M': (166, 166, 184), 'D': (124, 124, 144)})
    contorno(img)
    return img


def rejilla_off(img, filas, paleta, ox, oy):
    for y, fila in enumerate(filas):
        for x, ch in enumerate(fila):
            if ch in paleta:
                pon(img, x + ox, y + oy, paleta[ch])


# ------------------------------------------------------------------ muerdeolas
def pez(lomo, cuerpo, vientre, aleta, asado=False):
    """Pez con forma de piraña: cuerpo alto, mandíbula de abajo adelantada con dientes, escamas y aletas."""
    img = lienzo()
    forma = [
        "......aa........",
        ".....aaLL.......",
        "....LLLLLL......",
        "a..LLLLLLLLL....",
        "aaLLLLLLLLLLL...",
        "aaLCCCCCCCCCLL..",
        ".aCCCCCCCCCCCEL.",
        ".aCCCCCCCCCCCCdd",
        "aaVVCCCCCCCCCCtd",
        "aaVVVVVVVVVVVtt.",
        "a..VVVVVVVVVVt..",
        "....VVVVVVVaa...",
        ".....aaVVV.a....",
    ]
    pal = {'L': lomo, 'C': cuerpo, 'V': vientre, 'a': aleta,
           'E': (250, 214, 40) if not asado else (230, 230, 220),
           'd': (60, 22, 22) if not asado else (70, 40, 20),
           't': (244, 240, 226)}
    rejilla_off(img, forma, pal, 0, 2)
    # escamas: puntitos en zigzag
    for y in range(7, 11):
        if y % 2:
            continue
        for x in range(4 + (y // 2 % 2) * 2, 12, 4):
            px = img.getpixel((x, y))
            if px[3] and px[:3] == cuerpo[:3]:
                pon(img, x, y, oscuro(cuerpo, .85))
                pon(img, x + 1, y + 1, oscuro(cuerpo, .85)) if img.getpixel((x + 1, y + 1))[:3] == cuerpo[:3] else None
    # brillo del lomo
    for x in range(5, 10):
        pon(img, x, 5, tuple(min(255, int(v * 1.25 + 15)) for v in lomo))
    if asado:                                                  # marcas de la parrilla
        for x0 in (4, 7, 10):
            for k in range(4):
                pon(img, x0 + k // 2, 5 + k * 2 - k // 2, (60, 30, 12))
    else:
        pon(img, 13, 7, (40, 20, 10))                          # pupila
        pon(img, 12, 7, (255, 250, 200))
    contorno(img)
    return img


# ------------------------------------------------------------------ diente
HUESO = [(150, 136, 108), (196, 184, 152), (226, 218, 192), (246, 242, 226), (255, 255, 250)]


def diente():
    """Colmillo curvo, afilado como una sierra por dentro, con la raíz aún roja."""
    img = lienzo()
    for y in range(1, 14):
        t = (y - 1) / 12
        ancho = 0.6 + 3.4 * t
        centro = 9.5 - 3.2 * math.sin(t * math.pi * 0.55)
        for x in range(16):
            u = (x + .5 - centro) / ancho
            if -1 <= u <= 1:
                pon(img, x, y, rampa(HUESO, 0.85 - 0.5 * u - 0.15 * t))
    for x, y in [(8, 7), (7, 9), (6, 11)]:                      # dientecillos de sierra
        pon(img, x - 1, y, HUESO[3])
    for x in range(4, 12):                                      # raíz
        if img.getpixel((x, 13))[3]:
            pon(img, x, 14, (128, 34, 34) if x % 3 else (170, 52, 48))
    pon(img, 9, 2, HUESO[4])
    pon(img, 9, 3, HUESO[4])
    contorno(img)
    return img


# ------------------------------------------------------------------ pluma celestial
CIELO = [(70, 120, 200), (110, 170, 235), (160, 210, 250), (210, 238, 255), (250, 254, 255)]


def pluma():
    img = lienzo()
    for y in range(16):
        for x in range(16):
            # eje a lo largo de la diagonal (abajo-izq -> arriba-der)
            v = (x - (15 - y)) / 2.0                             # de lado
            u = (x + (15 - y)) / 2.0                             # a lo largo
            if 2.5 < u < 14.8:
                t = (u - 2.5) / 12.3
                semi = 3.2 * math.sin(math.pi * min(1, t * 1.15)) ** 0.8
                if abs(v) <= semi:
                    barbas = (int(u - abs(v) * 0.9) % 4 == 0) and abs(v) > 0.8   # el peinado de las barbas
                    i = 0.8 - 0.4 * (v / max(semi, .1)) - (0.2 if barbas else 0)
                    pon(img, x, y, rampa(CIELO, i))
    for i in range(13):                                         # raquis
        pon(img, 2 + i, 13 - i, CIELO[4])
    for x, y in [(1, 14), (2, 14), (1, 13)]:                    # cálamo dorado
        pon(img, x, y, (232, 192, 80))
    contorno(img, .4)
    for x, y in [(3, 3), (13, 12), (2, 7)]:                     # destellos
        pon(img, x, y, (255, 255, 255))
    for x, y in [(3, 2), (3, 4), (2, 3), (4, 3)]:
        pon(img, x, y, (180, 220, 255))
    return img


# ------------------------------------------------------------------ corazón de brasas
ROCA = [(36, 20, 18), (62, 34, 26), (90, 50, 34), (120, 70, 44)]
LAVA = [(170, 40, 10), (230, 90, 20), (255, 150, 40), (255, 214, 110), (255, 248, 200)]


def corazon():
    img = lienzo()
    forma = [
        "..xxx...xxx..",
        ".xxxxx.xxxxx.",
        "xxxxxxxxxxxxx",
        "xxxxxxxxxxxxx",
        "xxxxxxxxxxxxx",
        ".xxxxxxxxxxx.",
        "..xxxxxxxxx..",
        "...xxxxxxx...",
        "....xxxxx....",
        ".....xxx.....",
        "......x......",
    ]
    for j, fila in enumerate(forma):
        for i, ch in enumerate(fila):
            if ch == 'x':
                x, y = i + 1, j + 3
                # volumen: dos lóbulos y la punta
                cx = 4.5 if i < 6.5 else 9.5
                dx, dy = (i + .5 - cx) / 4, (j + .5 - 3) / 6
                luz = 0.65 - 0.5 * dx - 0.45 * dy
                pon(img, x, y, rampa(ROCA, luz))
    # grietas de lava (la brasa por dentro)
    grietas = [(5, 5), (6, 6), (6, 7), (7, 8), (8, 8), (9, 7), (10, 6), (7, 9), (7, 10), (8, 11), (4, 8), (5, 8),
               (11, 9), (10, 9), (6, 12), (11, 5), (3, 6)]
    for k, (x, y) in enumerate(grietas):
        pon(img, x, y, LAVA[2 + (k % 3 == 0)])
    for x, y in [(6, 7), (7, 8), (7, 9)]:
        pon(img, x, y, LAVA[4])
    for x, y in [(2, 5), (3, 4), (4, 4)]:                        # brillo de la costra
        pon(img, x, y, (150, 96, 64))
    contorno(img, .45)
    for x, y in [(12, 1), (13, 0), (2, 1)]:                      # chispas
        pon(img, x, y, LAVA[3])
    return img


# ------------------------------------------------------------------ sello de oro
ORO = [(112, 70, 16), (164, 108, 24), (214, 158, 40), (246, 202, 72), (255, 236, 150), (255, 252, 220)]


def sello():
    img = lienzo()
    for y in range(16):
        for x in range(16):
            dx, dy = x + .5 - 8, y + .5 - 8
            r = math.hypot(dx, dy)
            if r <= 7.2:
                if r > 5.6:                                      # canto en relieve
                    i = 0.55 - 0.45 * (dx + dy) / r
                else:                                            # cara hundida
                    i = 0.45 + 0.30 * (dx + dy) / 7
                pon(img, x, y, rampa(ORO, i))
    # corona y el rey de arenisca grabados en relieve
    emblema = [".k.k.k.",
               ".kkkkk.",
               "..kkk..",
               ".k...k.",
               "..kkk..",
               "...k...",
               ".kkkkk."]
    for j, fila in enumerate(emblema):
        for i, ch in enumerate(fila):
            if ch == 'k':
                pon(img, i + 4, j + 4, ORO[4])
                pon(img, i + 5, j + 5, ORO[1]) if img.getpixel((i + 5, j + 5))[:3] != ORO[4][:3] else None
    pon(img, 4, 3, ORO[5])
    pon(img, 3, 4, ORO[5])
    contorno(img, .4)
    return img


# ------------------------------------------------------------------ perla negra
PERLA = [(14, 8, 22), (30, 18, 44), (50, 30, 72), (78, 52, 108), (120, 96, 160), (190, 170, 230)]


def perla():
    img = lienzo()
    esfera(img, 8, 8.5, 6.2, PERLA)
    # irisado de borde (verde agua abajo a la derecha, como las perlas de Tahití)
    for y in range(16):
        for x in range(16):
            dx, dy = (x + .5 - 8) / 6.2, (y + .5 - 8.5) / 6.2
            d = math.hypot(dx, dy)
            if 0.86 < d <= 1 and dx + dy > 0.9:
                pon(img, x, y, (44, 92, 104))
            if 0.82 < d <= 1 and dx + dy < -0.9:
                pon(img, x, y, (120, 70, 150))
    for x, y in [(5, 5), (6, 5), (5, 6)]:
        pon(img, x, y, (255, 255, 255))
    pon(img, 7, 6, (210, 200, 240))
    pon(img, 10, 11, (140, 210, 210))
    contorno(img, .5)
    return img


# ------------------------------------------------------------------ ala de gárgola
PIEDRA = [(58, 56, 66), (82, 80, 92), (108, 106, 118), (136, 134, 146), (166, 164, 176), (196, 194, 204)]


def _dentro(pol, x, y):
    dentro = False
    for i in range(len(pol)):
        (x1, y1), (x2, y2) = pol[i], pol[(i + 1) % len(pol)]
        if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
            dentro = not dentro
    return dentro


def _linea(img, a, b, c):
    n = int(max(abs(b[0] - a[0]), abs(b[1] - a[1]))) + 1
    for k in range(n):
        t = k / max(1, n - 1)
        pon(img, int(round(a[0] + (b[0] - a[0]) * t)), int(round(a[1] + (b[1] - a[1]) * t)), c)


def ala():
    """Ala de murciélago de piedra: brazo arriba con su garra, tres dedos y la membrana festoneada entre ellos."""
    img = lienzo()
    brazo = {2: 2, 3: 2, 4: 3, 5: 3, 6: 4, 7: 4, 8: 4, 9: 5, 10: 5, 11: 5, 12: 6, 13: 6, 14: 7}       # x -> y
    dedo1 = [(2, 3), (2, 4), (1, 5), (1, 6), (1, 7), (1, 8), (1, 9), (1, 10), (1, 11)]
    dedo2 = [(3, 4), (3, 5), (4, 6), (4, 7), (4, 8), (5, 9), (5, 10), (5, 11), (5, 12), (6, 13), (6, 14)]
    dedo3 = [(4, 4), (5, 5), (6, 6), (7, 7), (8, 8), (9, 9), (10, 10), (11, 11), (12, 12)]
    x1 = {y: x for x, y in dedo1}
    x2 = {y: x for x, y in dedo2}
    x3 = {y: x for x, y in dedo3}
    membrana = set()
    for y in range(4, 16):
        # entre el dedo 1 y el 2 (festón hasta la fila 10-11)
        for x in range(x1.get(y, 99) + 1, x2.get(y, -1)):
            if y <= (11 if x >= 4 else 10):
                membrana.add((x, y))
        # entre el dedo 2 y el 3
        fondo23 = {6: 13, 7: 12, 8: 11, 9: 11, 10: 11}
        for x in range(x2.get(y, 99) + 1, x3.get(y, -1)):
            if y <= fondo23.get(x, 0):
                membrana.add((x, y))
        # entre el dedo 3 y el brazo / el cuerpo
        for x in range(x3.get(y, 99) + 1 if y in x3 else 99, 15):
            if x in brazo and y > brazo[x] and y <= {11: 10, 12: 9, 13: 9, 14: 8}.get(x, 15):
                membrana.add((x, y))
    for x, y in membrana:
        t = 0.85 - 0.07 * (y - brazo.get(x, 3))
        if (x + 1, y) in dedo2 or (x + 1, y) in dedo3 or (x + 1, y) in dedo1:
            t -= 0.2                                            # pliegue junto a cada dedo
        pon(img, x, y, rampa(PIEDRA[0:3], t + 0.1))
    for dedo in (dedo1, dedo2, dedo3):
        for k, (x, y) in enumerate(dedo):
            pon(img, x, y, PIEDRA[4] if k < len(dedo) - 1 else PIEDRA[3])
    for x, y in brazo.items():
        pon(img, x, y, PIEDRA[5])
        if x > 4 and (x, y + 1) not in dedo3:
            pon(img, x, y + 1, PIEDRA[3])
    pon(img, 2, 1, (60, 52, 58))                                # garra
    pon(img, 1, 0, (40, 34, 40))
    for x, y in [(8, 7), (9, 7), (11, 9), (3, 8)]:              # grietas de la piedra
        if (x, y) in membrana:
            pon(img, x, y, PIEDRA[0])
    contorno(img, .4)
    return img


# ------------------------------------------------------------------ flecha celestial
BLAZE = [(150, 70, 10), (214, 128, 20), (250, 190, 50), (255, 236, 130)]
LLOROSA = [(22, 6, 40), (60, 16, 100), (120, 40, 190), (190, 110, 255)]


def flecha_celestial():
    """Como la flecha de vanilla: punta de obsidiana llorosa, vara de blaze y la pluma celestial de cola."""
    img = lienzo()
    for i in range(9):                                          # vara de blaze
        x, y = 4 + i, 11 - i
        pon(img, x, y, BLAZE[3] if i % 3 == 0 else BLAZE[2])
        pon(img, x, y + 1, BLAZE[1])
    punta = ["..dc",
             ".dcb",
             "dcba",
             ".ba."]
    rejilla_off(img, punta, {'a': LLOROSA[0], 'b': LLOROSA[1], 'c': LLOROSA[2], 'd': LLOROSA[3]}, 11, 1)
    pon(img, 14, 1, (255, 255, 255))
    pon(img, 13, 5, LLOROSA[3])                                 # lágrima
    cola = ["...c",
            "..cbd",
            ".cbdb",
            "cbdb.",
            "bdb..",
            ".b..."]
    rejilla_off(img, cola, {'b': CIELO[1], 'c': CIELO[3], 'd': CIELO[4]}, 0, 9)
    contorno(img, .35)
    for x, y in [(6, 4), (2, 6)]:                              # destellos
        pon(img, x, y, (230, 245, 255))
    return img


# ------------------------------------------------------------------ perla del abismo
def perla_abismo():
    """La perla negra hecha perla de Ender: negra con un remolino verde abisal dentro."""
    img = lienzo()
    esfera(img, 8, 8, 6.4, PERLA[:5])
    remolino = [(6, 7), (7, 6), (8, 6), (9, 7), (9, 8), (8, 9), (7, 9), (6, 8), (10, 6), (11, 7), (5, 9), (5, 10), (11, 10)]
    for k, (x, y) in enumerate(remolino):
        pon(img, x, y, (40, 170, 150) if k < 8 else (24, 110, 104))
    pon(img, 7, 7, (150, 255, 220))
    pon(img, 8, 8, (90, 220, 190))
    for x, y in [(5, 4), (4, 5), (5, 5)]:
        pon(img, x, y, (220, 210, 255))
    contorno(img, .5)
    return img


# ------------------------------------------------------------------ horno de brasas (bloque)
NEGRA = [(22, 18, 24), (36, 30, 38), (50, 43, 52), (64, 56, 66), (80, 72, 82)]


def _ladrillos(img, semilla=0):
    import random
    r = random.Random(semilla)
    for y in range(16):
        fila = y // 4
        for x in range(16):
            junta = (y % 4 == 3) or ((x + (fila % 2) * 4) % 8 == 7)
            if junta:
                pon(img, x, y, NEGRA[0])
            else:
                borde_luz = (y % 4 == 0) or ((x + (fila % 2) * 4) % 8 == 0)
                c = NEGRA[3] if borde_luz else NEGRA[2 if r.random() < 0.75 else 1]
                pon(img, x, y, c)


def _grietas(img, puntos, color):
    for x, y in puntos:
        pon(img, x, y, color)


def horno_lado():
    img = lienzo()
    _ladrillos(img, 1)
    _grietas(img, [(3, 5), (4, 6), (11, 9), (12, 9), (6, 13)], (120, 40, 14))
    return img


def horno_arriba():
    img = lienzo()
    _ladrillos(img, 2)
    for y in range(4, 12):
        for x in range(4, 12):
            borde = x in (4, 11) or y in (4, 11)
            if borde:
                pon(img, x, y, NEGRA[4])
            elif x % 2 == 1:
                pon(img, x, y, LAVA[2] if 6 <= y <= 9 and 6 <= x <= 9 else LAVA[1])
            else:
                pon(img, x, y, (30, 14, 10))
    return img


def horno_frente(encendido):
    img = lienzo()
    _ladrillos(img, 3)
    # marco de la boca
    for y in range(8, 15):
        for x in range(3, 13):
            if x in (3, 12) or y in (8, 14):
                pon(img, x, y, NEGRA[4])
            else:
                if encendido:
                    t = 1 - (y - 9) / 6 + (0.15 if (x * 7 + y) % 3 == 0 else 0)
                    pon(img, x, y, rampa(LAVA, t * 0.9))
                else:
                    pon(img, x, y, (28, 14, 12) if (x + y) % 3 else (70, 22, 12))
    for x in (5, 7, 9):                                         # barrotes de la rejilla
        for y in range(9, 14):
            pon(img, x, y, NEGRA[1])
    # el corazón grabado encima de la boca
    corazon_px = [(6, 3), (7, 3), (9, 3), (10, 3), (5, 4), (6, 4), (7, 4), (8, 4), (9, 4), (10, 4), (11, 4),
                  (6, 5), (7, 5), (8, 5), (9, 5), (10, 5), (7, 6), (8, 6), (9, 6), (8, 7)]
    for x, y in corazon_px:
        pon(img, x - 0, y - 1, LAVA[2] if encendido else (110, 36, 18))
    if encendido:
        pon(img, 6, 2, LAVA[4])
    return img


# ------------------------------------------------------------------ bloque de lucarita y exhibidor (bloques)
LUCA = [(99, 49, 1), (143, 69, 0), (186, 108, 40), (209, 130, 56), (247, 149, 57), (252, 214, 170)]
ORO_B = [(120, 80, 20), (190, 140, 40), (240, 200, 80), (255, 240, 160)]


def bloque_lucarita():
    """Como los bloques de metal/gema de vanilla: marco con bisel y la gema tallada en facetas."""
    img = lienzo()
    for y in range(16):
        for x in range(16):
            borde = min(x, y, 15 - x, 15 - y)
            if borde == 0:
                c = LUCA[4] if (x == 0 or y == 0) else LUCA[0]
            elif borde == 1:
                c = LUCA[5] if (x == 1 or y == 1) and x < 15 and y < 15 else LUCA[1]
            else:
                # facetas: rombos alrededor del centro
                u, v = abs(x - 7.5), abs(y - 7.5)
                d = u + v
                if d < 3:
                    c = LUCA[5] if x + y < 15 else LUCA[4]
                elif d < 6:
                    c = LUCA[4] if (x < 8) == (y < 8) else LUCA[3]
                else:
                    c = LUCA[3] if x + y < 15 else LUCA[2]
            pon(img, x, y, c)
    for x, y in [(4, 4), (11, 11)]:
        pon(img, x, y, (150, 26, 34))
    for x, y in [(11, 4), (4, 11)]:
        pon(img, x, y, (41, 67, 150))
    pon(img, 6, 6, (255, 250, 235))
    return img


def exhibidor_lado():
    img = lienzo()
    for y in range(16):
        for x in range(16):
            if y in (0, 15):
                c = ORO_B[2] if y == 0 else ORO_B[0]
            elif y in (1, 14):
                c = ORO_B[1]
            else:
                c = LUCA[3] if (x // 4 + y // 4) % 2 == 0 else LUCA[2]
                if y == 2:
                    c = LUCA[5]
                if y == 13:
                    c = LUCA[1]
            pon(img, x, y, c)
    for x in range(2, 16, 4):                                  # remaches de oro
        pon(img, x, 7, ORO_B[3])
        pon(img, x, 8, ORO_B[1])
    return img


def exhibidor_arriba():
    img = lienzo()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if min(x, y, 15 - x, 15 - y) == 0:
                c = ORO_B[1]
            elif r < 3.2:
                c = (40, 14, 30) if r < 2.2 else (90, 30, 60)       # el hueco donde se pone el trofeo
            elif r < 4.4:
                c = ORO_B[2] if x + y < 15 else ORO_B[1]
            else:
                c = LUCA[4] if (x + y) % 5 else LUCA[3]
            pon(img, x, y, c)
    return img


def exhibidor_columna():
    img = lienzo()
    for y in range(16):
        for x in range(16):
            estria = x % 4
            c = [LUCA[2], LUCA[4], LUCA[5], LUCA[3]][estria]
            if y in (0, 15):
                c = ORO_B[1]
            pon(img, x, y, c)
    return img


# ------------------------------------------------------------------ yelmo de astas (capa de armadura) y hebra
HUESO_Y = [(120, 100, 74), (168, 150, 116), (206, 192, 160), (232, 222, 196), (248, 242, 226)]
CUERO = [(70, 42, 22), (104, 66, 36), (136, 92, 54)]


def yelmo_astas():
    """Capa 1 de armadura (64x32): un cráneo de ciervo a modo de máscara. Tapa frente y ojos; boca y mejillas al aire."""
    import random
    r = random.Random(3)
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))

    def hueso(x, y, luz=0.6):
        pon64(img, x, y, rampa(HUESO_Y, luz + r.uniform(-0.12, 0.12)))

    # arriba (8,0)-(16,8): cráneo con la sutura y la base (roseta) de cada asta
    for y in range(8):
        for x in range(8):
            hueso(8 + x, y, 0.75 - y * 0.03)
    for y in range(8):
        pon64(img, 12, y, HUESO_Y[1])
    for cx in (9, 14):
        for dx, dy in [(0, 0), (1, 0), (0, 1), (1, 1)]:
            pon64(img, cx + dx - (1 if cx > 12 else 0), 1 + dy, (96, 70, 46))
    # delante (8,8)-(16,16): frente, cuencas de los ojos y el hueso de la nariz
    cara = ["HHHHHHHH",
            "HhHHHHhH",
            "HhhHHhhH",
            "HooHHooH",
            "hoohhooh",
            "..hHHh..",
            "...HH...",
            "...hh..."]
    for y, fila in enumerate(cara):
        for x, ch in enumerate(fila):
            if ch == 'H':
                hueso(8 + x, 8 + y, 0.72)
            elif ch == 'h':
                hueso(8 + x, 8 + y, 0.4)
            elif ch == 'o':
                pon64(img, 8 + x, 8 + y, (34, 22, 18))
    # lados (0,8) y (16,8) y detrás (24,8): hueso arriba, la correa de cuero y lo demás al aire
    for ox in (0, 16, 24):
        for x in range(8):
            for y in range(4):
                hueso(ox + x, 8 + y, 0.62 - y * 0.06)
            pon64(img, ox + x, 12, CUERO[1] if x % 3 else CUERO[2])
            pon64(img, ox + x, 13, CUERO[0])
    for dx, dy in [(3, 12), (4, 12), (3, 13), (4, 13), (3, 14), (4, 15)]:      # el nudo, detrás
        pon64(img, 24 + dx, dy, CUERO[2] if dy == 12 else CUERO[1])
    return img


def pon64(img, x, y, c):
    img.putpixel((x, y), tuple(c[:3]) + (255,))


def hebra_hilo():
    """Una sola hebra de barba de gnomo: un pelo blanco largo y ondulado, como un hilo, con la punta rizada."""
    img = lienzo()
    puntos = []
    for i in range(60):
        t = i / 59
        x = 2.5 + t * 11 + 1.6 * math.sin(t * math.pi * 3.2)
        y = 13.5 - t * 11 + 1.2 * math.cos(t * math.pi * 3.2)
        puntos.append((int(round(x)), int(round(y))))
    vistos = []
    for p in puntos:
        if p not in vistos:
            vistos.append(p)
    for k, (x, y) in enumerate(vistos):
        pon(img, x, y, CANA_BL[3] if k % 4 else CANA_BL[2])
    # rizo al final
    for x, y in [(13, 2), (14, 1), (14, 3), (13, 4)]:
        pon(img, x, y, CANA_BL[2])
    pon(img, 2, 14, (220, 62, 52))                              # un hilito de la cinta roja, en la raíz
    pon(img, 3, 14, (170, 34, 34))
    contorno(img, .45)
    return img


if __name__ == '__main__':
    os.makedirs(SALIDA, exist_ok=True)
    obras = {
        'dardo_veneno': dardo((80, 170, 40)),
        'dardo_nausea': dardo((150, 70, 180)),
        'dardo_lentitud': dardo((90, 130, 190)),
        'cerbatana': cerbatana(),
        'hebra_barba': hebra_hilo(),
        'muerdeolas_crudo': pez((52, 82, 100), (96, 136, 150), (200, 64, 48), (150, 44, 40)),
        'muerdeolas_cocinado': pez((120, 66, 28), (178, 112, 52), (214, 156, 88), (100, 52, 22), asado=True),
        'diente_muerdeolas': diente(),
        'pluma_celestial': pluma(),
        'corazon_brasas': corazon(),
        'sello_oro': sello(),
        'perla_negra': perla(),
        'ala_gargola': ala(),
        'flecha_celestial': flecha_celestial(),
        'perla_abismo': perla_abismo(),
    }
    for nombre, img in obras.items():
        img.save(os.path.join(SALIDA, nombre + '.png'))
    yelmo_astas().save(os.path.join(SALIDA, '..', 'models', 'armor', 'astas_layer_1.png'))
    bloques = os.path.join(SALIDA, '..', 'block')
    for nombre, img in {'horno_brasas_side': horno_lado(), 'horno_brasas_top': horno_arriba(),
                        'horno_brasas_front': horno_frente(False), 'horno_brasas_front_on': horno_frente(True),
                        'bloque_lucarita': bloque_lucarita(), 'exhibidor_lado': exhibidor_lado(),
                        'exhibidor_arriba': exhibidor_arriba(), 'exhibidor_columna': exhibidor_columna()}.items():
        img.save(os.path.join(bloques, nombre + '.png'))
    print(len(obras), 'texturas')
