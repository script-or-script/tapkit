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
    W, H = 1280, 560
    im = Image.new("RGB", (W, H), FUNDO)
    d = ImageDraw.Draw(im)
    for x in range(0, W, 40):
        d.line([(x, 0), (x, H)], fill=GRADE)
    for y in range(0, H, 40):
        d.line([(0, y), (W, y)], fill=GRADE)

    # motivo: o toque atravessa uma camada e chega ao alvo de baixo
    cx, cy, larg, alt = 1010, 330, 230, 110
    for off, cor in [(-96, CAMADA[0]), (-48, CAMADA[1])]:
        d.rounded_rectangle([cx - larg // 2, cy - alt // 2 + off,
                             cx + larg // 2, cy + alt // 2 + off],
                            radius=8, outline=cor, width=2)
    d.line([(cx, 150), (cx, cy + alt // 2)], fill=LARANJA, width=3)
    d.polygon([(cx - 9, cy + alt // 2 - 14), (cx + 9, cy + alt // 2 - 14),
               (cx, cy + alt // 2 + 3)], fill=LARANJA)
    d.rounded_rectangle([cx - larg // 2, cy - alt // 2 - 48,
                         cx + larg // 2, cy + alt // 2 - 48],
                        radius=8, fill=FUNDO, outline=(120, 120, 128), width=2)
    d.rounded_rectangle([cx - larg // 2, cy - alt // 2,
                         cx + larg // 2, cy + alt // 2],
                        radius=8, fill=FUNDO, outline=LARANJA, width=3)
    d.ellipse([cx - 15, cy - 15, cx + 15, cy + 15], outline=BRANCO, width=2)
    d.ellipse([cx - 4, cy - 4, cx + 4, cy + 4], fill=LARANJA)

    marca(d, 80, 140, 140)

    d.text((256, 130), "TAP KIT", font=ImageFont.truetype(F("ariblk.ttf"), 100), fill=BRANCO)
    d.text((259, 244), "Android UI surface testing kit",
           font=ImageFont.truetype(F("arial.ttf"), 29), fill=CINZA)
    fm = ImageFont.truetype(F("consola.ttf"), 20)
    d.text((259, 292), "tapjacking   ·   tap trap", font=fm, fill=LARANJA)
    d.text((259, 320), "accessibility   ·   task hijack", font=fm, fill=LARANJA)

    d.line([259, 368, 700, 368], fill=LINHA, width=2)
    fx = ImageFont.truetype(F("consola.ttf"), 16)
    for i, t in enumerate(["one binary · target picked on the device",
                           "no target package in the build"]):
        d.text((259, 386 + i * 24), t, font=fx, fill=CINZA2)
    d.text((259, 472), "Android 5.0 (API 21)  →  17 (API 37)", font=fm, fill=BRANCO)
    d.text((259, 504), "authorised testing only", font=fx, fill=CINZA3)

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
