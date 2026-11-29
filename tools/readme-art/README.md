# Картинки для README

Все анимации и баннер собираются из ресурсов мода — рисунков Роберта До Нила — и пересобираются одной-двумя командами.
Готовые файлы лежат в [`.github/assets`](../../.github/assets).

Нужно: **Python 3** с **Pillow** (`pip install pillow`) и **Google Chrome**.

```bash
T=src/main/resources/assets/mcfriend/textures
A=tools/readme-art
```

## «Дружба растёт» и «Навыки растут»

```bash
python $A/make_gifs.py $T/gui/sprites/skills $A/out
```

Получатся `borya-friendship.gif`, `borya-skills.gif` (30 мс на кадр) и спрайты для баннера.

## Баннер и превью ссылки

```bash
chrome --headless=new --hide-scrollbars --force-device-scale-factor=2 --window-size=1280,440 \
  --virtual-time-budget=10000 --screenshot=$A/out/banner.png $A/banner.html
chrome --headless=new --hide-scrollbars --window-size=1280,640 \
  --virtual-time-budget=10000 --screenshot=$A/out/social-preview.png "$A/banner.html?social"
```

## Живой 3D-Боря

```bash
python $A/make_hd_base.py $T $A/skins
chrome --headless=new --enable-webgl --use-angle=swiftshader --enable-unsafe-swiftshader \
  --virtual-time-budget=120000 --dump-dom $A/borya3d.html > $A/out/borya3d_dom.txt
python $A/make_3d_gif.py $A/out/borya3d_dom.txt $A/out/borya-3d.gif $A/out/review.png 30
```

Модель — стандартная «тонкая» модель игрока, как у Бори в игре (`BoryaModel` → `PlayerModel`, `PLAYER_SLIM`),
3D рисует [skinview3d](https://github.com/bs-community/skinview3d). Глаза рисуются в каждом кадре
по параметрам из кода Роберта (`Face.CALM`, `Eyes`, `FacePanel`, палитра `peeper_eyes.png`):

| Что | Значение у Роберта |
|---|---|
| Глаз / зрачок | 320.5 × 503.5 / 231 × 248 единиц |
| Веки в покое | верхнее 6%, нижнее 4% |
| Моргание | 233 мс, закрытие на 96%; в среднем раз в 4 с, 15% — двойные (через 250 мс), моргает и при переводе взгляда |
| Взгляд | быстрые скачки, после остановки через 0.5 с — медленное блуждание |
| Блик | когда зрачок шире 240: размер 22% зрачка в левом верхнем углу, второй — 45% от первого |
| Цвета | радужка — градиент (255,253,112) → (253,228,1); зрачок — (15,15,15) сверху и (33,21,24) снизу; блик (255,253,242) |

В самой игре глаза сложнее (наклонные веки, «выходки», объёмные зрачки) — это упрощённое, но честное превью.
