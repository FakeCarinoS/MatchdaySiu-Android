# MatchdaySiu app-icon generator (football x matchday-calendar motif).
# Pure Pillow, supersampled 4x for clean anti-aliasing. Outputs a full size set:
# rounded masters (1024/512/192/96/48), square store master, Android adaptive
# foreground/background layers (432), and a Windows .ico bundle.
import math
import os

from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "appicon")
os.makedirs(OUT, exist_ok=True)

S = 4                 # supersample factor
BASE = 1024           # final master size
W = BASE * S


def px(v):
    return int(round(v * S))


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def pentagon_points(cx, cy, r, rot_deg):
    return [
        (cx + r * math.cos(math.radians(rot_deg + 72 * i)),
         cy + r * math.sin(math.radians(rot_deg + 72 * i)))
        for i in range(5)
    ]


def with_alpha(color, a):
    return (color[0], color[1], color[2], a)


# ---------------------------------------------------------------- background
# Deep pitch-night vertical gradient inside a rounded square.
size = W
img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
grad = Image.new("RGBA", (size, size))
gd = ImageDraw.Draw(grad)
TOP = (16, 112, 62)     # emerald
BOT = (7, 50, 27)       # deep pitch
for y in range(size):
    t = y / (size - 1)
    gd.line([(0, y), (size, y)], fill=lerp(TOP, BOT, t) + (255,))

# Soft radial glow (upper-left) so the ball pops.
glow_mask = Image.new("L", (size, size), 0)
ImageDraw.Draw(glow_mask).ellipse(
    [px(-360), px(-300), px(760), px(900)], fill=110
)
glow_mask = glow_mask.filter(ImageFilter.GaussianBlur(px(120)))
glow_layer = Image.new("RGBA", (size, size), (52, 168, 100, 255))
grad = Image.composite(glow_layer, grad, glow_mask)

# Faint pitch markings on the background (center circle + halfway line).
pitch = Image.new("RGBA", (size, size), (0, 0, 0, 0))
pd = ImageDraw.Draw(pitch)
line_color = with_alpha((255, 255, 255), 26)
pd.line([(0, px(760)), (size, px(760))], fill=line_color, width=px(4))
pd.ellipse(
    [px(660), px(560), px(1500), px(1400)],
    outline=line_color, width=px(4),
)
grad = Image.alpha_composite(grad, pitch)
img = grad

# ------------------------------------------------------------ rounded mask
round_mask = Image.new("L", (size, size), 0)
ImageDraw.Draw(round_mask).rounded_rectangle(
    [0, 0, size - 1, size - 1], radius=px(230), fill=255
)

# ------------------------------------------------------------------- card
CARD_L, CARD_T, CARD_R, CARD_B = px(132), px(216), px(892), px(816)
CARD_R_RADIUS = px(58)
HEADER_H = px(118)

# Soft drop shadow under the card.
shadow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
ImageDraw.Draw(shadow).rounded_rectangle(
    [CARD_L, CARD_T + px(16), CARD_R, CARD_B + px(26)],
    radius=CARD_R_RADIUS, fill=(0, 0, 0, 120),
)
shadow = shadow.filter(ImageFilter.GaussianBlur(px(26)))
img = Image.alpha_composite(img, shadow)

# Card body: white with a very light vertical gradient.
card = Image.new("RGBA", (size, size), (0, 0, 0, 0))
cd = ImageDraw.Draw(card)
for y in range(CARD_T, CARD_B):
    t = (y - CARD_T) / max(1, CARD_B - CARD_T)
    cd.line(
        [(CARD_L, y), (CARD_R, y)],
        fill=lerp((255, 255, 255), (238, 243, 246), t) + (255,),
    )
card_mask = Image.new("L", (size, size), 0)
ImageDraw.Draw(card_mask).rounded_rectangle(
    [CARD_L, CARD_T, CARD_R, CARD_B], radius=CARD_R_RADIUS, fill=255
)
img = Image.composite(card, img, card_mask)

# Header strip (deep navy, rounded top corners only).
header = Image.new("RGBA", (size, size), (0, 0, 0, 0))
hd = ImageDraw.Draw(header)
NAVY = (11, 43, 91)
hd.rounded_rectangle(
    [CARD_L, CARD_T, CARD_R, CARD_T + HEADER_H + CARD_R_RADIUS],
    radius=CARD_R_RADIUS, fill=NAVY + (255,),
)
hd.rectangle(
    [CARD_L, CARD_T + HEADER_H, CARD_R, CARD_T + HEADER_H + CARD_R_RADIUS],
    fill=NAVY + (255,),
)
header_mask = Image.new("L", (size, size), 0)
hm = ImageDraw.Draw(header_mask)
hm.rounded_rectangle(
    [CARD_L, CARD_T, CARD_R, CARD_B], radius=CARD_R_RADIUS, fill=255
)
# Keep only the header band: the mask must not wipe the card body below it.
hm.rectangle([0, CARD_T + HEADER_H, size, size], fill=0)
img = Image.composite(header, img, header_mask)

# Two binder rings rising from the header.
ring = Image.new("RGBA", (size, size), (0, 0, 0, 0))
rd = ImageDraw.Draw(ring)
RING_W, RING_H = px(40), px(96)
for rx in (CARD_L + int((CARD_R - CARD_L) * 0.28), CARD_L + int((CARD_R - CARD_L) * 0.72)):
    rd.rounded_rectangle(
        [rx - RING_W // 2, CARD_T - px(52), rx + RING_W // 2, CARD_T + px(56)],
        radius=RING_W // 2,
        fill=(201, 211, 220, 255),
    )
    rd.rounded_rectangle(
        [rx - RING_W // 2 + px(10), CARD_T - px(52) + px(10),
         rx + RING_W // 2 - px(10), CARD_T + px(56)],
        radius=(RING_W - px(20)) // 2,
        fill=(158, 173, 187, 255),
    )
img = Image.alpha_composite(img, ring)

# ------------------------------------------------------------------- ball
# Classic black-and-white football centered on the card body.
layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
ld = ImageDraw.Draw(layer)

BCX, BCY = (CARD_L + CARD_R) // 2, CARD_T + HEADER_H + px(212)
BR = px(152)

INK = (13, 20, 28)

# Ball base + shading.
ld.ellipse([BCX - BR, BCY - BR, BCX + BR, BCY + BR], fill=(255, 255, 255, 255))
ball_layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
bd = ImageDraw.Draw(ball_layer)
bd.ellipse([BCX - BR, BCY - BR, BCX + BR, BCY + BR], fill=(255, 255, 255, 255))
hl = Image.new("L", (size, size), 0)
ImageDraw.Draw(hl).ellipse(
    [BCX - px(96), BCY - px(118), BCX + px(64), BCY + px(4)], fill=70
)
hl = hl.filter(ImageFilter.GaussianBlur(px(22)))
ball_layer = Image.composite(
    Image.new("RGBA", (size, size), (214, 228, 222, 255)), ball_layer, hl
)
sh = Image.new("L", (size, size), 0)
ImageDraw.Draw(sh).ellipse(
    [BCX - px(40), BCY + px(40), BCX + px(150), BCY + px(160)], fill=54
)
sh = sh.filter(ImageFilter.GaussianBlur(px(20)))
ball_layer = Image.composite(
    Image.new("RGBA", (size, size), (10, 44, 26, 255)), ball_layer, sh
)

# Pattern: center pentagon + 5 surrounding pentagons + seams, clipped to ball.
PENT_C_R = px(56)
PENT_S_R = px(50)
PENT_DIST = px(150)
pattern = Image.new("RGBA", (size, size), (0, 0, 0, 0))
ptd = ImageDraw.Draw(pattern)
for i in range(5):
    ang = -90 + 72 * i
    sx = BCX + PENT_DIST * math.cos(math.radians(ang))
    sy = BCY + PENT_DIST * math.sin(math.radians(ang))
    ptd.polygon(
        pentagon_points(sx, sy, PENT_S_R, ang + 180), fill=INK + (255,)
    )
ptd.polygon(pentagon_points(BCX, BCY, PENT_C_R, -90), fill=INK + (255,))

seam_color = INK + (255,)
for i in range(5):
    ang = -90 + 72 * i
    ar = math.radians(ang)
    ptd.line(
        [
            (BCX + PENT_C_R * math.cos(ar), BCY + PENT_C_R * math.sin(ar)),
            (BCX + (PENT_DIST - PENT_S_R) * math.cos(ar),
             BCY + (PENT_DIST - PENT_S_R) * math.sin(ar)),
        ],
        fill=seam_color, width=px(9),
    )
    ptd.line(
        [
            (BCX + (PENT_DIST + PENT_S_R) * math.cos(ar),
             BCY + (PENT_DIST + PENT_S_R) * math.sin(ar)),
            (BCX + (BR + px(8)) * math.cos(ar), BCY + (BR + px(8)) * math.sin(ar)),
        ],
        fill=seam_color, width=px(9),
    )

ball_mask = Image.new("L", (size, size), 0)
ImageDraw.Draw(ball_mask).ellipse(
    [BCX - BR, BCY - BR, BCX + BR, BCY + BR], fill=255
)
ball = Image.new("RGBA", (size, size), (0, 0, 0, 0))
ball = Image.composite(ball_layer, ball, ball_mask)
pattern = Image.composite(pattern, ball, ball_mask)
ball = Image.alpha_composite(ball, pattern)
ld.ellipse(
    [BCX - BR, BCY - BR, BCX + BR, BCY + BR],
    outline=(13, 20, 28, 200), width=px(5),
)
layer = Image.alpha_composite(layer, ball)

# Soft shadow directly under the ball onto the card.
bshadow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
ImageDraw.Draw(bshadow).ellipse(
    [BCX - px(120), BCY + BR - px(30), BCX + px(120), BCY + BR + px(44)],
    fill=(6, 40, 24, 90),
)
bshadow = bshadow.filter(ImageFilter.GaussianBlur(px(16)))
layer = Image.alpha_composite(bshadow, layer)
# (shadow first, ball above it)
img = Image.alpha_composite(img, bshadow)
img = Image.alpha_composite(img, Image.alpha_composite(
    Image.new("RGBA", (size, size), (0, 0, 0, 0)), ball
))

# ------------------------------------------------------------- final mask
img.putalpha(round_mask)

master = img.resize((BASE, BASE), Image.LANCZOS)
master.save(os.path.join(OUT, "appicon_1024.png"))
for side in (512, 192, 96, 48):
    master.resize((side, side), Image.LANCZOS).save(
        os.path.join(OUT, f"appicon_{side}.png")
    )

# Square (full-bleed) variant for store listings.
square = img.copy()
sq_mask = Image.new("L", (size, size), 255)
square.putalpha(sq_mask)
square.resize((1024, 1024), Image.LANCZOS).save(
    os.path.join(OUT, "appicon_square_1024.png")
)

# ------------------------------------------------------- android adaptive
# Background: gradient full bleed. Foreground: ball motif inside 66% safe zone.
abg = Image.new("RGBA", (432 * S, 432 * S), (0, 0, 0, 0))
agd = ImageDraw.Draw(abg)
for y in range(432 * S):
    t = y / (432 * S - 1)
    agd.line([(0, y), (432 * S, y)], fill=lerp(TOP, BOT, t) + (255,))
abg.resize((432, 432), Image.LANCZOS).save(
    os.path.join(OUT, "android_adaptive_background_432.png")
)

# Foreground: rings + header-less mini calendar chip behind the ball.
fg = Image.new("RGBA", (432 * S, 432 * S), (0, 0, 0, 0))
fd = ImageDraw.Draw(fg)
F = 432
fcx, fcy = F * S // 2, F * S // 2
# mini calendar chip
chip_l, chip_t, chip_r, chip_b = fcx - px(120), fcy - px(128), fcx + px(120), fcy + px(118)
chip_shadow = Image.new("RGBA", (F * S, F * S), (0, 0, 0, 0))
ImageDraw.Draw(chip_shadow).rounded_rectangle(
    [chip_l, chip_t + px(10), chip_r, chip_b + px(16)],
    radius=px(34), fill=(0, 0, 0, 90),
)
chip_shadow = chip_shadow.filter(ImageFilter.GaussianBlur(px(14)))
fg = Image.alpha_composite(fg, chip_shadow)
chip = Image.new("RGBA", (F * S, F * S), (0, 0, 0, 0))
chd = ImageDraw.Draw(chip)
chd.rounded_rectangle(
    [chip_l, chip_t, chip_r, chip_b], radius=px(34), fill=(255, 255, 255, 255)
)
fg = Image.composite(chip, fg, Image.new(
    "L", (F * S, F * S), 0
).point(lambda v: 0))  # noop guard (kept simple below)
chip_mask = Image.new("L", (F * S, F * S), 0)
ImageDraw.Draw(chip_mask).rounded_rectangle(
    [chip_l, chip_t, chip_r, chip_b], radius=px(34), fill=255
)
fg = Image.composite(chip, fg, chip_mask)
# header strip on chip
hh = px(52)
header2 = Image.new("RGBA", (F * S, F * S), (0, 0, 0, 0))
h2d = ImageDraw.Draw(header2)
h2d.rounded_rectangle(
    [chip_l, chip_t, chip_r, chip_t + hh + px(34)], radius=px(34), fill=NAVY + (255,)
)
h2d.rectangle(
    [chip_l, chip_t + hh, chip_r, chip_t + hh + px(34)], fill=NAVY + (255,)
)
fg = Image.composite(header2, fg, chip_mask)
# rings
for rx in (chip_l + int((chip_r - chip_l) * 0.3), chip_l + int((chip_r - chip_l) * 0.7)):
    fd2 = ImageDraw.Draw(fg)
    fd2.rounded_rectangle(
        [rx - px(18), chip_t - px(24), rx + px(18), chip_t + px(26)],
        radius=px(18), fill=(201, 211, 220, 255),
    )
# ball (smaller relative)
br2 = px(86)
b2 = Image.new("RGBA", (F * S, F * S), (0, 0, 0, 0))
b2d = ImageDraw.Draw(b2)
b2d.ellipse([fcx - br2, fcy - br2 + px(6), fcx + br2, fcy + br2 + px(6)],
            fill=(255, 255, 255, 255))
pc = px(32)
ps = px(28)
pdist = px(86)
pat = Image.new("RGBA", (F * S, F * S), (0, 0, 0, 0))
patd = ImageDraw.Draw(pat)
for i in range(5):
    ang = -90 + 72 * i
    sx = fcx + pdist * math.cos(math.radians(ang))
    sy = fcy + px(6) + pdist * math.sin(math.radians(ang))
    patd.polygon(pentagon_points(sx, sy, ps, ang + 180), fill=INK + (255,))
patd.polygon(pentagon_points(fcx, fcy + px(6), pc, -90), fill=INK + (255,))
for i in range(5):
    ang = -90 + 72 * i
    ar = math.radians(ang)
    patd.line(
        [
            (fcx + pc * math.cos(ar), fcy + px(6) + pc * math.sin(ar)),
            (fcx + (pdist - ps) * math.cos(ar), fcy + px(6) + (pdist - ps) * math.sin(ar)),
        ],
        fill=INK + (255,), width=px(6),
    )
bmask2 = Image.new("L", (F * S, F * S), 0)
ImageDraw.Draw(bmask2).ellipse(
    [fcx - br2, fcy - br2 + px(6), fcx + br2, fcy + br2 + px(6)], fill=255
)
fg = Image.composite(Image.alpha_composite(b2, pat), fg, bmask2)
fg.resize((432, 432), Image.LANCZOS).save(
    os.path.join(OUT, "android_adaptive_foreground_432.png")
)

# -------------------------------------------------------------- windows ico
ico_sizes = [16, 24, 32, 48, 64, 128, 256]
master.save(os.path.join(OUT, "app_icon.ico"), sizes=[(s, s) for s in ico_sizes])

print("done ->", OUT)
for name in sorted(os.listdir(OUT)):
    print(" ", name, os.path.getsize(os.path.join(OUT, name)), "bytes")
