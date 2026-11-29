"""Базовый HD-скин Бори (×10) для 3D-анимации с живыми глазами.

python -I make_hd_base.py <textures dir> <out dir>
Мордочка face_5 (голова 40×40 спрайта) ставится на переднюю сторону головы (×2 → 80×80),
ошейник с колокольчиком — на верх груди. Глаза в базе закрашены шерстью: их рисует borya3d.html в каждом кадре.
"""
import base64
import io
import sys
from pathlib import Path
from PIL import Image

tex, out = Path(sys.argv[1]), Path(sys.argv[2])
out.mkdir(parents=True, exist_ok=True)
S = 10                      # пикселей HD на пиксель скина
F = S // 5                  # пикселей HD на пиксель спрайта (в спрайте 5 px на пиксель скина)

skin = Image.open(tex / "entity/borya2.png").convert("RGBA")
face = Image.open(tex / "gui/sprites/skills/face_5.png").convert("RGBA")
hd = skin.resize((64 * S, 64 * S), Image.NEAREST)

head = face.crop((12, 9, 52, 49)).resize((40 * F, 40 * F), Image.NEAREST)
# глаза (жёлтое и зрачки) закрашиваем шерстью — их нарисует анимация
fur = (8, 8, 8, 255)
hp = head.load()
for (x0, x1) in ((0, 14), (26, 40)):
    for y in range(15 * F, 35 * F):
        for x in range(x0 * F, x1 * F):
            hp[x, y] = fur
hd.paste(head, (8 * S, 8 * S))

collar = face.crop((12, 49, 52, 63)).resize((40 * F, 14 * F), Image.NEAREST)
hd.alpha_composite(collar, (20 * S, 20 * S))

# внешний слой головы спереди (кончики ушей) не должен перекрывать глаза
for x in range(40, 48):
    for y in range(8, 16):
        if skin.getpixel((x, y))[3] > 0:
            for dy in range(S):
                for dx in range(S):
                    hd.putpixel((x * S + dx, y * S + dy), (0, 0, 0, 0))

hd.save(out / "hd_base.png")
buf = io.BytesIO()
hd.save(buf, "PNG")
(out / "hd_base.js").write_text("window.HD_BASE = 'data:image/png;base64," + base64.b64encode(buf.getvalue()).decode() + "';",
                                encoding="utf-8")
print("hd base:", hd.size, "| head front at", (8 * S, 8 * S), "size", 8 * S,
      "| eye boxes (HD, head-local): L x0..27 y30..69, R x52..79 y30..69")

