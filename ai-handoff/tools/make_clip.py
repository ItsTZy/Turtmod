"""Packs dev "rec:" screenshots into a preview clip strip (see ui/menu/ClipPreviews.java).

usage:
  python make_clip.py single SHOTS_DIR NAME OUT.png COLS [ZOOM]
      frames clip_NAME_00.png.. -> grid of 256x144 frames (ZOOM > 1 crops in around the centre)
  python make_clip.py split SHOTS_DIR LEFT RIGHT OUT.png COLS
      left half of the frame from clip_LEFT_*, right half from clip_RIGHT_* (side-by-side comparison)
"""
import glob
import sys

from PIL import Image

FW, FH = 256, 144


def frames(d, name):
    return [Image.open(f).convert('RGB') for f in sorted(glob.glob(f'{d}/clip_{name}_[0-9][0-9].png'))]


def fit(im, zoom=1.0):
    w, h = im.size
    cw, ch = w / zoom, h / zoom
    box = ((w - cw) / 2, (h - ch) / 2, (w + cw) / 2, (h + ch) / 2)
    return im.crop(tuple(round(v) for v in box)).resize((FW, FH), Image.LANCZOS)


def sheet(fs, out, cols):
    rows = (len(fs) + cols - 1) // cols
    s = Image.new('RGB', (cols * FW, rows * FH))
    for i, f in enumerate(fs):
        s.paste(f, ((i % cols) * FW, (i // cols) * FH))
    s.save(out, optimize=True)
    print(out, len(fs), 'frames', s.size)


if sys.argv[1] == 'single':
    d, name, out, cols = sys.argv[2], sys.argv[3], sys.argv[4], int(sys.argv[5])
    zoom = float(sys.argv[6]) if len(sys.argv) > 6 else 1.0
    sheet([fit(f, zoom) for f in frames(d, name)], out, cols)
else:
    d, left, right, out, cols = sys.argv[2], sys.argv[3], sys.argv[4], sys.argv[5], int(sys.argv[6])
    out_frames = []
    for a, b in zip(frames(d, left), frames(d, right)):
        a, b = fit(a), fit(b)
        f = Image.new('RGB', (FW, FH))
        f.paste(a.crop((FW // 4, 0, FW // 4 + FW // 2, FH)), (0, 0))       # centre of each view, side by side
        f.paste(b.crop((FW // 4, 0, FW // 4 + FW // 2, FH)), (FW // 2, 0))
        out_frames.append(f)
    sheet(out_frames, out, cols)
