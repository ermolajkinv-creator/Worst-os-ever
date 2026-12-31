#!/usr/bin/env python3
"""Generate the silent ХламOS 13 Android boot animation with Pillow."""
import argparse
import io
import math
from pathlib import Path
from zipfile import ZipFile, ZipInfo

from PIL import Image, ImageDraw, ImageFont

SIZE, FPS, FRAMES = 512, 16, 64
LIME, LILAC, PINK = "#E1FF39", "#C7AFFF", "#FF72AA"
INK, SHADE, WHITE = "#191327", "#8354D9", "#F9F6FF"


def font(px):
    return ImageFont.truetype("DejaVuSans-Bold.ttf", px)


def sticker(size, color, radius, caption, px):
    tile = Image.new("RGBA", size)
    d = ImageDraw.Draw(tile)
    d.rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius, color)
    d.text((size[0] // 2, size[1] // 2 - 2), caption, INK, font(px), anchor="mm")
    return tile


def bin_body():
    img = Image.new("RGBA", (244, 216))
    d = ImageDraw.Draw(img)
    # Feet, purple shell and shaded right panel.
    for x, direction in ((86, -1), (158, 1)):
        foot = x + direction * 13
        d.line((x, 148, foot, 190), LILAC, width=13)
        d.rounded_rectangle((foot - 25, 182, foot + 25, 201), 10, LILAC)
    d.polygon([(34, 30), (211, 30), (189, 154), (180, 164),
               (65, 164), (56, 154)], LILAC)
    d.polygon([(179, 36), (203, 36), (183, 151), (177, 158), (157, 158)], SHADE)
    d.rounded_rectangle((26, 22, 218, 42), 8, LILAC)
    d.rounded_rectangle((39, 27, 204, 34), 4, INK)
    for x in (86, 145):
        for dy in (-13, 13):
            d.line((x - 13, 81 - dy, x + 13, 81 + dy), INK, 10)
            for sign in (-1, 1):
                a, b = x + sign * 13, 81 + sign * dy
                d.ellipse((a - 5, b - 5, a + 5, b + 5), INK)
    d.pieslice((83, 87, 148, 136), 0, 180, INK)
    d.rounded_rectangle((111, 121, 138, 150), 11, PINK, INK, 4)
    d.line((124, 124, 124, 132), INK, 3)
    return img


def bin_lid():
    img = Image.new("RGBA", (236, 96))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((82, 16, 154, 52), 12, outline=LILAC, width=11)
    d.rounded_rectangle((16, 41, 220, 69), 11, LILAC)
    d.rounded_rectangle((27, 47, 98, 53), 3, WHITE)
    return img


def sparkle(draw, x, y, radius):
    points = []
    for i in range(8):
        r = radius if i % 2 == 0 else radius * 0.26
        points.append((x + 0.78 * r * math.cos(i * math.pi / 4),
                       y + r * math.sin(i * math.pi / 4)))
    draw.polygon(points, LIME)


def background():
    img = Image.new("RGB", (SIZE, SIZE))
    d = ImageDraw.Draw(img)
    d.text((63, 371), "ХламOS", WHITE, font(63), anchor="ls", stroke_width=1)
    badge = sticker((85, 60), LIME, 16, "13", 41).rotate(8, Image.Resampling.BICUBIC, expand=True)
    img.paste(badge, (363, 309), badge)
    d.rounded_rectangle((67, 406, 445, 424), 9, "#352856")
    d.text((66, 465), "Загружаем рекламу", LILAC, font(22), anchor="ls")
    return img


def progress(t):
    # Reach 99%, hesitate, then roll back to the original 13%.
    u = min(1.0, t / 0.65, (1.0 - t) / 0.22)
    return 0.13 + 0.86 * (0.5 - 0.5 * math.cos(math.pi * u))


def frame(base, body, lid, digits, t):
    image = base.copy()
    d = ImageDraw.Draw(image)
    phase = t * math.tau
    bob = math.sin(phase * 2)
    amount = progress(t)
    shadow = int(66 + 6 * bob)
    d.ellipse((256 - shadow, 286, 256 + shadow, 297), "#352856")
    for x, y, radius, offset in ((116, 113, 24, 0), (363, 60, 16, 1),
                                 (401, 186, 27, 2), (143, 228, 12, 3)):
        sparkle(d, x, y, radius + 3 * math.sin(phase + offset))

    # Use original sprites for every rotation to avoid accumulating blur.
    bucket = body.rotate(-9 + 5 * bob, Image.Resampling.BICUBIC)
    image.paste(bucket, (134, round(76 + 7 * bob)), bucket)
    cap = lid.rotate(8 + 5 * math.cos(2 * phase), Image.Resampling.BICUBIC)
    image.paste(cap, (125, round(15 + 9 * bob - 4 * amount)), cap)

    end = round(67 + 378 * amount)
    d.rounded_rectangle((67, 406, end, 424), 9, LIME)
    d.text((445, 465), f"{amount:.0%}", LIME, digits, anchor="rs")
    return image


def build(path):
    base, body, lid, digits = background(), bin_body(), bin_lid(), font(23)
    # A single indexed palette keeps the static colors stable through the loop.
    palette = frame(base, body, lid, digits, 0).quantize(colors=128)
    archive = io.BytesIO()
    with ZipFile(archive, "w") as out:
        # Stored entries, stable timestamps. 'p' stops immediately when Android is ready.
        out.writestr(ZipInfo("desc.txt"), f"{SIZE} {SIZE} {FPS}\np 0 0 part0\n")
        for i in range(FRAMES):
            img = frame(base, body, lid, digits, i / FRAMES)
            img = img.quantize(palette=palette, dither=Image.Dither.NONE)
            with out.open(ZipInfo(f"part0/{i:04d}.png"), "w") as png:
                img.save(png, "PNG", compress_level=7)
    if archive.tell() >= 2_000_000:
        raise ValueError("Boot animation exceeds 2 MB")
    path.parent.mkdir(exist_ok=True, parents=True)
    path.write_bytes(archive.getbuffer())


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path, help="path to bootanimation.zip")
    build(parser.parse_args().output)
