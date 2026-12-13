"""
Generates the hi-res sprites in assets/hd: 32x32 frames for the player and the orc, and a 48x51 grass tile.

They are 3x the detail of isometric-trpg (16x17 cells): the atlas pads every region to a 48x51 cell, so drawn at
a third of their size they take exactly the place of the old sprites.

Frames follow the old atlas: front idle 0-1, front attack 2-3, rear idle 4-5, rear attack 6-7.

Run: python tools/gen_hd_sprites.py
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "assets" / "hd"
FRAME = 32
OUTLINE = (0, 0, 0, 0xC0)


def rgb(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


# ---------------------------------------------------------------- palettes

METAL = {"M": rgb("#b4c2cc"), "m": rgb("#7c8d9a"), "g": rgb("#566673"), "W": rgb("#eef4f5"), "B": rgb("#b4c2cc"),
         "G": rgb("#f4b41b"), "y": rgb("#c47d10"), "n": rgb("#664d2a"), "N": rgb("#8a6a3a"), "w": rgb("#4a3518")}

KNIGHT = dict(METAL, **{
    "H": rgb("#6fb0dc"), "h": rgb("#4784b2"), "d": rgb("#3978a8"), "D": rgb("#394778"),
    "s": rgb("#e9a37a"), "S": rgb("#c47a5c"), "e": rgb("#302c2e"),
    "T": rgb("#5a6cb0"), "t": rgb("#394778"), "u": rgb("#2e3d70"),
    "b": rgb("#664d2a"), "p": rgb("#39314b"), "k": rgb("#4a3518"), "K": rgb("#664d2a"),
    "r": rgb("#a93b3b"), "R": rgb("#e6482e"), "q": rgb("#7a2a2e"),
})

ORC = dict(METAL, **{
    "L": rgb("#b6d53c"), "l": rgb("#71aa34"), "c": rgb("#397b44"), "C": rgb("#3c5956"),
    "z": rgb("#302c2e"), "Z": rgb("#4f4a4e"),
    "e": rgb("#f4b41b"), "E": rgb("#302c2e"), "v": rgb("#f4cca1"),
    "r": rgb("#e6482e"), "R": rgb("#a93b3b"), "q": rgb("#7a2a2e"),
    "p": rgb("#664d2a"), "P": rgb("#4a3518"), "k": rgb("#302c2e"),
})


def grid(text):
    return [row for row in text.strip("\n").split("\n")]


class Canvas:
    def __init__(self, palette, w=FRAME, h=FRAME):
        self.palette = palette
        self.img = Image.new("RGBA", (w, h))

    def put(self, g, x, y, flip=False):
        for j, row in enumerate(g):
            for i, ch in enumerate(row[::-1] if flip else row):
                if ch in ". ":
                    continue
                px, py = x + i, y + j
                if 0 <= px < self.img.width and 0 <= py < self.img.height:
                    self.img.putpixel((px, py), self.palette[ch])
        return self

    def outlined(self):
        """A 1-pixel translucent black outline around every opaque pixel, like the old sprites."""
        out = self.img.copy()
        w, h = self.img.size
        for y in range(h):
            for x in range(w):
                if self.img.getpixel((x, y))[3]:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and self.img.getpixel((nx, ny))[3] == 255:
                        out.putpixel((x, y), OUTLINE)
                        break
        return out


# ---------------------------------------------------------------- knight

K_PLUME = grid("""
..Rr
.RRrq
RRrq.
""")

K_HEAD_F = grid("""
...dhhhhhd...
..hHHHhhhhd..
.hHHHhhhhhhd.
.hHHhhhhhhhdD
hHHhhhhhhhhdD
hHhhhhhhhhhdD
hhhhdsssssshD
hhhdssesssedD
hhhdssesssedD
hhhdsssssSsdD
dhhdSssssSSdD
.dhhdddddddD.
..DDDDDDDDDD.
""")

K_HEAD_B = grid("""
...dhhhhhd...
..hHHHhhhhd..
.hHHHhhhhhhd.
.hHHhhhhhhhdD
hHHhhhhhhhhdD
hHhhhhhhhhhdD
hhhhhhhhhhhdD
hhhhhhhhhhddD
hhhhhhhhhhddD
dhhhhhhhhhddD
ddhhhhhhhddDD
.dddddddddDD.
..DDDDDDDDDD.
""")

K_TORSO_F = grid("""
..uMMMmmmu..
.uTMMmmmmmu.
uTTMmmmmmgtu
uTTmmmmmmgtu
uubbbGbbbbuu
.uTtttttttu.
.uTtttttttu.
""")

K_TORSO_B = grid("""
..rRRRRrrr..
.rRRRrrrrrq.
rRRrrrrrrrrq
rRrrrrrrrrrq
rrrrrrrrrrrq
.rrrrrrrrrq.
.qrrrrrrrqq.
""")

K_LEGS = grid("""
.ppp..ppp.
.ppp..ppp.
.ppp..ppp.
.kkk..kkk.
kkkK..kkKk
""")

K_SHIELD_F = grid("""
mMMMMMMm
mRRRRRrm
mRRGGRrm
mGGGGGGm
mRRGGRrm
mRRGGrrm
.mRGGrm.
.mrrrrm.
..mrrm..
...mm...
""")

K_SHIELD_B = grid("""
nNNNNNNn
nNnnnnnn
nNnnnnnn
nwwwwwwn
nNnnnnnn
nnnnnnnn
.nnnnnn.
.nnnnnn.
..nnnn..
...nn...
""")

K_ARM = grid("""
tu
Tu
mm
""")

SWORD_UP = grid("""
.W.
WBM
WBM
WBM
WBM
WBM
WBM
WBM
WBM
WBM
WBM
yGGGy
..n..
.mmm.
.mmm.
..G..
""")

K_ARM_UP = grid("""
mm
mm
Tu
Tu
tu
tu
tu
""")

SWORD_STRIKE = grid("""
...y...........
mmnGWWWWWWWWWW.
mmnGBBBBBBBBBBW
mm.GMMMMMMMMMM.
...y...........
""")

SWOOSH = grid("""
....WWW...
......WW..
.......WW.
........W.
........WW
........W.
.......W..
""")


def knight(front, pose, breath):
    c = Canvas(KNIGHT)
    b = 1 if breath else 0
    lean = {"idle": 0, "raise": -1, "strike": 1}[pose]
    head_y, torso_y = 7 + b, 19 + b
    if front:
        # Behind the body: nothing. Body, then shield (left) and sword arm (right) in front.
        c.put(K_LEGS, 11, 25)
        c.put(K_TORSO_F, 10 + lean, torso_y)
        c.put(K_HEAD_F, 9 + lean, head_y)
        c.put(K_PLUME, 13 + lean, head_y - 3)
        c.put(K_SHIELD_F, 5 + lean, 19 + b)
    else:
        # From behind the shield is on the far side, so draw it first; the cape covers the back.
        c.put(K_SHIELD_B, 5 + lean, 18 + b)
        c.put(K_LEGS, 11, 25)
        c.put(K_TORSO_B, 10 + lean, torso_y)
        c.put(K_HEAD_B, 9 + lean, head_y)
        c.put(K_PLUME, 13 + lean, head_y - 3)
    if pose == "idle":
        c.put(SWORD_UP, 21, 7 + b)
        c.put(K_ARM, 21, 20 + b)
    elif pose == "raise":
        # Sword held straight up over the shoulder.
        c.put(SWORD_UP, 20, -1)
        c.put(K_ARM_UP, 21, 13)
    else:
        c.put(K_ARM, 20, 20)
        c.put(SWORD_STRIKE, 17, 21)
        c.put(SWOOSH, 22, 12)
    return c.outlined()


# ---------------------------------------------------------------- orc

O_HEAD_F = grid("""
......zZz......
.....zZZzz.....
...ccllllcc....
..clLLlllllc...
.clLLllllllcC..
vclLllllllllcC.
vvlllEellEelcC.
.vllleellleelC.
.clllllllllllC.
.cllvlllllvlcC.
..cllvccccvcC..
...ccccccccC...
""")

O_HEAD_B = grid("""
......zZz......
.....zZZzz.....
...ccllllcc....
..clLLlllllc...
.clLLllllllcC..
vclLllllllllcC.
vvllllllllllcCv
.vlllllllllccCv
.cllllllllllcC.
.cllllllllllcC.
..clllllllccC..
...ccccccccC...
""")

O_TORSO_F = grid("""
...rrrrrrrR...
.crRRRRRRRRqc.
clLllllllllccC
clLlllllcllccC
cllllllcllllcC
.clllllllllcC.
.PpppppppppPP.
.PpppPPppppPP.
""")

O_TORSO_B = grid("""
...rrrrrrrR...
.crRRRRRRRRqc.
clLllllllllccC
clLlllcllllccC
clllllcllllccC
.cllllcllllcC.
.PpppppppppPP.
.PpppppppppPP.
""")

O_LEGS = grid("""
.cll...cll.
.cll...cll.
.ccl...ccl.
kkkk...kkkk
""")

O_ARM_L = grid("""
.cl.
clL.
cll.
.lL.
.ll.
""")

O_ARM_R = grid("""
lc.
Llc
llc
LlC
""")

CLEAVER_DOWN = grid("""
..nn.....
..nn.....
..nn.....
..wn.....
gmmmMMW..
gmmmmMW..
gmmmmmW..
.gmmmMW..
..ggmW...
""")

CLEAVER_RAISED = grid("""
.WWWWW.
WMMMmmg
WMmmmmg
WMmmmmg
.gmmmg.
..ggnn.
....nn.
....nn.
""")

O_ARM_UP = grid("""
ll.
Llc
Llc
llc
lcC
lcC
""")

CLEAVER_STRIKE = grid("""
.......WWWW.
.......WMMmg
nnnnnnnWMmmg
nnnnnnnWmmmg
.......Wmmmg
........ggg.
""")


def orc(front, pose, breath):
    c = Canvas(ORC)
    b = 1 if breath else 0
    lean = {"idle": 0, "raise": -1, "strike": 1}[pose]
    torso_y, head_y = 18 + b, 8 + b
    c.put(O_LEGS, 10, 26)
    c.put(O_TORSO_F if front else O_TORSO_B, 8 + lean, torso_y)
    c.put(O_HEAD_F if front else O_HEAD_B, 7 + lean, head_y)
    c.put(O_ARM_L, 5 + lean, torso_y + 2)
    if pose == "idle":
        c.put(O_ARM_R, 21, torso_y + 2)
        c.put(CLEAVER_DOWN, 20, torso_y + 4)
    elif pose == "raise":
        c.put(CLEAVER_RAISED, 17, 2)
        c.put(O_ARM_UP, 21, 10)
    else:
        c.put(O_ARM_R, 21, torso_y + 2)
        c.put(CLEAVER_STRIKE, 20, torso_y + 2)
        c.put(SWOOSH, 22, 9)
    return c.outlined()


# ---------------------------------------------------------------- grass tile

TILE_W, TILE_H, TUFT = 48, 51, 3


def grass_tile(seed=7):
    """An isometric cube: a 48x24 grass top face and 24-pixel dirt sides, plus 3 rows for tufts above."""
    rnd = random.Random(seed)
    img = Image.new("RGBA", (TILE_W, TILE_H))
    g_dark, g_mid, g_light, g_hi = rgb("#397b44"), rgb("#71aa34"), rgb("#8fc23a"), rgb("#b6d53c")
    d_left, d_left2, d_right, d_right2 = rgb("#7a444a"), rgb("#6b3c45"), rgb("#5e3643"), rgb("#472d3c")
    stone, stone_hi, speck = rgb("#a05b53"), rgb("#bf796d"), rgb("#302c2e")

    def half_width(r):
        # 2:1 staircase: 2 pixels per side per row; r counts rows from the diamond's top vertex
        return 2 * (r + 1) if r < 12 else 2 * (24 - r)

    top = {}
    for r in range(24):
        hw = half_width(r)
        for x in range(24 - hw, 24 + hw):
            top[(x, TUFT + r)] = r
    side = {}
    for x in range(TILE_W):
        # top-face lower edge and cube bottom edge at this column
        dx = x - 23.5 if x < 24 else x - 24.5
        rows_from_center = int(abs(dx) // 2)
        y0 = TUFT + 12 + (11 - rows_from_center)  # first row under the top face
        y1 = y0 + 24
        for y in range(y0 + 1 if False else y0, y1 + 1):
            if (x, y) not in top and y < TILE_H:
                side[(x, y)] = y - y0

    # Dirt sides: left face lit, right face shaded, with stones and specks.
    for (x, y), depth in side.items():
        left = x < 24
        base, alt = (d_left, d_left2) if left else (d_right, d_right2)
        col = alt if (rnd.random() < 0.08 + depth * 0.012 or (y + x // 6) % 7 == 0 and rnd.random() < 0.6) else base
        img.putpixel((x, y), col)
    for _ in range(9):
        x, y = rnd.choice(list(side))
        if side[(x, y)] < 4:
            continue
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            p = (x + dx, y + dy)
            if p in side:
                img.putpixel(p, stone)
        if (x, y) in side:
            img.putpixel((x, y), stone_hi)
    for _ in range(14):
        p = rnd.choice(list(side))
        if side[p] > 3:
            img.putpixel(p, speck)
    # Edge between the two side faces.
    for (x, y), depth in side.items():
        if x == 24 and depth > 1:
            img.putpixel((x, y), d_left2)
    # Grass drips over the top of the sides.
    for x in range(TILE_W):
        col_side = sorted(y for (sx, y) in side if sx == x)
        if not col_side:
            continue
        drip = 1 + (rnd.random() < 0.45) + (rnd.random() < 0.2)
        for i in range(drip):
            img.putpixel((x, col_side[i]), g_dark if i == drip - 1 else g_mid)

    # Grass top: mid green, mottled, a light rim on the front edges and blades.
    for (x, y), r in top.items():
        n = rnd.random()
        col = g_mid if n < 0.78 else g_light if n < 0.94 else g_dark
        img.putpixel((x, y), col)
    for (x, y), r in top.items():
        below_out = (x, y + 1) not in top
        if below_out:
            img.putpixel((x, y), g_hi)
    pts = list(top)
    for _ in range(26):
        x, y = rnd.choice(pts)
        # a 2-3 pixel blade: dark root, light tip
        h = rnd.choice((2, 3))
        for i in range(h):
            p = (x, y - i)
            if p in top:
                img.putpixel(p, g_dark if i == 0 else g_hi if i == h - 1 else g_light)
    # Tufts poking above the top vertex.
    for x, h in ((21, 2), (23, 4), (24, 3), (27, 2)):
        for i in range(h):
            y = TUFT + 1 - i
            if 0 <= y:
                img.putpixel((x, y), g_hi if i == h - 1 else g_light)
    return img


# ---------------------------------------------------------------- output

def strip(draw):
    frames = []
    for front in (True, False):
        for pose, breath in (("idle", False), ("idle", True), ("raise", False), ("strike", False)):
            frames.append(draw(front, pose, breath))
    sheet = Image.new("RGBA", (FRAME * 8, FRAME))
    for i, f in enumerate(frames):
        sheet.paste(f, (i * FRAME, 0))
    return sheet


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    player, orc_sheet, grass = strip(knight), strip(orc), grass_tile()
    player.save(OUT / "player.png")
    orc_sheet.save(OUT / "orc.png")
    grass.save(OUT / "grass.png")

    # One packed page for libGDX: player row, orc row, grass below.
    page = Image.new("RGBA", (256, 128))
    page.paste(player, (0, 0))
    page.paste(orc_sheet, (0, 33))
    page.paste(grass, (0, 66))
    page.save(OUT / "fridium-hd.png")

    # Every region is padded to the old 16x17 cell at 3x (48x51). Characters sit where the old ones did: centered,
    # with their feet 9 pixels up.
    lines = ["fridium-hd.png", "size:256,128", "filter:Nearest,Nearest", "repeat:none"]
    for name, y0 in (("player", 0), ("orc", 33)):
        for i in range(8):
            lines += [name, f"index:{i}", f"bounds:{i * FRAME},{y0},{FRAME},{FRAME}", "offsets:8,8,48,51"]
    lines += ["grass", f"bounds:0,66,{TILE_W},{TILE_H}", f"offsets:0,0,{TILE_W},{TILE_H}"]
    (OUT / "fridium-hd.atlas").write_text("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
