"""Собирает 3D-кадры Бори (из borya3d.html) в GIF на тёмной карточке.

python -I make_walk_gif.py <walk_dom.txt> <out.gif> <review.png>
"""
import base64
import io
import re
import sys
from PIL import Image, ImageDraw, ImageFilter

dom, out_gif, review = sys.argv[1:4]
DURATION = int(sys.argv[4]) if len(sys.argv) > 4 else 42
REVIEW = [int(x) for x in sys.argv[5].split(",")] if len(sys.argv) > 5 else [0, 20, 45, 66]
txt = open(dom, encoding="utf-8", errors="replace").read()
datas = re.findall(r"data:image/png;base64,([A-Za-z0-9+/=]+)", txt)
frames = [Image.open(io.BytesIO(base64.b64decode(d))).convert("RGBA") for d in datas]
print("frames:", len(frames), frames[0].size, "alpha range:", frames[0].getchannel("A").getextrema())

W, H = frames[0].size
BG = (22, 26, 38, 255)
BORDER = (46, 52, 72, 255)

# статичный фон: карточка, свечение, тень под ногами
base = Image.new("RGBA", (W, H), (0, 0, 0, 0))
d = ImageDraw.Draw(base)
d.rounded_rectangle([0, 0, W - 1, H - 1], radius=28, fill=BG, outline=BORDER, width=3)
glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
ImageDraw.Draw(glow).ellipse([W * 0.10, H * 0.06, W * 0.90, H * 0.80], fill=(255, 220, 110, 78))
glow = glow.filter(ImageFilter.GaussianBlur(40))
base.alpha_composite(glow)
mask = Image.new("L", (W, H), 0)
ImageDraw.Draw(mask).rounded_rectangle([3, 3, W - 4, H - 4], radius=26, fill=255)

# где ноги: нижняя граница непрозрачных пикселей первого кадра
bbox = frames[0].getchannel("A").getbbox()
feet = bbox[3]
shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
ImageDraw.Draw(shadow).ellipse([W / 2 - 62, feet - 10, W / 2 + 62, feet + 10], fill=(0, 0, 0, 120))
shadow = shadow.filter(ImageFilter.GaussianBlur(5))
base.alpha_composite(shadow)

out = []
for f in frames:
    im = base.copy()
    im.alpha_composite(f)
    clipped = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    clipped.paste(im, (0, 0), mask)          # всё, что вылезло за скруглённую карточку, обрезаем
    out.append(clipped)

# единая палитра для всех кадров — меньше мерцания и меньше размер
sample = Image.new("RGBA", (W * 4, H))
for i, k in enumerate([0, 24, 48, 72]):
    sample.paste(out[k], (i * W, 0))
pal = sample.convert("RGB").quantize(colors=255, method=Image.MEDIANCUT, dither=Image.Dither.NONE)

gif = []
for im in out:
    q = im.convert("RGB").quantize(palette=pal, dither=Image.Dither.NONE)
    transparent = Image.eval(im.getchannel("A"), lambda a: 255 if a < 128 else 0)
    q.paste(255, mask=transparent)
    gif.append(q)
# disposal=1: кадры накладываются, Pillow кодирует только изменившуюся область — файл компактнее
gif[0].save(out_gif, save_all=True, append_images=gif[1:], duration=DURATION, loop=0,
            transparency=255, disposal=1, optimize=False)

sheet = Image.new("RGBA", (W * len(REVIEW) + 10 * (len(REVIEW) - 1), H), (240, 240, 240, 255))
for i, k in enumerate(REVIEW):
    sheet.alpha_composite(out[k], (i * (W + 10), 0))
sheet.save(review)
import os
print("gif bytes:", os.path.getsize(out_gif))

