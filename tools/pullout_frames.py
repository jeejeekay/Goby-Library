"""Pull-out shine frames for any item (Goby Lib's gobylib:pullout item model property).

When you switch to the item, a glint runs from the handle (bottom left) to the tip (top right) over 8 frames, then
the item sits still. Moved here from Wither Rose Gold's tools/make_pullout.py; the pixels come out the same.

For every item definition named, it writes:
  textures/item/<texture>_pullout_0..7.png   the item's own texture with the glint band drawn on
  models/item/<model>_pullout_0..7.json      copies of the item's model using those textures
  items/<item>.json                          each of the mod's models wrapped in a "range_dispatch" on gobylib:pullout
                                             (-1 when no shine is playing, which shows the normal model)
Items with several models (e.g. a spear's flat icon and in-hand model) get frames for each. Running it again
first undoes its own wrapping (also an older <mod>:pullout one) and replaces that item's frames.
Wood-coloured pixels (handles) are left alone.

python tools/pullout_frames.py <assets/<mod> folder> <mod id> <r,g,b core> <r,g,b mid> <r,g,b edge> <item> [<item> ...]
e.g. python tools/pullout_frames.py src/main/resources/assets/witherrosegold witherrosegold 255,255,255 255,214,248 247,168,238 wither_rose_golden_sword
"""
import colorsys, copy, glob, json, os, sys
from PIL import Image

FRAMES = 8
PROPERTY = 'gobylib:pullout'


def is_wood(p):
    h, l, s = colorsys.rgb_to_hls(*[c / 255 for c in p[:3]])
    return 15 <= h * 360 <= 40 and s > 0.2 and l < 0.6


def frames(base, colors):
    """The glint band from the handle (bottom left) to the tip (top right), on the brighter ~60% of the pixels."""
    base = base.convert('RGBA'); W, H = base.size; px = base.load()
    pts = [(x, y) for y in range(H) for x in range(W) if px[x, y][3] > 0 and not is_wood(px[x, y])]
    if not pts: return [base.copy() for _ in range(FRAMES)]
    L = {p: 0.299 * px[p][0] + 0.587 * px[p][1] + 0.114 * px[p][2] for p in pts}
    cut = sorted(L.values())[len(L) * 40 // 100]
    core, mid, edge = [tuple(c) + (255,) for c in colors]
    span = W + H
    out = []
    for f in range(FRAMES):
        im = base.copy(); o = im.load()
        pos = -3 + (span + 6) * f / (FRAMES - 1)          # along the handle-to-tip diagonal
        for (x, y) in pts:
            if L[(x, y)] < cut: continue
            d = abs((x - y + H - 1) - pos)
            if d < 0.7: o[x, y] = core
            elif d < 1.5: o[x, y] = mid
            elif d < 2.3 and (x + y + f) % 2 == 0: o[x, y] = edge
        out.append(im)
    return out


def apply(assets, mod, colors, items):
    old_property = f'{mod}:pullout'
    done = 0
    for item in items:
        item_file = f'{assets}/items/{item}.json'
        if not os.path.exists(item_file):
            print('no item definition', item_file); continue
        d = json.load(open(item_file))

        def wrap(node):
            if isinstance(node, dict):
                if node.get('type') == 'minecraft:range_dispatch' and node.get('property') in (PROPERTY, old_property):
                    return wrap(node['fallback'])      # already wrapped: unwrap and redo
                if node.get('type') == 'minecraft:model' and node.get('model', '').startswith(f'{mod}:item/'):
                    return make_frames(node)
                return {k: wrap(v) for k, v in node.items()}
            if isinstance(node, list): return [wrap(v) for v in node]
            return node

        def make_frames(node):
            name = node['model'].split(':item/')[1]
            model = json.load(open(f'{assets}/models/item/{name}.json'))
            tex_name = model['textures']['layer0'].split(':item/')[1]
            for f in glob.glob(f'{assets}/textures/item/{tex_name}_pullout_*.png') + glob.glob(f'{assets}/models/item/{name}_pullout_*.json'):
                os.remove(f)
            for i, im in enumerate(frames(Image.open(f'{assets}/textures/item/{tex_name}.png'), colors)):
                im.save(f'{assets}/textures/item/{tex_name}_pullout_{i}.png')
                m2 = copy.deepcopy(model); m2['textures']['layer0'] = f'{mod}:item/{tex_name}_pullout_{i}'
                json.dump(m2, open(f'{assets}/models/item/{name}_pullout_{i}.json', 'w'), indent=2)
            return {'type': 'minecraft:range_dispatch', 'property': PROPERTY, 'entries': [
                {'threshold': i, 'model': {'type': 'minecraft:model', 'model': f'{mod}:item/{name}_pullout_{i}'}}
                for i in range(FRAMES)], 'fallback': node}

        d['model'] = wrap(d['model'])
        open(item_file, 'w').write(json.dumps(d, indent=2) + '\n')
        done += 1
    return done


if __name__ == '__main__':
    if len(sys.argv) < 7: sys.exit(__doc__)
    assets, mod = sys.argv[1:3]
    cols = [tuple(int(v) for v in c.split(',')) for c in sys.argv[3:6]]
    print(apply(assets, mod, cols, sys.argv[6:]), 'items')
