"""Joins screenshots into one picture: contact_sheet.py <output.png> <prefix> [columns] [width] [crop x0,y0,x1,y1 in percent]"""
import pathlib
import sys

from PIL import Image

out, prefix, columns, width, crop = (sys.argv[1:] + ["5", "480", "0,0,100,100"][len(sys.argv) - 3:])[:5]
root = pathlib.Path(__file__).resolve().parent.parent / "run/screenshots"
files = sorted(root.glob(prefix + "*.png"))
columns, width = int(columns), int(width)
box = [int(v) / 100 for v in crop.split(",")]
pictures = []
for f in files:
    im = Image.open(f).convert("RGB")
    im = im.crop((int(im.width * box[0]), int(im.height * box[1]), int(im.width * box[2]), int(im.height * box[3])))
    pictures.append(im.resize((width, im.height * width // im.width)))
h = max(p.height for p in pictures)
sheet = Image.new("RGB", (width * columns, h * -(-len(pictures) // columns)))
for i, p in enumerate(pictures):
    sheet.paste(p, (i % columns * width, i // columns * h))
sheet.save(out)
print(len(files), "pictures")
