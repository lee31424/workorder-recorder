"""工单助手 · 拟物化图标与开屏图生成脚本（可复现）

运行：
    python tools/design_assets.py

输出（docs/design/）：
    icon-A/icon-B/icon-C        三套图标（512 预览 + 432 前景）
    splash-A/splash-B/splash-C  三张开屏图（1080x2400）
"""
from __future__ import annotations

import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter, ImageFont

BASE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(BASE, "..", "docs", "design")

CREAM = (247, 241, 228)
PAPER = (252, 248, 238)
PAPER_LINE = (215, 204, 184)
MARGIN_RED = (188, 88, 72)
INK = (56, 45, 36)
BOARD_BROWN = (168, 124, 78)
WOOD_TOP = (152, 110, 76)
WOOD_BOTTOM = (96, 66, 46)

FONT_BOLD = [r"C:\Windows\Fonts\msyhbd.ttc", r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"]
FONT_REG = [r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"]


def load_font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont:
    for p in (FONT_BOLD if bold else FONT_REG):
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()


# ------------------------------------------------------------------ 基础工具

def vgrad(size, top, bottom) -> Image.Image:
    w, h = size
    strip = Image.new("RGB", (1, h))
    px = strip.load()
    for y in range(h):
        t = y / max(1, h - 1)
        px[0, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
    return strip.resize((w, h), Image.BILINEAR)


def grain(img: Image.Image, strength: int = 6) -> Image.Image:
    w, h = img.size
    rnd = random.Random(7)
    noise = Image.new("L", (w, h))
    npx = noise.load()
    step = 3
    for y in range(0, h, step):
        for x in range(0, w, step):
            v = 128 + rnd.randint(-strength, strength)
            for dy in range(step):
                for dx in range(step):
                    if x + dx < w and y + dy < h:
                        npx[x + dx, y + dy] = v
    rgb = Image.merge("RGB", (noise, noise, noise))
    return Image.blend(img.convert("RGB"), rgb, 0.035)


def soft_shadow(alpha: Image.Image, blur: int, opacity: int) -> Image.Image:
    sh = alpha.filter(ImageFilter.GaussianBlur(blur))
    return sh.point(lambda v: int(v * opacity / 255))


def paste_shadowed(base: Image.Image, patch: Image.Image, xy, blur=20, opacity=110, offset=(0, 12)):
    alpha = patch.split()[-1]
    sh = soft_shadow(alpha, blur, opacity)
    dark = Image.new("RGB", patch.size, (0, 0, 0))
    base.paste(dark, (xy[0] + offset[0], xy[1] + offset[1]), sh)
    base.paste(patch, xy, alpha)


def rr(size, radius, fill, outline=None, width=0) -> Image.Image:
    layer = Image.new("RGBA", size, (0, 0, 0, 0))
    ImageDraw.Draw(layer).rounded_rectangle(
        [0, 0, size[0] - 1, size[1] - 1], radius=radius, fill=fill, outline=outline, width=width
    )
    return layer


def rings(draw, box, count=6, r=10, metal=(188, 193, 201), dark=(126, 132, 141)):
    x0, y0, x1, _ = box
    for i in range(count):
        cx = x0 + (x1 - x0) * (i + 0.5) / count
        draw.ellipse([cx - r * 1.6, y0 - r, cx + r * 1.6, y0 + r], fill=metal, outline=dark, width=2)
        draw.ellipse([cx - r * 1.6 + 3, y0 - r + 3, cx + r * 1.6 - 3, y0 + r - 3],
                     outline=(238, 240, 244), width=2)


def pen(layer: Image.Image, start, end, width=16):
    d = ImageDraw.Draw(layer)
    x0, y0 = start
    x1, y1 = end
    dx, dy = x1 - x0, y1 - y0
    length = math.hypot(dx, dy)
    if length == 0:
        return
    ux, uy = dx / length, dy / length
    nx, ny = -uy, ux
    hw = width / 2
    body_end = (x1 - ux * width * 3.4, y1 - uy * width * 3.4)
    d.polygon([
        (x0 + nx * hw, y0 + ny * hw),
        (body_end[0] + nx * hw, body_end[1] + ny * hw),
        (body_end[0] - nx * hw, body_end[1] - ny * hw),
        (x0 - nx * hw, y0 - ny * hw),
    ], fill=(74, 86, 98), outline=(46, 56, 66))
    d.polygon([
        (body_end[0] + nx * hw, body_end[1] + ny * hw),
        (x1, y1),
        (body_end[0] - nx * hw, body_end[1] - ny * hw),
    ], fill=(234, 228, 216), outline=(176, 166, 152))
    d.line([(x0 + ux * width * 1.4, y0 + uy * width * 1.4),
            (x0 + ux * width * 4.2, y0 + uy * width * 4.2)],
           fill=(158, 168, 180), width=max(2, int(width * 0.34)))


# ------------------------------------------------------------------ 图标（432 前景）

def icon_a(size=432) -> Image.Image:
    """A · 线圈记事本 + 铅笔"""
    s = size / 432.0
    def P(v):
        return int(v * s)

    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)

    d.rounded_rectangle([P(104), P(122), P(330), P(330)], radius=P(16),
                        fill=CREAM, outline=(203, 189, 166), width=P(3))

    # 纸面
    paper = rr((P(222), P(200)), P(12), PAPER)
    layer.alpha_composite(paper, (P(108), P(130)))

    # 首页头部色条
    d.rounded_rectangle([P(150), P(146), P(314), P(166)], radius=P(6), fill=(222, 209, 188))
    # 页边红线
    d.line([P(140), P(140), P(140), P(318)], fill=MARGIN_RED, width=P(3))
    # 横线
    for y in (184, 220, 256, 292):
        d.line([P(154), P(y), P(312), P(y)], fill=PAPER_LINE, width=P(4))

    rings(d, (P(104), P(122), P(330), P(122)), count=6, r=P(10))

    # 折角
    d.polygon([(P(330), P(292)), (P(330), P(330)), (P(292), P(330))],
              fill=(236, 227, 210), outline=(203, 189, 166))

    pl = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    pen(pl, (P(206), P(372)), (P(384), P(214)), width=P(17))
    layer.alpha_composite(pl)
    return layer


def icon_b(size=432) -> Image.Image:
    """B · 皮革笔记本 + 弹力带 + 铜钉"""
    s = size / 432.0
    def P(v):
        return int(v * s)

    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)

    # 内页（右侧露出）
    d.rounded_rectangle([P(112), P(140), P(338), P(324)], radius=P(10),
                        fill=CREAM, outline=(206, 192, 170), width=P(3))
    # 封面
    d.rounded_rectangle([P(104), P(128), P(322), P(330)], radius=P(18),
                        fill=(96, 56, 36), outline=(54, 30, 18), width=P(4))
    # 封面压印边
    d.rounded_rectangle([P(122), P(146), P(304), P(312)], radius=P(12),
                        outline=(140, 90, 60), width=P(3))
    # 热压标题块
    d.rounded_rectangle([P(150), P(186), P(276), P(236)], radius=P(8), fill=(78, 44, 28))

    # 弹力带
    d.rectangle([P(292), P(128), P(314), P(330)], fill=(38, 30, 27))
    d.rectangle([P(296), P(128), P(301), P(330)], fill=(70, 58, 52))

    # 铜钉
    d.ellipse([P(140), P(292), P(174), P(326)], fill=(198, 154, 78), outline=(138, 100, 44), width=P(3))
    d.ellipse([P(149), P(301), P(165), P(317)], fill=(120, 86, 40))

    return layer


def icon_c(size=432) -> Image.Image:
    """C · 硬壳速写本 + 丝带书签 + 护角"""
    s = size / 432.0
    def P(v):
        return int(v * s)

    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)

    # 书页块（右侧）
    for i in range(3):
        off = P(3 * i)
        d.rounded_rectangle([P(126) + off, P(136) + off, P(334) + off, P(332) + off],
                            radius=P(12), fill=(238, 230, 213), outline=(204, 190, 168), width=P(2))
    # 硬壳封面
    d.rounded_rectangle([P(112), P(124), P(330), P(330)], radius=P(16),
                        fill=(46, 84, 82), outline=(26, 52, 50), width=P(4))
    # 封面高光
    d.rounded_rectangle([P(126), P(138), P(316), P(316)], radius=P(10),
                        outline=(84, 126, 122), width=P(3))

    # 丝带书签（从顶部垂下）
    d.polygon([(P(236), P(124)), (P(268), P(124)), (P(274), P(300)),
               (P(252), P(322)), (P(230), P(300))],
              fill=(186, 74, 52), outline=(140, 52, 36))
    # 丝带压痕
    d.line([(P(252), P(146)), (P(252), P(300))], fill=(150, 58, 40), width=P(3))

    # 金属护角
    for (cx, cy) in ((P(112), P(124)), (P(330), P(124)), (P(112), P(330)), (P(330), P(330))):
        d.arc([cx - P(26), cy - P(26), cx + P(26), cy + P(26)], start=0, end=360,
              fill=(198, 154, 78), width=P(6))

    return layer


ICONS = {"icon-A": icon_a, "icon-B": icon_b, "icon-C": icon_c}


def icon_sheet(make, size=512) -> Image.Image:
    """图标预览：暖橙渐变底 + 圆形遮罩"""
    bg = vgrad((size, size), (204, 124, 72), (118, 60, 38))
    bg = grain(bg, 5).convert("RGBA")
    fg = make(size).resize((size, size), Image.LANCZOS)
    bg.alpha_composite(fg)

    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse([0, 0, size - 1, size - 1], fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(bg, (0, 0), mask)
    return out


# ------------------------------------------------------------------ 开屏图

def desk_bg(dark=False) -> Image.Image:
    if dark:
        img = vgrad((1080, 2400), (52, 48, 44), (26, 24, 22))
    else:
        img = vgrad((1080, 2400), WOOD_TOP, WOOD_BOTTOM)
    img = grain(img, 7).convert("RGBA")

    d = ImageDraw.Draw(img, "RGBA")
    for y in range(0, 2400, 52):
        d.line([(0, y), (1080, y + 10)], fill=(0, 0, 0, 16), width=2)
    for y in range(0, 2400, 158):
        d.line([(0, y), (1080, y - 6)], fill=(255, 255, 255, 7), width=3)

    glow = Image.new("RGBA", (1080, 2400), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse([-320, -760, 1400, 720], fill=(255, 216, 164, 44))
    glow = glow.filter(ImageFilter.GaussianBlur(130))
    return Image.alpha_composite(img, glow)


def titles(img: Image.Image, heading: str, sub: str):
    d = ImageDraw.Draw(img)
    f_big = load_font(116, bold=True)
    f_sub = load_font(38)
    f_small = load_font(27)

    w = img.size[0]
    ty = 1758
    tw = d.textlength(heading, font=f_big)
    d.text(((w - tw) / 2 + 3, ty + 5), heading, font=f_big, fill=(0, 0, 0, 80))
    d.text(((w - tw) / 2, ty), heading, font=f_big, fill=(250, 245, 234))

    sw = d.textlength(sub, font=f_sub)
    d.text(((w - sw) / 2, ty + 148), sub, font=f_sub, fill=(224, 208, 186))

    credit = "by Lee0.0"
    cw = d.textlength(credit, font=f_small)
    d.text((w - cw - 42, 2312), credit, font=f_small, fill=(210, 194, 172, 210))


def splash_a() -> Image.Image:
    """A · 线圈记事本特写"""
    img = desk_bg()
    hero = icon_a(780)
    paste_shadowed(img, hero, (150, 470), blur=32, opacity=135, offset=(0, 24))
    titles(img, "工单助手", "供暖报修 · 离线工单簿")
    return img


def splash_b() -> Image.Image:
    """B · 皮革日志 + 铜扣"""
    img = desk_bg(dark=True)
    hero = icon_b(760)
    paste_shadowed(img, hero, (160, 500), blur=34, opacity=150, offset=(0, 22))
    titles(img, "工单助手", "皮革工作日志 · 离线可用")
    return img


def splash_c() -> Image.Image:
    """C · 摊开的笔记本（双页）"""
    img = desk_bg()

    book = Image.new("RGBA", (980, 620), (0, 0, 0, 0))
    d = ImageDraw.Draw(book)
    # 左页 / 右页
    d.polygon([(20, 70), (486, 40), (490, 560), (20, 590)], fill=PAPER, outline=(206, 192, 170))
    d.polygon([(494, 40), (960, 70), (960, 590), (494, 560)], fill=PAPER, outline=(206, 192, 170))
    # 书脊阴影
    d.rectangle([476, 42, 506, 560], fill=(214, 202, 182))
    # 内页横线
    for i in range(7):
        y = 140 + i * 56
        d.line([(70, y + 6), (440, y)], fill=PAPER_LINE, width=4)
        d.line([(540, y), (910, y + 6)], fill=PAPER_LINE, width=4)
    # 左页红边
    d.line([(96, 100), (96, 566)], fill=MARGIN_RED, width=4)
    # 右页勾选
    for i in range(3):
        y = 176 + i * 74
        d.line([(560, y), (580, y + 20), (612, y - 22)], fill=(92, 120, 88), width=6)
        d.line([(632, y + 4), (860, y + 4)], fill=(180, 170, 152), width=5)
    # 铅笔
    pen(book, (760, 540), (930, 400), width=15)

    paste_shadowed(img, book, (50, 640), blur=30, opacity=130, offset=(0, 26))
    titles(img, "工单助手", "摊开就记 · 一单一页")
    return img


SPLASHES = {"splash-A": splash_a, "splash-B": splash_b, "splash-C": splash_c}


def main():
    os.makedirs(OUT, exist_ok=True)

    for name, make in ICONS.items():
        icon_sheet(make, 512).save(os.path.join(OUT, f"{name}-preview.png"))
        make(432).save(os.path.join(OUT, f"{name}-foreground.png"))
        print("icon:", name)

    for name, make in SPLASHES.items():
        make().convert("RGB").save(os.path.join(OUT, f"{name}.png"))
        print("splash:", name)

    print("out:", os.path.abspath(OUT))


if __name__ == "__main__":
    main()
