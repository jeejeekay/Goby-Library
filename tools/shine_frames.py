"""Worn armor shine frames for Goby Lib's ArmorShine (layers that only hold sparkle pixels; the rest is transparent,
so the armor texture itself can be repainted freely - rerun only if the armor's shape changes).
Moved here from Wither Rose Gold's tools/make_shine_frames.py; the pixels come out the same.

Next to each <layer folder>/<name>.png it writes:
  <name>_glint_0..24.png    a band sweeping diagonally across the brighter pixels; frame 24 is empty (shown between
                            sweeps). Matches ShineAnimation.SWEEP.
  <name>_glint.png          = frame 0 (what the equipment JSON names as the layer)
and with --twinkle also:
  <name>_twinkle_0..15.png  scattered pixels slowly brightening and fading. Matches ShineAnimation.TWINKLE.
  <name>_twinkle.png        = frame 0

python tools/shine_frames.py <folder with humanoid/, humanoid_leggings/, humanoid_baby/...> <name> [--twinkle] [--colors core mid edge faint]
  colours as r,g,b; default Wither Rose Gold's: 255,255,255 255,214,248 247,168,238 226,150,220
"""
import os, random, sys
from PIL import Image

GLINT_FRAMES, TWINKLE_FRAMES = 24, 16
LAYERS = ['humanoid', 'humanoid_leggings', 'humanoid_baby']


def load(base_png):
    base = Image.open(base_png).convert('RGBA'); W, H = base.size; px = base.load()
    solid = [(x, y) for y in range(H) for x in range(W) if px[x, y][3] > 0]
    lum = {p: 0.299*px[p][0] + 0.587*px[p][1] + 0.114*px[p][2] for p in solid}
    return W, H, solid, lum


def glint(W, H, solid, lum, core, mid, edge):
    cut = sorted(lum.values())[len(lum) * 55 // 100]
    span = W + H + 12; out = []
    for f in range(GLINT_FRAMES):
        im = Image.new('RGBA', (W, H), (0, 0, 0, 0)); o = im.load()
        pos = -6 + span * f / GLINT_FRAMES
        for (x, y) in solid:
            if lum[(x, y)] < cut: continue
            d = abs((x + y) - pos)
            if d < 0.6: o[x, y] = core
            elif d < 1.6: o[x, y] = mid
            elif d < 2.4 and (x + y + f) % 2 == 0: o[x, y] = edge
        out.append(im)
    out.append(Image.new('RGBA', (W, H), (0, 0, 0, 0)))   # between sweeps
    return out


def twinkle(W, H, solid, seed, fade):
    rnd = random.Random(seed)
    picks = [(p, rnd.randrange(TWINKLE_FRAMES)) for p in rnd.sample(solid, max(12, len(solid) // 24))]
    out = []
    for f in range(TWINKLE_FRAMES):
        im = Image.new('RGBA', (W, H), (0, 0, 0, 0)); o = im.load()
        for (x, y), ph in picks:
            k = (f - ph) % TWINKLE_FRAMES
            if k < len(fade): o[x, y] = fade[k]
        out.append(im)
    return out


if __name__ == '__main__':
    args = sys.argv[1:]
    if len(args) < 2: sys.exit(__doc__)
    root, name = args[0], args[1]
    colors = [(255, 255, 255), (255, 214, 248), (247, 168, 238), (226, 150, 220)]
    if '--colors' in args:
        i = args.index('--colors')
        colors = [tuple(int(v) for v in c.split(',')) for c in args[i + 1:i + 5]]
    core, mid, edge, faint = [c + (255,) for c in colors]
    fade = [faint, edge, mid, core, mid, edge]          # one twinkle, brightening then fading
    for layer in LAYERS:
        base = os.path.join(root, layer, name + '.png')
        if not os.path.exists(base): continue
        W, H, solid, lum = load(base)
        sets = [('glint', glint(W, H, solid, lum, core, mid, edge))]
        if '--twinkle' in args: sets.append(('twinkle', twinkle(W, H, solid, W * 31 + len(solid), fade)))
        for kind, frames in sets:
            for i, im in enumerate(frames): im.save(os.path.join(root, layer, f'{name}_{kind}_{i}.png'))
            frames[0].save(os.path.join(root, layer, f'{name}_{kind}.png'))
        print(layer, 'done')
