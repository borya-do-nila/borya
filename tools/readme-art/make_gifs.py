"""Плавные GIF для README из спрайтов мода «Боря» (рисунки Роберта До Нила). 30 мс на кадр.

python make_gifs.py <папка textures/gui/sprites/skills> <папка вывода>
- borya-friendship.gif: присед → прыжок → приземление с отскоком, вспышка, «выпрыгивающее» сердце,
  покачивание и моргание между уровнями (моргание 233 мс, как в коде Роберта), плавный возврат к 1-му уровню.
- borya-skills.gif: волна по шести веткам навыков, каждая подпрыгивает со своей вспышкой.
Пиксель-арт масштабируется ближайшим соседом; кадры пишутся «дополнением» (disposal=1) — файл компактный.
"""
import math
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

SRC, OUT = Path(sys.argv[1]), Path(sys.argv[2])
OUT.mkdir(parents=True, exist_ok=True)
MS = 30
BG = (22, 26, 38, 255)
BORDER = (46, 52, 72, 255)
FUR = (8, 8, 8, 255)


def ease_out(x): return 1 - (1 - x) ** 3
def ease_in(x): return x ** 3
def ease_io(x): return 4 * x ** 3 if x < .5 else 1 - (-2 * x + 2) ** 3 / 2
def clamp(x, a=0.0, b=1.0): return max(a, min(b, x))


def sprite(name):
    return Image.open(SRC / f"{name}.png").convert("RGBA")


def scaled(im, k):
    w, h = max(1, round(im.width * k)), max(1, round(im.height * k))
    return im.resize((w, h), Image.NEAREST)


def card(w, h, radius):
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(im).rounded_rectangle([0, 0, w - 1, h - 1], radius=radius, fill=BG, outline=BORDER, width=3)
    return im


def glow_img(size, rgb=(255, 214, 64), peak=110):
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(im).ellipse([size * .2, size * .2, size * .8, size * .8], fill=rgb + (peak,))
    return im.filter(ImageFilter.GaussianBlur(size / 9))


def with_alpha(im, k):
    if k >= 0.999:
        return im
    r, g, b, a = im.split()
    return Image.merge("RGBA", (r, g, b, a.point(lambda v: int(v * k))))


def blink_face(face, b):
    """Веки на спрайте мордочки: окно глаза (строки 24..43) схлопывается сверху и снизу."""
    if b <= 0:
        return face
    f = face.copy()
    p = f.load()
    top = 24 + round(20 * (0.06 + 0.62 * b))
    bottom = 43 - round(20 * (0.04 + 0.24 * b))
    for y in range(24, 44):
        if top <= y <= bottom:
            continue
        for x in range(64):
            c = p[x, y]
            if c[3] > 128 and c[0] > 200 and c[1] > 170 and c[2] < 120:   # жёлтое — под веко
                p[x, y] = FUR
    return f


def blink_at(t, starts, dur=0.233):
    b = 0.0
    for s in starts:
        x = (t - s) / dur
        if 0 <= x <= 1:
            b = max(b, ease_io(x / .4) if x < .4 else 1.0 if x < .5 else 1 - ease_io((x - .5) / .5))
    return b


def save_gif(frames, path):
    W, H = frames[0].size
    sample = Image.new("RGBA", (W * 4, H))
    for i, k in enumerate(range(0, len(frames), max(1, len(frames) // 4))):
        if i < 4:
            sample.paste(frames[k], (i * W, 0))
    pal = sample.convert("RGB").quantize(colors=255, method=Image.MEDIANCUT, dither=Image.Dither.NONE)
    gif = []
    for im in frames:
        q = im.convert("RGB").quantize(palette=pal, dither=Image.Dither.NONE)
        q.paste(255, mask=Image.eval(im.getchannel("A"), lambda a: 255 if a < 128 else 0))
        gif.append(q)
    gif[0].save(path, save_all=True, append_images=gif[1:], duration=MS, loop=0,
                transparency=255, disposal=1, optimize=False)
    print(path.name, frames[0].size, "frames:", len(frames), "bytes:", path.stat().st_size)


# ---------------- 1. Дружба растёт ----------------
W, H = 420, 300
FACE_K, HEART_K = 3, 3
faces = [sprite(f"face_{i}") for i in range(1, 6)]
hearts = [sprite(f"heart_{i}") for i in range(1, 6)]
glow = glow_img(300)
base = card(W, H, 28)
FACE_X, FACE_Y, HEART_CX, HEART_CY = 40, 54, 318, 150

INTRO, HOLD, FINAL, BACK = 0.55, 1.15, 1.7, 0.45
frames = []


def draw_friend(lvl, t_in, hold_t, cross=None):
    """lvl 0..4; t_in — время с начала повышения; hold_t — время ожидания (для покачивания и моргания)."""
    im = base.copy()
    # прыжок: присед (0..0.09) → вверх (0.09..0.27) → вниз (0.27..0.42) → отскок (0.42..0.55)
    if t_in < 0.09:
        dy = 4 * ease_io(t_in / 0.09)
    elif t_in < 0.27:
        dy = 4 - 22 * ease_out((t_in - 0.09) / 0.18)
    elif t_in < 0.42:
        dy = -18 + 18 * ease_in((t_in - 0.27) / 0.15)
    elif t_in < 0.55:
        x = (t_in - 0.42) / 0.13
        dy = -4 * math.sin(math.pi * x)
    else:
        dy = 2.2 * math.sin(hold_t * 2 * math.pi / 1.4)       # спокойное покачивание
    g = clamp(1 - (t_in - 0.2) / 0.5) if t_in >= 0.2 else clamp(t_in / 0.2)
    if g > 0:
        im.alpha_composite(with_alpha(glow, g), (FACE_X + 96 - 150, FACE_Y + 96 - 150 + round(dy)))
    face = blink_face(faces[lvl], blink_at(hold_t, [0.55]))
    if cross is not None:                                      # плавный возврат 5 → 1
        a = scaled(blink_face(faces[4], 0), FACE_K)
        b = scaled(faces[0], FACE_K)
        im.alpha_composite(Image.blend(a, b, cross), (FACE_X, FACE_Y))
        ha, hb = scaled(hearts[4], HEART_K), scaled(hearts[0], HEART_K)
        im.alpha_composite(Image.blend(ha, hb, cross), (HEART_CX - ha.width // 2, HEART_CY - ha.height // 2))
        return im
    im.alpha_composite(scaled(face, FACE_K), (FACE_X, FACE_Y + round(dy)))
    # сердце «выпрыгивает»: 0.6 → 1.15 → 1.0
    if t_in < 0.12:
        k = 0.6 + 0.55 * ease_out(t_in / 0.12)
    elif t_in < 0.30:
        k = 1.15 - 0.15 * ease_io((t_in - 0.12) / 0.18)
    else:
        k = 1.0 + 0.04 * math.sin(hold_t * 2 * math.pi / 0.9)
    heart = scaled(hearts[lvl], HEART_K * k)
    im.alpha_composite(heart, (HEART_CX - heart.width // 2, HEART_CY - heart.height // 2))
    return im


for lvl in range(5):
    hold = FINAL if lvl == 4 else HOLD
    n = round((INTRO + hold) / (MS / 1000))
    for i in range(n):
        t = i * MS / 1000
        frames.append(draw_friend(lvl, t, max(0.0, t - INTRO)))
for i in range(round(BACK / (MS / 1000))):
    frames.append(draw_friend(4, 9, 0, cross=ease_io(i / (BACK / (MS / 1000) - 1))))
save_gif(frames, OUT / "borya-friendship.gif")

# ---------------- 2. Навыки растут ----------------
branches = ["borya", "fight", "mine", "friend", "garden", "herd"]
S = 2
cell = 48 * S + 24
W2, H2 = cell * len(branches) + 24, cell + 24
base2 = card(W2, H2, 24)
sglow = glow_img(cell + 40, peak=120)
STAGGER, POP, LHOLD, LFINAL = 0.09, 0.42, 0.55, 1.3
frames = []


def draw_skills(levels, local_t):
    im = base2.copy()
    for i, b in enumerate(branches):
        x, y = 12 + i * cell + 12, 24
        t = local_t - i * STAGGER
        lvl = levels[1] if t >= 0.12 else levels[0]           # смена картинки на пике прыжка
        dy = 0.0
        if 0 <= t < POP:
            dy = -10 * math.sin(math.pi * ease_out(t / POP))
            g = clamp(1 - t / POP) if t > 0.08 else t / 0.08
            im.alpha_composite(with_alpha(sglow, g), (x - 32, y - 32 + round(dy)))
        im.alpha_composite(scaled(sprite(f"{b}_{lvl}_0"), S), (x, y + round(dy)))
    return im


for lvl in range(1, 6):
    prev = max(1, lvl - 1)
    hold = LFINAL if lvl == 5 else LHOLD
    span = (len(branches) - 1) * STAGGER + POP + hold
    for i in range(round(span / (MS / 1000))):
        frames.append(draw_skills((prev, lvl) if lvl > 1 else (1, 1), i * MS / 1000 if lvl > 1 else 9))
# плавный возврат 5 → 1
last, first = draw_skills((5, 5), 9), draw_skills((1, 1), 9)
for i in range(15):
    frames.append(Image.blend(last, first, ease_io(i / 14)))
save_gif(frames, OUT / "borya-skills.gif")

# ---------------- 3. Спрайты для баннера (banner.html) ----------------
scaled(sprite("face_5"), 4).save(OUT / "face_5_x4.png")
scaled(sprite("heart_5"), 2).save(OUT / "heart_5_x2.png")

