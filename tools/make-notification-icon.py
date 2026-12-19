#!/usr/bin/env python3
"""Generate the monochrome status icon from one shared set of SVG geometry."""

import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
COLOR = (75, 85, 99, 255)
DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
SVG = '''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="24" height="24" role="img" aria-label="灰色圆头助手手持竖屏手机">
  <defs>
    <mask id="icon" maskUnits="userSpaceOnUse" x="0" y="0" width="24" height="24">
      <rect width="24" height="24" fill="black"/>
      <circle cx="10" cy="10" r="8" fill="white"/>
      <circle cx="18.3" cy="4.2" r="2.1" fill="white"/>
      <rect x="7.15" y="6.25" width="1.7" height="3.5" rx=".85" fill="black"/>
      <rect x="11.15" y="6.25" width="1.7" height="3.5" rx=".85" fill="black"/>
      <rect x="10.7" y="10.2" width="11.6" height="14.1" rx="2.8" fill="black"/>
      <rect x="12" y="11.5" width="9" height="11.5" rx="1.5" fill="white"/>
      <rect x="13.8" y="13.3" width="5.4" height="7.2" rx=".55" fill="black"/>
    </mask>
  </defs>
  <rect width="24" height="24" fill="#4b5563" mask="url(#icon)"/>
</svg>
'''


def artwork(size=1024):
    scale = size / 24.0
    def box(values): return tuple(round(v * scale) for v in values)
    mask = Image.new("L", (size, size), 0)
    draw = ImageDraw.Draw(mask)
    draw.ellipse(box((2,2,18,18)), fill=255)
    draw.ellipse(box((16.2,2.1,20.4,6.3)), fill=255)
    for values in ((7.15,6.25,8.85,9.75),(11.15,6.25,12.85,9.75)):
        draw.rounded_rectangle(box(values), radius=round(.85*scale), fill=0)
    draw.rounded_rectangle(box((10.7,10.2,22.3,24.3)), radius=round(2.8*scale), fill=0)
    draw.rounded_rectangle(box((12,11.5,21,23)), radius=round(1.5*scale), fill=255)
    draw.rounded_rectangle(box((13.8,13.3,19.2,20.5)), radius=round(.55*scale), fill=0)
    image = Image.new("RGBA", (size,size), (0,0,0,0))
    image.putalpha(mask)
    solid = Image.new("RGBA", (size,size), COLOR)
    solid.putalpha(mask)
    return solid


def write(path, image):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path, "PNG", optimize=True)


def main():
    with open(os.path.join(ROOT,"artwork","notification.svg"),"w") as output:
        output.write(SVG)
    art = artwork()
    write(os.path.join(ROOT,"artwork","phone-notify-1024.png"),art)
    preview = Image.new("RGBA",art.size,(255,255,255,255))
    preview.alpha_composite(art)
    write(os.path.join(ROOT,"artwork","notification-preview.png"),preview.convert("RGB"))
    for name,scale in DENSITIES.items():
        canvas_size=round(24*scale);content_size=round(21*scale)
        canvas=Image.new("RGBA",(canvas_size,canvas_size),(0,0,0,0))
        canvas.paste(art.resize((content_size,content_size),Image.LANCZOS),
                     ((canvas_size-content_size)//2,(canvas_size-content_size)//2))
        write(os.path.join(ROOT,"res","drawable-%s"%name,"ic_stat_notify.png"),canvas)


if __name__ == "__main__":
    main()
