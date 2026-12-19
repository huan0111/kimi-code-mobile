#!/usr/bin/env python3
"""Generate launcher, splash and large-notification PNGs from phone-1024.png.

Render the SVG first with tools/render-phone-svg.cjs. Generate the independent
status-bar icon separately with tools/make-notification-icon.py. Regeneration
requires Pillow; the normal Android build does not.
"""

import os
import sys
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "artwork", "phone-1024.png")
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
FOREGROUND_CANVAS_DP = 108.0
FOREGROUND_CONTENT_DP = 66.0
LAUNCHER_CANVAS_DP = 48.0
LAUNCHER_CONTENT_DP = 44.0
LOGO_DP = 144.0
NOTIFY_LARGE_DP = 64.0
NOTIFY_LARGE_CONTENT_DP = 58.0


def content_box(img):
    min_x, min_y, max_x, max_y = img.getchannel("A").getbbox()
    side = max(max_x - min_x, max_y - min_y)
    cx, cy = (min_x + max_x) / 2.0, (min_y + max_y) / 2.0
    return int(round(cx - side / 2.0)), int(round(cy - side / 2.0)), side


def square_crop(img, box):
    left, top, side = box
    out = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    src = img.crop((max(left, 0), max(top, 0), min(left + side, img.width), min(top + side, img.height)))
    out.paste(src, (max(-left, 0), max(-top, 0)))
    return out


def write(path, img):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, "PNG", optimize=True)
    print("  %s (%dx%d)" % (os.path.relpath(path, ROOT), img.width, img.height))


def main():
    source = Image.open(SRC).convert("RGBA")
    if source.getchannel("A").getbbox() is None:
        raise SystemExit("error: source artwork is blank")
    art = square_crop(source, content_box(source))
    write(os.path.join(ROOT, "assets", "logo.png"), art)

    for name, scale in DENSITIES.items():
        fg_canvas = int(round(FOREGROUND_CANVAS_DP * scale))
        fg_content = int(round(FOREGROUND_CONTENT_DP * scale))
        canvas = Image.new("RGBA", (fg_canvas, fg_canvas), (0, 0, 0, 0))
        canvas.paste(art.resize((fg_content, fg_content), Image.LANCZOS),
                     ((fg_canvas - fg_content) // 2, (fg_canvas - fg_content) // 2))
        write(os.path.join(ROOT, "res", "mipmap-%s" % name, "ic_launcher_foreground.png"), canvas)

        launcher_canvas = int(round(LAUNCHER_CANVAS_DP * scale))
        launcher_content = int(round(LAUNCHER_CONTENT_DP * scale))
        launcher = Image.new("RGBA", (launcher_canvas, launcher_canvas), (0, 0, 0, 0))
        launcher.paste(art.resize((launcher_content, launcher_content), Image.LANCZOS),
                       ((launcher_canvas - launcher_content) // 2,
                        (launcher_canvas - launcher_content) // 2))
        write(os.path.join(ROOT, "res", "mipmap-%s" % name, "ic_launcher.png"), launcher)

        logo_px = int(round(LOGO_DP * scale))
        write(os.path.join(ROOT, "res", "drawable-%s" % name, "logo.png"),
              art.resize((logo_px, logo_px), Image.LANCZOS))

        large_canvas = int(round(NOTIFY_LARGE_DP * scale))
        large_content = int(round(NOTIFY_LARGE_CONTENT_DP * scale))
        large = Image.new("RGBA", (large_canvas, large_canvas), (0, 0, 0, 0))
        large.paste(art.resize((large_content, large_content), Image.LANCZOS),
                    ((large_canvas - large_content) // 2,
                     (large_canvas - large_content) // 2))
        write(os.path.join(ROOT, "res", "drawable-%s" % name, "ic_notify_large.png"), large)


if __name__ == "__main__":
    main()
