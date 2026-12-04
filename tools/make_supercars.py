"""TWD 2.3: ten original supercars by four made-up makers, plus the paint masks for the Paint Palette.

The bodies are sculpted, not boxed: the car is cut into thin slices front to back, and every slice follows the car's
own curves (nose, hood, beltline, roof, fastback, width, tumblehome), so hoods slope, roofs arc and tails taper.
On top: wheel arches, side intakes, splitters, diffusers, wings, louvres, scoops, LED light bars, quad exhausts,
door shut lines and handles, mirrors, a full interior, multi-spoke rims with brake discs and coloured calipers.

Makers (all invented):  VELARO (German luxury/performance)  ·  TORENO (Italian bull-tough supercars)
                        VENTO (Italian racing)              ·  ASHCOMBE (British)  ·  LIBERTY (American)  ·  KESSLER (German GT)
"""
import json, math, os, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
import make_vehicles2 as MV
from make_vehicles2 import V, mats, wheel, interior, A

MASK_BASE = (236, 236, 236)


def lerp(pts, z):
    """piecewise-linear through [(z, value), ...]"""
    if z <= pts[0][0]: return pts[0][1]
    for (z0, a), (z1, b) in zip(pts, pts[1:]):
        if z <= z1: return a + (b - a) * (z - z0) / (z1 - z0)
    return pts[-1][1]


def smooth(pts, z):
    """same, but eased (cosine) between points, for rounder curves"""
    if z <= pts[0][0]: return pts[0][1]
    for (z0, a), (z1, b) in zip(pts, pts[1:]):
        if z <= z1:
            t = (z - z0) / (z1 - z0)
            t = (1 - math.cos(t * math.pi)) / 2
            return a + (b - a) * t
    return pts[-1][1]


def sculpt(name, s):
    """s: the car's spec (see the cars below)"""
    v = V(name, 256, 256)
    M = mats(s['paint'], s.get('accent'), s.get('rim', (40, 40, 44)), interior=s.get('interior', (30, 30, 34)), seat=s.get('seat', (40, 40, 44)))
    M['carbon'] = ((34, 34, 38), 'fabric')
    M['led'] = ((240, 248, 255), 'light')
    M['caliper'] = (s.get('caliper', (220, 30, 30)), 'paint')
    M['roofm'] = ((20, 20, 24), 'paint') if s.get('black_roof') else M['paint']
    L, clr, r, tw = s['L'], s['clr'], s['r'], s['tw']
    z1, z2 = -L / 2, L / 2
    wzs = s['wheels']
    dz = 1.5
    belt, wid, roof, gwid = s['belt'], s['width'], s.get('roof'), s.get('glass_w')
    roof_max = max(p[1] for p in roof) if roof else 0
    arch = 2 * r + 0.8
    z = z1
    slices = []
    while z < z2 - 0.01:
        zc = z + dz / 2
        hw = smooth(wid, zc); top = smooth(belt, zc)
        over = any(abs(zc - wz) < r + 1.4 for wz in wzs)
        bot = arch if over else clr
        if over:                                                                                    # fenders always rise over the tyre
            dw = min(abs(zc - wz) for wz in wzs) / (r + 1.4)
            top = max(top, arch + 1.3 - dw * 0.6)
        if top - bot > 0.2:
            v.c((-hw, bot, z), (2 * hw, top - bot, dz), 'paint')
        if over:
            v.c((-hw + 0.4, arch - 0.6, z), (2 * hw - 0.8, 0.6, dz), 'black')                       # inner fender
            for sx in (-1, 1): v.c((sx * hw - (0.5 if sx > 0 else 0) + (0 if sx > 0 else -0.0), arch - 0.9, z), (0.5, 0.9, dz), 'black')   # arch lip
        # the glasshouse: remember where the roof stands over this slice
        if roof and roof[0][0] <= zc <= roof[-1][0]:
            rf = smooth(roof, zc)
            if rf > top + 0.6:
                slices.append((z, top, rf, smooth(gwid, zc), rf >= roof_max - s.get('cap', 0.9)))
        z += dz
    # glass: side windows slice by slice, one raked windshield, one rear screen, a roof panel, pillars along the glass
    M['sglass'] = ((36, 58, 80), 'matte')
    if slices:
        zf, zr = slices[0][0], slices[-1][0] + dz
        capped = [x for x in slices if x[4]]
        zc0, zc1 = capped[0][0], capped[-1][0] + dz
        for (zz, top, rf, gw, cap) in slices:
            for sx in (-1, 1):
                v.c((sx * gw - (0.3 if sx > 0 else 0), top, zz), (0.3, rf - top - (0.7 if cap else 0.3), dz), 'sglass')
        gwr = min(x[3] for x in capped)
        v.c((-gwr + 0.1, roof_max - 0.7, zc0), (2 * gwr - 0.2, 0.7, zc1 - zc0), 'roofm')
        # windshield: from the base of the glass to the front of the roof
        ya, yb = slices[0][1], roof_max - 0.5
        run, rise = zc0 - zf, yb - ya
        lean = math.degrees(math.atan2(run, rise)); ln = math.hypot(run, rise)
        gwf = slices[0][3]
        v.c((-gwf + 0.5, ya, zf), (2 * gwf - 1.0, ln, 0.3), 'glass', rot=(-lean, 0, 0), pivot=(0, ya, zf))
        for sx in (-1, 1):
            v.c((sx * (gwf - 0.2) - (0.7 if sx > 0 else 0), ya, zf), (0.7, ln, 0.7), 'roofm', rot=(-lean, 0, 0), pivot=(sx * gwf, ya, zf))
        # rear screen
        yd = slices[-1][1]
        run, rise = zr - zc1, yb - yd
        lean = math.degrees(math.atan2(run, rise)); ln = math.hypot(run, rise)
        gwb = slices[-1][3]
        v.c((-gwb + 0.6, yd, zr - 0.3), (2 * gwb - 1.2, ln, 0.3), 'glass', rot=(lean, 0, 0), pivot=(0, yd, zr))
        for sx in (-1, 1):
            v.c((sx * (gwb - 0.2) - (0.9 if sx > 0 else 0), yd, zr - 0.9), (0.9, ln, 0.9), 'roofm', rot=(lean, 0, 0), pivot=(sx * gwb, yd, zr))
            mid = s.get('b_pillar')
            if mid is not None:
                v.c((sx * gwr - (0.5 if sx > 0 else 0) + sx * 0.05, smooth(belt, mid), mid), (0.5, roof_max - smooth(belt, mid) - 0.5, 1.2), 'black')
        gwm = max(x[3] for x in slices)
        interior(v, 2 * gwm - 1, smooth(belt, (zf + zr) / 2) - (2.4 if s.get('rear_seats') else 4.6), zf + 1, zr - 2, rear=s.get('rear_seats', False))
        # mirrors on stalks
        for sx in (-1, 1):
            hw = smooth(wid, zf + 5)
            x = sx * hw
            y = smooth(belt, zf + 5) + 0.4
            v.c((x - (0 if sx > 0 else 0.5), y, zf + 4), (0.5, 0.5, 1.2), 'black')
            v.c((x + (0.3 if sx > 0 else -2.6), y - 0.2, zf + 3.6), (2.3, 1.5, 2.2), 'paint')
            v.c((x + (0.5 if sx > 0 else -2.4), y, zf + 5.85), (1.9, 1.1, 0.2), 'glass')
    # nose and tail faces get their gear
    ftop = smooth(belt, z1 + 1); fhw = smooth(wid, z1 + 1)
    rtop = smooth(belt, z2 - 1); rhw = smooth(wid, z2 - 1)
    lights = s.get('lights', 'slit')
    for sx in (-1, 1):
        if lights == 'slit':                                                                        # thin angry LED eyes
            v.c((sx * (fhw - 1.2) - (6 if sx > 0 else 0), ftop - 1.6, z1 - 0.3), (6, 1.0, 1.4), 'led')
            v.c((sx * (fhw - 1.4) - (5 if sx > 0 else 0), ftop - 2.3, z1 - 0.2), (5, 0.5, 1.2), 'head')
        elif lights == 'round':                                                                     # twin round lamps
            for k in (0, 1):
                x = sx * (fhw - 2.4 - k * 3.4) - (2.6 if sx > 0 else 0)
                v.c((x - 0.3, ftop - 3.3, z1 - 0.2), (3.2, 3.2, 0.4), 'chrome'); v.c((x, ftop - 3, z1 - 0.5), (2.6, 2.6, 0.4), 'head')
        elif lights == 'wide':                                                                      # big housings with DRL hooks
            v.c((sx * (fhw - 1) - (7 if sx > 0 else 0), ftop - 2.8, z1 - 0.3), (7, 2.4, 0.8), 'chrome')
            v.c((sx * (fhw - 1.3) - (6.4 if sx > 0 else 0), ftop - 2.6, z1 - 0.6), (6.4, 2.0, 0.6), 'head')
            v.c((sx * (fhw - 1.3) - (6.4 if sx > 0 else 0), ftop - 3.2, z1 - 0.7), (6.4, 0.5, 0.5), 'led')
        elif lights == 'y':                                                                         # Y-shaped LED signature
            x = sx * (fhw - 1.5) - (6 if sx > 0 else 0)
            v.c((x, ftop - 1.4, z1 - 0.3), (6, 0.7, 1.2), 'led')
            v.c((x + 1.5, ftop - 2.6, z1 - 0.3), (0.7, 1.4, 1.2), 'led', rot=(0, 0, sx * 30), pivot=(x + 1.8, ftop - 1.4, z1))
    # grille / intakes
    grille = s.get('grille', 'intakes')
    if grille == 'kidney':                                                                          # twin upright grilles with chrome frames
        for sx in (-1, 1):
            x = sx * 1.0 - (5 if sx < 0 else 0)
            v.c((x - 0.3, clr + 2.6, z1 - 0.4), (5.6, 5.4, 0.4), 'chrome'); v.c((x, clr + 2.9, z1 - 0.7), (5, 4.8, 0.4), 'grille')
        for sx in (-1, 1): v.c((sx * (fhw - 2) - (6 if sx > 0 else 0), clr + 0.6, z1 - 0.5), (6, 2, 0.4), 'grille')
    elif grille == 'hex':                                                                           # one big hexagon mouth
        v.c((-9, clr + 0.6, z1 - 0.5), (18, 4.2, 0.4), 'grille'); v.c((-10, clr + 0.4, z1 - 0.3), (20, 0.4, 0.4), 'chrome')
    elif grille == 'bar':                                                                           # slim full-width bar
        v.c((-fhw + 2, clr + 2.2, z1 - 0.5), (2 * fhw - 4, 1.6, 0.4), 'grille')
        v.c((-6, clr + 0.4, z1 - 0.5), (12, 1.6, 0.4), 'grille')
    else:                                                                                           # supercar: three hungry intakes
        v.c((-5, clr + 0.6, z1 - 0.5), (10, 2.2, 0.4), 'grille')
        for sx in (-1, 1): v.c((sx * (fhw - 1.4) - (7 if sx > 0 else 0), clr + 0.4, z1 - 0.5), (7, 3.4, 0.4), 'grille')
    v.c((-0.8, ftop - 1.2, z1 - 0.55), (1.6, 1.2, 0.3), 'accent' if s.get('badge_accent') else 'chrome')   # maker's badge
    # splitter / lip
    v.c((-fhw + 0.5, clr - 0.6, z1 - 0.9), (2 * fhw - 1, 0.6, 3), 'carbon' if s.get('aero') else 'black')
    # tail: lights, diffuser, exhausts, plate
    tl = s.get('tail', 'bar')
    if tl == 'bar':
        v.c((-rhw + 1, rtop - 2.0, z2 - 0.4), (2 * rhw - 2, 0.9, 0.7), 'tail')
    elif tl == 'round':
        for sx in (-1, 1):
            for k in (0, 1): v.c((sx * (rhw - 2.4 - k * 3.6) - (2.8 if sx > 0 else 0), rtop - 3.4, z2 - 0.3), (2.8, 2.8, 0.6), 'tail')
    elif tl == 'blade':
        for sx in (-1, 1): v.c((sx * (rhw - 1) - (8 if sx > 0 else 0), rtop - 1.8, z2 - 0.3), (8, 1.0, 0.7), 'tail')
        v.c((-6, rtop - 1.6, z2 - 0.2), (12, 0.5, 0.6), 'red')
    else:   # 'split': two slim boomerangs
        for sx in (-1, 1):
            x = sx * (rhw - 1.2) - (7 if sx > 0 else 0)
            v.c((x, rtop - 1.6, z2 - 0.3), (7, 0.8, 0.7), 'tail'); v.c((x + (5.4 if sx > 0 else 0.6), rtop - 4, z2 - 0.3), (0.9, 2.6, 0.7), 'tail')
    v.c((-rhw + 1, clr - 0.4, z2 - 3.2), (2 * rhw - 2, 2.2, 3.4), 'carbon' if s.get('aero') else 'black')      # diffuser
    if s.get('aero'):
        for k in range(-2, 3): v.c((k * 4 - 0.25, clr - 0.4, z2 - 3.2), (0.5, 2.6, 3.4), 'carbon')
    ex = s.get('exhaust', 'quad')
    if ex == 'quad':
        for x in (-rhw + 3, -rhw + 5.6, rhw - 5.4, rhw - 2.8): v.c((x - 1.2, clr + 0.3, z2 - 0.6), (2.2, 2.2, 1.4), 'chrome'); v.c((x - 0.8, clr + 0.7, z2 + 0.5), (1.4, 1.4, 0.3), 'black')
    elif ex == 'center':
        for x in (-2.6, 0.4): v.c((x, clr + 3.2, z2 - 0.6), (2.2, 2.2, 1.4), 'chrome'); v.c((x + 0.4, clr + 3.6, z2 + 0.5), (1.4, 1.4, 0.3), 'black')
    elif ex == 'high':
        for x in (-3.2, 1.0): v.c((x, rtop - 4.4, z2 - 0.6), (2.2, 2.2, 1.4), 'chrome'); v.c((x + 0.4, rtop - 4.0, z2 + 0.5), (1.4, 1.4, 0.3), 'black')
    else:   # 'twin'
        for x in (-rhw + 2.4, rhw - 4.6): v.c((x, clr + 0.4, z2 - 0.6), (2.2, 2.2, 1.4), 'chrome')
    v.c((-3.5, clr + (3.6 if ex != 'center' else 6.2), z2 - 0.1), (7, 2, 0.3), 'plate', deco='plate:' + s.get('plate', 'TWD'))
    # sides: shut lines, handles, skirts, intakes
    for sx in (-1, 1):
        for dzl in s.get('doors', []):
            hw = smooth(wid, dzl); top = smooth(belt, dzl)
            v.c((sx * hw - (0.08 if sx > 0 else 0.04), clr + 1.2, dzl), (0.12, top - clr - 1.6, 0.2), 'black')
        for hz in s.get('handles', []):
            hw = smooth(wid, hz); top = smooth(belt, hz)
            v.c((sx * hw - (0.1 if sx > 0 else 0.2), top - 1.6, hz), (0.3, 0.5, 2.0), 'chrome' if not s.get('aero') else 'black')
        fz, rz = wzs[0] + r + 1.6, wzs[-1] - r - 1.6
        hw = min(smooth(wid, fz), smooth(wid, rz))
        v.c((sx * hw - (0.3 if sx > 0 else 0.2), clr - 0.3, fz), (0.5, 1.6, rz - fz), 'carbon' if s.get('aero') else 'black')          # skirt
        it = s.get('side_intake')
        if it:                                                                                      # a big intake in the flank before the rear wheel
            a, b, y0, h = it
            hw = smooth(wid, (a + b) / 2)
            v.c((sx * hw - (0.4 if sx > 0 else 0.0) - (0 if sx > 0 else 0.0), y0, a), (0.4, h, b - a), 'grille')
            v.c((sx * hw - (0.5 if sx > 0 else 0.0) + (0 if sx > 0 else -0.1), y0 + h, a - 0.5), (0.6, 0.5, b - a + 1), 'accent')
        vent = s.get('fender_vent')
        if vent:                                                                                    # vents behind the front wheels
            hw = smooth(wid, vent)
            for k in range(3): v.c((sx * hw - (0.3 if sx > 0 else 0), clr + 2.4 + k * 1.3, vent), (0.3, 0.6, 3.5 - k * 0.6), 'grille')
    # bonnet details
    hv = s.get('hood_vents')
    if hv:
        hz, n = hv
        for k in range(n):
            zz = hz + k * 1.3
            for x in (-6.5, 2.5): v.c((x, smooth(belt, zz) - 0.1, zz), (4, 0.25, 0.45), 'black')
    if s.get('louvres'):                                                                            # rear-window louvres
        a, b = s['louvres']
        for zz in [a + k * 1.6 for k in range(int((b - a) / 1.6))]:
            y = smooth(roof, zz) if roof and roof[0][0] <= zz <= roof[-1][0] else smooth(belt, zz)
            y = max(y, smooth(belt, zz))
            gw = smooth(gwid, zz) if gwid else 6
            v.c((-gw + 0.4, y + 0.05, zz), (2 * gw - 0.8, 0.4, 0.6), 'black')
    if s.get('scoop'):                                                                              # roof scoop
        zz = s['scoop']; y = smooth(roof, zz)
        v.c((-2.5, y, zz), (5, 2.2, 8), 'carbon'); v.c((-2, y + 0.5, zz - 0.1), (4, 1.4, 0.2), 'grille')
    if s.get('stripes'):
        for x in (-4.4, 1.4):
            for zz in range(int(z1), int(z2) - 1, 2):
                y = max(smooth(belt, zz + 1), smooth(roof, zz + 1) if roof and smooth(roof, zz + 1) > smooth(belt, zz + 1) + 0.6 else 0)
                v.c((x, y, zz), (3, 0.12, 2), 'accent')
    if s.get('roof_rails'):
        zf, zr = slices[0][0], slices[-1][0]
        for sx in (-1, 1):
            gw = max(x[3] for x in slices)
            v.c((sx * (gw - 1) - (0.8 if sx > 0 else 0), roof_max, zf + 6), (0.8, 0.8, zr - zf - 6), 'chrome')
    # wings
    wg = s.get('wing')
    if wg == 'big':                                                                                 # tall track wing on swan necks
        y = smooth(belt, z2 - 6) + 6.5
        v.c((-rhw - 0.5, y, z2 - 7.5), (2 * rhw + 1, 0.7, 4.6), 'carbon')
        v.c((-rhw - 0.5, y + 0.7, z2 - 3.4), (2 * rhw + 1, 0.9, 0.5), 'accent')
        for sx in (-1, 1):
            v.c((sx * (rhw + 0.5) - (0.4 if sx > 0 else 0), y - 2, z2 - 8), (0.4, 3.6, 6), 'carbon')                                  # end plates
            v.c((sx * 6 - 0.4, smooth(belt, z2 - 5), z2 - 5.5), (0.8, y - smooth(belt, z2 - 5) + 0.2, 1.4), 'carbon')                     # posts
    elif wg == 'duck':
        v.c((-rhw + 1, rtop, z2 - 2.6), (2 * rhw - 2, 0.9, 2.6), 'accent', rot=(-14, 0, 0), pivot=(0, rtop, z2 - 2.6))
    elif wg == 'active':                                                                            # a hidden blade that sits flush
        v.c((-rhw + 2, rtop + 0.1, z2 - 5), (2 * rhw - 4, 0.4, 3.6), 'carbon')
    # wheels
    i = 0
    for wz in wzs:
        for sx in (-1, 1):
            wheel(v, i, sx * (smooth(wid, wz) - tw / 2 - 0.1), wz, r, tw, sx, s.get('spokes', 10), True)
            i += 1
    return v, M, [f'w{k}' for k in range(i)]


def save_with_mask(v, M, wheels):
    """the normal texture, plus <name>_paint.png: only the painted panels, in white, for the Paint Palette to tint"""
    v.save(M, wheels)
    a = v.paint(dict(M, paint=(MASK_BASE, 'paint'), roofm=((MASK_BASE if M['roofm'] is M['paint'] else M['roofm'][0]), 'paint')))
    b = v.paint(dict(M, paint=((10, 200, 10), 'paint'), roofm=(((10, 200, 10) if M['roofm'] is M['paint'] else M['roofm'][0]), 'paint')))
    pa, pb = a.load(), b.load()
    out = Image.new('RGBA', a.size, (0, 0, 0, 0)); po = out.load()
    for y in range(a.size[1]):
        for x in range(a.size[0]):
            if pa[x, y] != pb[x, y]: po[x, y] = pa[x, y]
    out.save(f'{A}/textures/entity/{v.name}_paint.png', optimize=True)


# ============================================================================ the ten cars
# profiles: (z, value) control points along the car, nose at -L/2. belt = top of the body; width = half width.
CARS = {}

def car(fn):
    CARS[fn.__name__] = fn
    return fn


@car
def velaro_m8():
    """VELARO M8 Competition: a red four-door super-saloon, twin grilles, quad pipes, carbon roof"""
    L = 72
    return sculpt('velaro_m8', dict(paint=(196, 18, 26), accent=(26, 26, 30), black_roof=True, L=L, clr=3.2, r=5.6, tw=4.0, wheels=[-23, 22],
        belt=[(-36, 9.0), (-33, 11.6), (-20, 13.2), (-8, 13.8), (14, 14.0), (28, 13.6), (34, 12.6), (36, 11.0)],
        width=[(-36, 14.4), (-30, 16.0), (-20, 16.4), (20, 16.4), (32, 16.0), (36, 15.0)],
        roof=[(-11, 13.8), (-4, 21.8), (2, 23.0), (15, 23.0), (23, 19.6), (29, 14.2)],
        glass_w=[(-11, 13.6), (2, 12.4), (15, 12.4), (29, 13.4)], b_pillar=8, rear_seats=True,
        lights='wide', grille='kidney', tail='split', exhaust='quad', doors=[-8, 7.5, 21], handles=[-2, 13], plate='M8 COMP',
        spokes=7, rim=(46, 46, 52), caliper=(40, 90, 220), interior=(40, 20, 20), seat=(150, 30, 30)))


@car
def toreno_ursa():
    """TORENO URSA: a low, wide super-SUV with hexagon mouth and Y-shaped lamps"""
    return sculpt('toreno_ursa', dict(paint=(245, 196, 24), accent=(20, 20, 22), black_roof=True, L=76, clr=5.4, r=6.6, tw=4.8, wheels=[-24, 24],
        belt=[(-38, 12.0), (-35, 15.4), (-22, 17.0), (0, 17.4), (26, 17.6), (34, 16.6), (38, 14.6)],
        width=[(-38, 16.0), (-32, 17.6), (-20, 18.0), (22, 18.0), (34, 17.4), (38, 16.4)],
        roof=[(-12, 17.4), (-5, 25.0), (2, 26.0), (20, 25.6), (30, 22.0), (34, 18.0)],
        glass_w=[(-12, 15.4), (2, 14.4), (20, 14.2), (34, 14.8)], b_pillar=8, rear_seats=True,
        lights='y', grille='hex', tail='blade', exhaust='quad', doors=[-9, 8, 22], handles=[-3, 14], plate='URSA V8', aero=True,
        hood_vents=(-30, 5), spokes=10, rim=(30, 30, 34), caliper=(250, 210, 30), roof_rails=False))


@car
def vento_pista():
    """VENTO PISTA 7: a mid-engined track car, red with a white stripe, hood duct, louvres and a fixed wing"""
    return sculpt('vento_pista', dict(paint=(206, 16, 22), accent=(240, 240, 240), L=70, clr=2.4, r=5.4, tw=4.6, wheels=[-22, 22],
        belt=[(-35, 5.6), (-31, 8.2), (-18, 10.0), (-8, 10.6), (8, 11.6), (24, 11.8), (32, 11.2), (35, 10.0)],
        width=[(-35, 13.6), (-28, 16.2), (-20, 16.6), (-6, 15.8), (14, 17.4), (28, 17.2), (35, 15.6)],
        roof=[(-9, 10.6), (-2, 17.2), (4, 18.0), (9, 18.0), (16, 15.4), (26, 12.0)],
        glass_w=[(-9, 12.6), (4, 10.6), (16, 11.0), (26, 12.0)], cap=0.6, aero=True, stripes=True,
        lights='slit', grille='intakes', tail='round', exhaust='center', doors=[-7, 11], handles=[], plate='PISTA 7',
        side_intake=(12, 18.5, 4.0, 4.4), hood_vents=(-28, 4), louvres=(16, 26), wing='duck', spokes=5, rim=(40, 40, 44), caliper=(250, 210, 30)))


@car
def vento_aurora():
    """VENTO AURORA: the hypercar - a teardrop cabin, huge flank intakes, a dropped nose and an active wing"""
    return sculpt('vento_aurora', dict(paint=(190, 10, 18), accent=(20, 20, 22), black_roof=True, L=74, clr=2.0, r=5.6, tw=4.8, wheels=[-23, 24],
        belt=[(-37, 4.6), (-32, 7.0), (-20, 9.0), (-10, 8.6), (6, 11.4), (24, 12.0), (33, 11.4), (37, 9.8)],
        width=[(-37, 12.8), (-30, 16.4), (-20, 17.2), (-6, 14.6), (12, 17.8), (28, 17.6), (37, 15.6)],
        roof=[(-12, 8.6), (-4, 15.6), (3, 17.0), (9, 16.8), (18, 14.4), (30, 12.0)],
        glass_w=[(-12, 10.6), (3, 9.6), (18, 10.4), (30, 11.0)], cap=0.5, aero=True,
        lights='slit', grille='intakes', tail='bar', exhaust='high', doors=[-9, 9], handles=[], plate='AURORA',
        side_intake=(9, 17.5, 3.2, 6.2), fender_vent=-14, louvres=(18, 30), wing='active', spokes=10, rim=(26, 26, 30), caliper=(240, 240, 240)))


@car
def toreno_fulmine():
    """TORENO FULMINE V12: a pure wedge - sharp straight lines, flat hexagon roof, scissor-door look"""
    return sculpt('toreno_fulmine', dict(paint=(110, 200, 30), accent=(16, 16, 18), black_roof=False, L=74, clr=2.2, r=5.6, tw=4.8, wheels=[-23, 23],
        belt=[(-37, 4.4), (-30, 7.0), (-12, 9.6), (4, 11.0), (24, 11.6), (37, 10.6)],
        width=[(-37, 14.0), (-30, 16.6), (-16, 17.0), (-4, 16.0), (18, 18.0), (37, 17.0)],
        roof=[(-12, 9.6), (-6, 14.4), (0, 16.8), (12, 16.8), (24, 13.6), (32, 11.6)],
        glass_w=[(-12, 12.0), (0, 10.0), (12, 10.0), (32, 11.6)], cap=0.5, aero=True,
        lights='y', grille='intakes', tail='split', exhaust='center', doors=[-8, 10], handles=[], plate='V12 SV',
        side_intake=(10, 19, 4.4, 4.6), hood_vents=(-26, 6), louvres=(14, 30), wing='big', spokes=5, rim=(30, 30, 34), caliper=(250, 210, 30)))


@car
def ashcombe_765():
    """ASHCOMBE 765: British, papaya orange, a bubble cabin with dihedral doors, smooth and fast"""
    return sculpt('ashcombe_765', dict(paint=(250, 120, 20), accent=(22, 22, 26), black_roof=True, L=72, clr=2.4, r=5.4, tw=4.6, wheels=[-22, 23],
        belt=[(-36, 5.0), (-31, 7.6), (-18, 9.2), (-8, 9.6), (8, 11.2), (24, 11.6), (32, 11.2), (36, 9.4)],
        width=[(-36, 13.0), (-29, 15.8), (-18, 16.2), (-4, 15.0), (14, 17.0), (28, 16.8), (36, 15.0)],
        roof=[(-10, 9.6), (-3, 16.2), (4, 17.2), (10, 17.0), (20, 14.6), (31, 11.6)],
        glass_w=[(-10, 11.8), (4, 10.2), (20, 10.8), (31, 11.4)], cap=0.6, aero=True,
        lights='slit', grille='bar', tail='blade', exhaust='high', doors=[-8, 9], handles=[], plate='765 LT',
        side_intake=(8, 17, 3.0, 5.0), louvres=(20, 30), wing='active', spokes=10, rim=(24, 24, 28), caliper=(240, 240, 240)))


@car
def liberty_stingfire():
    """LIBERTY STINGFIRE: American mid-engine sports car, deep blue with yellow racing stripes"""
    return sculpt('liberty_stingfire', dict(paint=(26, 64, 190), accent=(250, 200, 30), black_roof=False, L=72, clr=2.6, r=5.4, tw=4.6, wheels=[-22, 22],
        belt=[(-36, 5.6), (-31, 8.4), (-16, 10.2), (-6, 10.4), (10, 11.6), (26, 12.0), (36, 11.0)],
        width=[(-36, 13.4), (-28, 16.0), (-16, 16.4), (-2, 15.6), (16, 17.2), (36, 16.4)],
        roof=[(-9, 10.4), (-2, 16.8), (4, 17.6), (12, 17.2), (22, 14.2), (30, 12.0)],
        glass_w=[(-9, 12.4), (4, 10.8), (22, 11.2), (30, 11.6)], cap=0.6, stripes=True,
        lights='slit', grille='intakes', tail='split', exhaust='quad', doors=[-7, 10], handles=[2], plate='STINGFIRE',
        side_intake=(11, 18.5, 4.4, 4.0), hood_vents=(-27, 3), wing='duck', spokes=7, rim=(190, 194, 200), caliper=(250, 200, 30)))


@car
def kessler_gtr4():
    """KESSLER GT-R4: a rear-engined track coupe, white, round lamps, a huge swan-neck wing"""
    return sculpt('kessler_gtr4', dict(paint=(240, 240, 238), accent=(220, 20, 26), black_roof=False, L=68, clr=2.6, r=5.2, tw=4.4, wheels=[-21, 21],
        belt=[(-34, 6.4), (-30, 8.2), (-20, 9.6), (-12, 10.2), (0, 10.6), (14, 11.4), (26, 11.6), (34, 10.4)],
        width=[(-34, 13.0), (-26, 15.8), (-16, 16.0), (-2, 15.4), (14, 16.8), (28, 16.8), (34, 15.4)],
        roof=[(-12, 10.2), (-4, 17.6), (2, 18.8), (8, 18.6), (18, 15.4), (30, 11.8)],
        glass_w=[(-12, 12.6), (2, 11.0), (18, 11.4), (30, 11.8)], cap=0.6, aero=True, badge_accent=True,
        lights='round', grille='bar', tail='bar', exhaust='center', doors=[-10, 8], handles=[-4], plate='GT-R4',
        hood_vents=(-28, 4), fender_vent=-13, scoop=None, wing='big', spokes=5, rim=(30, 30, 34), caliper=(220, 20, 26)))


@car
def kessler_grandis():
    """KESSLER GRANDIS: a long, low four-door grand tourer, dark grey, a fastback roof"""
    return sculpt('kessler_grandis', dict(paint=(64, 68, 76), accent=(24, 24, 28), black_roof=False, L=78, clr=3.0, r=5.8, tw=4.2, wheels=[-25, 25],
        belt=[(-39, 8.0), (-35, 10.6), (-22, 12.4), (-8, 13.0), (16, 13.4), (32, 13.0), (39, 11.6)],
        width=[(-39, 14.6), (-30, 16.4), (-20, 16.6), (20, 16.8), (34, 16.4), (39, 15.2)],
        roof=[(-14, 13.0), (-6, 20.8), (2, 22.0), (12, 21.6), (24, 18.0), (34, 14.0)],
        glass_w=[(-14, 13.4), (2, 12.2), (24, 12.4), (34, 13.0)], b_pillar=8, rear_seats=True,
        lights='round', grille='bar', tail='bar', exhaust='quad', doors=[-10, 7, 22], handles=[-3, 14], plate='GRANDIS',
        spokes=10, rim=(170, 174, 182), caliper=(40, 40, 44), interior=(70, 50, 36), seat=(120, 84, 56)))


@car
def kessler_terra():
    """KESSLER TERRA: a premium family SUV, black, tall and quick, with roof rails"""
    return sculpt('kessler_terra', dict(paint=(26, 26, 30), accent=(170, 174, 182), black_roof=False, L=76, clr=5.6, r=6.4, tw=4.6, wheels=[-24, 24],
        belt=[(-38, 13.0), (-34, 16.0), (-22, 17.6), (0, 18.0), (28, 18.2), (36, 17.0), (38, 15.4)],
        width=[(-38, 15.6), (-30, 17.2), (-20, 17.4), (24, 17.4), (34, 17.0), (38, 16.2)],
        roof=[(-13, 18.0), (-5, 26.4), (2, 27.6), (24, 27.4), (32, 24.4), (36, 19.0)],
        glass_w=[(-13, 15.0), (2, 14.0), (24, 14.0), (36, 14.6)], b_pillar=8, rear_seats=True, roof_rails=True,
        lights='round', grille='bar', tail='bar', exhaust='twin', doors=[-10, 8, 23], handles=[-3, 15], plate='TERRA',
        spokes=10, rim=(170, 174, 182), caliper=(40, 40, 44), interior=(200, 190, 170), seat=(200, 190, 170)))


# the older cars that can also be repainted
OLD_PAINTABLE = ['car_sedan', 'car_pickup', 'muscle_car', 'sports_gt', 'sports_rs', 'sports_turbo', 'jeep', 'van', 'atv', 'motorcycle', 'superbike_vortex', 'superbike_blaze']

if __name__ == '__main__':
    only = sys.argv[1:]
    for n, fn in CARS.items():
        if only and n not in only: continue
        v, M, w = fn()
        save_with_mask(v, M, w)
        print('built', n)
    if not only or 'old' in only:
        # re-run the old builders with mask saving switched on
        real = V.save
        def patched(self, M, wheels, length=1.0, spin=-360):
            real(self, M, wheels, length, spin)
            if self.name in OLD_PAINTABLE:
                M2 = dict(M); M2.setdefault('roofm', M['paint'])
                a = self.paint(dict(M, paint=(MASK_BASE, 'paint'))); b = self.paint(dict(M, paint=((10, 200, 10), 'paint')))
                pa, pb = a.load(), b.load(); out = Image.new('RGBA', a.size, (0, 0, 0, 0)); po = out.load()
                for y in range(a.size[1]):
                    for x in range(a.size[0]):
                        if pa[x, y] != pb[x, y]: po[x, y] = pa[x, y]
                out.save(f'{A}/textures/entity/{self.name}_paint.png', optimize=True)
        V.save = patched
        MV.sedan(); MV.muscle(); MV.pickup(); MV.jeep(); MV.atv()
        MV.sports('sports_gt', (200, 20, 24), (20, 20, 22)); MV.sports('sports_rs', (20, 60, 170), (230, 230, 230), stripes=True); MV.sports('sports_turbo', (240, 200, 30), (20, 20, 22), spokes=6)
        MV.boxy('van', (236, 236, 236), (40, 80, 160), L=76, W=32, H=8, box_from=0, box_h=15, wbs=(-24, 24), extra=MV.van_extra)
        MV.bike('motorcycle', (20, 20, 24), (200, 200, 205)); MV.bike('superbike_vortex', (40, 200, 60), (20, 20, 22), True); MV.bike('superbike_blaze', (210, 30, 30), (240, 240, 240), True)
        V.save = real
        print('old masks done')


def item_art():
    """kit icons (the car itself, small), key fobs, the Paint Palette, lang"""
    from render_geo import render
    from PIL import ImageDraw
    COL = {'velaro_m8': (196, 18, 26), 'toreno_ursa': (245, 196, 24), 'vento_pista': (206, 16, 22), 'vento_aurora': (190, 10, 18), 'toreno_fulmine': (110, 200, 30),
           'ashcombe_765': (250, 120, 20), 'liberty_stingfire': (26, 64, 190), 'kessler_gtr4': (240, 240, 238), 'kessler_grandis': (64, 68, 76), 'kessler_terra': (26, 26, 30)}
    TITLE = {'velaro_m8': 'Velaro M8 Competition', 'toreno_ursa': 'Toreno Ursa', 'vento_pista': 'Vento Pista 7', 'vento_aurora': 'Vento Aurora', 'toreno_fulmine': 'Toreno Fulmine V12',
             'ashcombe_765': 'Ashcombe 765', 'liberty_stingfire': 'Liberty Stingfire', 'kessler_gtr4': 'Kessler GT-R4', 'kessler_grandis': 'Kessler Grandis', 'kessler_terra': 'Kessler Terra'}
    L = json.load(open(f'{A}/lang/en_us.json'))
    for n, c in COL.items():
        render(f'{A}/geckolib/models/entity/{n}.geo.json', f'{A}/textures/entity/{n}.png', '/tmp/_kit.png', 256, 35, 18)
        im = Image.open('/tmp/_kit.png').convert('RGBA')
        bb = im.getbbox(); im = im.crop(bb)
        s = max(im.size); sq = Image.new('RGBA', (s, s)); sq.alpha_composite(im, ((s - im.width) // 2, (s - im.height) // 2))
        sq.resize((32, 32), Image.LANCZOS).save(f'{A}/textures/item/{n}_kit.png')
        # key fob: a black fob with the car's colour band and a chrome ring
        k = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(k)
        d.ellipse((1, 1, 6, 6), outline=(200, 204, 210, 255)); d.rounded_rectangle((5, 5, 14, 14), 2, fill=(26, 26, 30, 255))
        d.rectangle((6, 8, 13, 10), fill=c + (255,)); k.putpixel((8, 12), (220, 220, 220, 255)); k.putpixel((11, 12), (220, 220, 220, 255))
        k.save(f'{A}/textures/item/{n}_keys.png')
        for it in ('kit', 'keys'):
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"kiyamet:item/{n}_{it}"}}, open(f'{A}/models/item/{n}_{it}.json', 'w'))
            json.dump({"model": {"type": "minecraft:model", "model": f"kiyamet:item/{n}_{it}"}}, open(f'{A}/items/{n}_{it}.json', 'w'))
        L[f'entity.kiyamet.{n}'] = TITLE[n]; L[f'item.kiyamet.{n}_kit'] = TITLE[n] + ' Kit'; L[f'item.kiyamet.{n}_keys'] = TITLE[n] + ' Keys'
        L[f'tooltip.kiyamet.{n}_kit'] = 'Place it on the ground to get the car|Built in the Supercar Showroom of the Vehicle Workshop'
        L[f'tooltip.kiyamet.{n}_keys'] = 'Keys for your vehicle - keep them safe'
    # Paint Palette: a wooden palette with six blobs of paint and a thumb hole
    p = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(p)
    d.ellipse((1, 3, 15, 14), fill=(196, 150, 96, 255), outline=(120, 84, 48, 255)); d.ellipse((3, 9, 5, 11), fill=(0, 0, 0, 0))
    for (x, y), c in zip([(5, 5), (8, 4), (11, 5), (12, 8), (11, 11), (8, 12)], [(220, 30, 30), (250, 210, 30), (40, 90, 230), (60, 200, 60), (240, 240, 240), (150, 60, 200)]):
        d.ellipse((x - 1, y - 1, x + 1, y + 1), fill=c + (255,))
    p.save(f'{A}/textures/item/paint_palette.png')
    json.dump({"parent": "minecraft:item/handheld", "textures": {"layer0": "kiyamet:item/paint_palette"}}, open(f'{A}/models/item/paint_palette.json', 'w'))
    json.dump({"model": {"type": "minecraft:model", "model": "kiyamet:item/paint_palette"}}, open(f'{A}/items/paint_palette.json', 'w'))
    L['item.kiyamet.paint_palette'] = 'Paint Palette'
    L['tooltip.kiyamet.paint_palette'] = 'Right-click a car: next colour · sneak + right-click: previous|13 colours + the factory paint|Craft: red, yellow, blue, green, white dye + planks'
    json.dump(L, open(f'{A}/lang/en_us.json', 'w'), indent=1, ensure_ascii=False)
    json.dump({"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ["minecraft:red_dye", "minecraft:yellow_dye", "minecraft:blue_dye", "minecraft:green_dye", "minecraft:white_dye", "#minecraft:planks"],
               "result": {"id": "kiyamet:paint_palette", "count": 1}}, open(os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/data/kiyamet/recipe/paint_palette.json'), 'w'), indent=1)
    print('item art done')


if __name__ == '__main__' and 'items' in sys.argv[1:]:
    item_art()
