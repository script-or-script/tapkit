# -*- coding: utf-8 -*-
"""Gera o banner e o icone do TAP KIT.

Versionado para poder re-renderizar: `python assets/make-art.py`.
O icone e' fundo preto cheio com a letra branca; o banner usa a mesma marca.

Dependencia: Pillow. Fontes do Windows (Arial Black / Arial / Consolas).
"""
import os
from PIL import Image, ImageDraw, ImageFont

F = lambda n: r"C:\Windows\Fonts\%s" % n
AQUI = os.path.dirname(os.path.abspath(__file__))
RAIZ = os.path.dirname(AQUI)

FUNDO = (9, 9, 11)
GRADE = (15, 15, 18)
BRANCO = (255, 255, 255)
CINZA = (160, 165, 175)
CINZA2 = (122, 127, 137)
CINZA3 = (92, 97, 107)
LINHA = (48, 50, 58)
LARANJA = (234, 95, 42)
CAMADA = [(50, 50, 56), (96, 96, 104)]


def marca(d, x, y, lado):
    """Quadro preto cheio com TAP branca - a marca do projeto."""
    d.rectangle([x, y, x + lado, y + lado], fill=(0, 0, 0))
    fb = ImageFont.truetype(F("ariblk.ttf"), int(lado * 0.37))
    bb = d.textbbox((0, 0), "TAP", font=fb)
    d.text((x + (lado - (bb[2] - bb[0])) // 2 - bb[0],
            y + (lado - (bb[3] - bb[1])) // 2 - bb[1]),
           "TAP", font=fb, fill=BRANCO)


def banner():
    W, H = 1280, 660
    im = Image.new("RGB", (W, H), (7, 8, 10))
    d = ImageDraw.Draw(im)

    # metade esquerda: texto, fundo liso com grade discreta
    for x in range(0, 760, 34):
        d.line([(x, 0), (x, H)], fill=(12, 13, 16))
    for y in range(0, H, 34):
        d.line([(0, y), (760, y)], fill=(12, 13, 16))

    # metade direita: halo prateado, atras do aparelho apenas
    for i in range(70):
        raio = 430 - i * 5
        if raio <= 0:
            break
        tom = 30 + i // 2
        d.ellipse([1010 - raio, 330 - raio, 1010 + raio, 330 + raio],
                  outline=(tom, tom + 3, tom + 9))

    # ---- mockup do aparelho ----
    cx, cy = 1010, 340
    pw, ph = 232, 470

    d.rounded_rectangle([cx - pw // 2 + 14, cy - ph // 2 + 18,
                         cx + pw // 2 + 14, cy + ph // 2 + 18],
                        radius=34, fill=(3, 3, 5))
    # borda prateada em degraus
    for k in range(7):
        v = 176 - k * 20
        d.rounded_rectangle([cx - pw // 2 - 7 + k, cy - ph // 2 - 7 + k,
                             cx + pw // 2 + 7 - k, cy + ph // 2 + 7 - k],
                            radius=34, outline=(v, v + 3, v + 9))

    d.rounded_rectangle([cx - pw // 2, cy - ph // 2, cx + pw // 2, cy + ph // 2],
                        radius=27, fill=(12, 15, 20))

    # conteudo do alvo, apagado
    y0 = cy - ph // 2 + 58
    d.rounded_rectangle([cx - 82, y0, cx + 82, y0 + 9], radius=4, fill=(48, 52, 61))
    for i in range(3):
        yy = y0 + 42 + i * 62
        d.rounded_rectangle([cx - 82, yy, cx + 82, yy + 36], radius=8, fill=(30, 34, 42))

    d.rounded_rectangle([cx - 34, cy - ph // 2 + 9, cx + 34, cy - ph // 2 + 21],
                        radius=6, fill=(7, 8, 11))

    # ---- a camada sobreposta ----
    ow, oh = 206, 268
    ox0, oy0 = cx - ow // 2 + 22, cy - 104
    d.rounded_rectangle([ox0 + 6, oy0 + 8, ox0 + ow + 6, oy0 + oh + 8],
                        radius=18, fill=(6, 7, 9))
    d.rounded_rectangle([ox0, oy0, ox0 + ow, oy0 + oh], radius=18, fill=(26, 30, 39))
    d.rounded_rectangle([ox0, oy0, ox0 + ow, oy0 + oh], radius=18,
                        outline=(234, 95, 42), width=3)

    ax, ay = ox0 + ow // 2, oy0 + 42
    d.polygon([(ax, ay - 17), (ax - 16, ay + 13), (ax + 16, ay + 13)],
              outline=(226, 61, 61), width=3)
    fm_b = ImageFont.truetype(F("ariblk.ttf"), 17)
    d.text((ox0 + ow // 2, oy0 + 68), "Session expired", font=fm_b,
           fill=(255, 255, 255), anchor="ma")
    d.text((ox0 + ow // 2, oy0 + 96), "Sign in again", font=ImageFont.truetype(F("arial.ttf"), 12),
           fill=(158, 166, 180), anchor="ma")
    d.rounded_rectangle([ox0 + 18, oy0 + 120, ox0 + ow - 18, oy0 + 156],
                        radius=9, fill=(15, 20, 29), outline=(68, 80, 102))
    d.rounded_rectangle([ox0 + 18, oy0 + 172, ox0 + ow - 18, oy0 + 214],
                        radius=9, fill=(212, 56, 56))
    d.text((ox0 + ow // 2, oy0 + 184), "SIGN IN", font=ImageFont.truetype(F("ariblk.ttf"), 14),
           fill=(255, 255, 255), anchor="ma")

    tx, ty = ox0 + ow // 2, oy0 + 193
    for r in (38, 50):
        d.ellipse([tx - r, ty - r, tx + r, ty + r], outline=(236, 240, 247), width=2)

    # ---- marca ----
    marca(d, 72, 146, 140)

    d.text((246, 132), "TAP KIT", font=ImageFont.truetype(F("ariblk.ttf"), 96), fill=(242, 245, 250))
    d.text((250, 244), "Android UI surface testing kit",
           font=ImageFont.truetype(F("arial.ttf"), 29), fill=(170, 176, 190))

    fm = ImageFont.truetype(F("consola.ttf"), 20)
    d.text((250, 298), "tapjacking   ·   tap trap", font=fm, fill=(234, 95, 42))
    d.text((250, 326), "accessibility   ·   task hijack", font=fm, fill=(234, 95, 42))

    d.line([250, 376, 706, 376], fill=(44, 48, 58), width=2)
    fx = ImageFont.truetype(F("consola.ttf"), 16)
    d.text((250, 396), "one binary · target picked on the device", font=fx, fill=(132, 138, 150))
    d.text((250, 420), "runtime target for 3 vectors · build per target for hijack", font=fx, fill=(132, 138, 150))

    d.text((250, 486), "Android 5.0 (API 21)  →  17 (API 37)", font=fm, fill=(238, 242, 248))
    d.text((250, 520), "authorised testing only", font=fx, fill=(100, 106, 116))

    im.save(os.path.join(AQUI, "banner.png"))
    return im.size


def icone(tam):
    """Fundo TOTAL preto, letra branca, sangrando ate' a borda."""
    im = Image.new("RGBA", (tam, tam), (0, 0, 0, 255))
    d = ImageDraw.Draw(im)
    alvo = int(tam * 0.68)
    escolhida = None
    for sz in range(int(tam * 0.9), 8, -1):
        f = ImageFont.truetype(F("ariblk.ttf"), sz)
        b = d.textbbox((0, 0), "TAP", font=f)
        if (b[2] - b[0]) <= alvo:
            escolhida = (f, b)
            break
    f, b = escolhida
    d.text(((tam - (b[2] - b[0])) // 2 - b[0],
            (tam - (b[3] - b[1])) // 2 - b[1]),
           "TAP", font=f, fill=(255, 255, 255, 255))
    return im


if __name__ == "__main__":
    print("banner", banner())
    for nome, px in {"mdpi": 48, "hdpi": 72, "xhdpi": 96,
                     "xxhdpi": 144, "xxxhdpi": 192}.items():
        pasta = os.path.join(RAIZ, "app", "res", "mipmap-" + nome)
        os.makedirs(pasta, exist_ok=True)
        icone(px).save(os.path.join(pasta, "ic_launcher.png"))
        print("icone", nome, px)
