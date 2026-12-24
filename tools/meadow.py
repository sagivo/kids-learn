"""Landscape and portrait stages for Pip and Maple."""
from math import pi, sin, cos
from random import Random
from paint import *

rand = Random(62)


def cloud(x, y, size):
    body = "M-120 0C-151 0 -145 -38 -110 -37C-115 -66 -80 -87 -51 -69C-22 -134 64 -108 66 -48C88 -66 122 -48 120 -24Q154 -19 138 0Q100 8 -120 0"
    s = path(body, "fffef3")
    s += path("M-135 -17Q-126 -6 -102 -18Q-82 -6 -50 -16Q-22 2 49 -24Q74 -12 91 -29Q104 -9 119 -24Q154 -19 138 0Q100 8 -120 0Q-136 -3 -135 -17", "ecf9f5")
    s += oval(-122, 22, 34, 5, "fffef3") + oval(-63, 22, 12, 4, "fffef3")
    return at(s, x, y, size)


def butterfly(x, y, size, angle, color1, color2):
    s = ""
    for d in [-1, 1]:
        wings = path("M0 0Q10 -44 32 -32Q48 -13 15 3Q32 23 17 26Q9 28 0 5", color1)
        wings += path("M0 0Q18 -31 32 -32Q44 -5 14 2Q29 14 21 24Q10 20 0 1", color2, .66)
        wings += dot(25, -21, 4, "fffcda") + dot(15, -10, 2.5, "fffbc5")
        s += group(wings, f"scale({d} 1)")
    s += stroke("M-8 -19Q0 -17 0 -5Q0 -17 8 -19", "63446b", 2.6)
    s += oval(0, 1, 4.8, 13, "63446b")
    return at(s, x, y, size, angle)


def pine(x, y, size, color1, color2):
    s = rect(-5, -52, 10, 52, 4, color2)
    for level in range(3):
        top = -144+level*33
        w = 31+level*8
        s += path(f"M0 {top}Q-5 {top-5} -{w} {top+49}Q-{w+8} {top+64} 0 {top+61}Q{w+8} {top+64} {w} {top+49}Q7 {top-5} 0 {top}", color1)
        s += path(f"M0 {top}V{top+61}Q{w+8} {top+64} {w} {top+49}Q7 {top-5} 0 {top}", color2)
    return at(s, x, y, size)


def bush(x, y, size, colors, dots=4):
    a, b, c = colors
    s = oval(0, 0, 68, 36, b)
    for u, v, r in [(-48, -13, 39), (-17, -38, 49), (33, -24, 44), (60, -2, 33)]:
        s += dot(u, v, r, a)
        s += dot(u, v+6, r, b)
    s += path("M-79 10Q-75 -24 -43 -28Q-4 -75 29 -39Q43 -31 50 -17Q78 -24 88 12Q94 31 69 34Q-1 66 -79 28Z", c, .8)
    for _ in range(dots):
        u = rand.randrange(-63, 52)
        v = rand.randrange(-44, 10)
        s += oval(u, v, 6, 3, a, .7, rand.choice([24, -35]))
    return at(s, x, y, size)


def deciduous(x, y, size, colors):
    a, b, c = colors
    s = bush(4, -134, 1.04, colors, 14)
    s += bush(-35, -91, .63, colors, 3) + bush(50, -91, .56, colors, 6)
    s += path("M-17 -2 Q-6 -14 -7 -71 L-55 -112Q-59 -120 -48 -115L-8 -90L-7 -153Q-5 -164 2 -156L8 -103L45 -128Q53 -131 48 -122L8 -85L12 -16L25 -2Z", "875f43")
    s += stroke("M-5 -13L-3 -76M-3 -91V-128M11 -93L28 -108", "d59a60", 4, .8)
    return at(s, x, y, size)


def grass(x, y, size, color):
    return at(path("M-20 3Q-20 -7 -31 -16Q-10 -16 -5 0Q-4 -20 17 -26Q9 -11 8 1Q14 -6 30 -6L22 4Z", color), x, y, size)


def mushroom(x, y, size, angle):
    s = oval(0, -4, 25, 8, "487838", .4)
    s += path("M-10 -39Q-20 -16 -15 -1Q2 7 16 -1Q19 -17 11 -39", g("stalk"))
    s += path("M-41 -31C-49 -44 -24 -78 0 -79C24 -79 47 -42 41 -31Q-1 -12 -41 -31", g("cap"))
    s += oval(-20, -51, 10, 7, "fffadf", angle=-38) + oval(3, -68, 9, 6, "fffadf")
    s += dot(20, -48, 6.5, "fffadf") + dot(0, -37, 4.5, "ffe0a1")
    return at(s, x, y, size, angle)


def frame(h, tall, right):
    # All foliage is drawn inward from the left edge; mirror to frame the right.
    base = int(h * (.69 if right else .73))
    r = .63 if tall else 1
    s = group(
        path(f"M-140 -50 L-7 {base-21}Q42 {base+10} 91 {base-2}Q36 {base-47} 44 {base-150}Q42 {base-280} 99 {base-500}L81 -40Z", g("bark"))
        + stroke(f"M26 {base-67}Q13 {base-260} 43 {base-386}T74 8", "724334", 12, .52)
        + stroke(f"M35 {base-182}Q42 {base-330} 66 {base-401}", "ecb972", 7, .7)
        + path("M71 139Q187 167 260 65Q230 168 65 209", "8c573b")
        + stroke("M81 170Q137 163 191 140", "c58647", 8),
        f"scale({r} 1)",
    )
    if not tall:
        s += at(bush(0, 0, 1, ["97cd64", "56ae56", "279367"]), 38, 245 if right else 301, 1.3)
        s += bush(-30, 160, 1.22, ["a2d94f", "5bb759", "359b62"])
        for u, v, scale, angle in [(105, 214, .8, -140), (126, 210, .72, 125), (190, 148, .62, 152)]:
            s += leaf(u, v, scale, angle, "418c53", "337f54")
    tree = ""
    for x, y, size in [(11, 111, 1.59), (133, 58, 1.46), (240, 13, 1.35), (345, -41, 1.1)]:
        tree += bush(x, y, size, ["9ad25a", "62b547", "359751"], 15)
    tree += bush(26, -3, 1.5, ["bee064", "91cf4c", "69bd43"], 11)
    tree += bush(165, -17, 1.3, ["c6e676", "95d75d", "72bd47"], 15)
    tree += leaf(234, 76, 1, 124, "8ad245", "53a849") + leaf(275, 48, .7, 94, "a1d652", "63aa46")
    tree += leaf(66, 164, .98, 188, "569e41", "318548") + leaf(68, 165, .83, 126, "83bc3d", "4b9a41")
    s += group(tree, f"scale({r})")
    return s


def corner(h, tall, right):
    s = bush(68, h-37, 1.64, ["91cb4d", "55b446", "299761"], 15)
    s += bush(160, h+11, 1.28, ["b5de55", "7cbd3e", "4d9e46"], 14)
    for x, angle, scale in [(30, 28, 4.5), (66, -8, 3.2), (65, 47, 3.6), (85, 77, 3.35), (161, 32, 1.85)]:
        s += leaf(x, h, scale, angle, "53b76d", "237f5d")
    s += mushroom(142, h-36, 1.32, 9)
    s += mushroom(196, h-24, .86, -12)
    s += grass(158, h-17, 1.2, "5ca835")
    for x, y, r in [(22, 40, 25), (70, 64, 29), (94, 24, 18), (283, 41, 17)]:
        s += flower(x, h-y, r, "ffadab" if right else "fffdf1", "ffba46", -23)
    if tall:
        s = group(s, f'translate(0 {h*.33}) scale(.67)')
    return s


def draw(tall):
    w, h = (860, 1400) if tall else (1600, 1000)
    s = "<defs>" + "".join([
        grad("sky", "89dafa", "c8f2f4", "fffbd9"),
        grad("hill", "b1de7c", "6abf7a"), grad("front", "abda58", "68bb4c"),
        grad("lawn", "c6e969", "adde63", "81c74e"),
        grad("path", "e6c578", "ffe5a3", "f8ce7d"),
        grad("cap", "ff9958", "ef4f30"), grad("stalk", "d99d56", "fff0bb"),
        grad("bark", "955430", "b07743", "754336", x=100, y=0),
        grad("sun", "ffed77", "ffca46"),
    ]) + "</defs>"
    s += rect(0, 0, w, h*.59, 0, g("sky"))
    if not tall:
        x, y = 1310, 238
        sun = dot(x, y, 108, "fffaab", .38)
        for i in range(12):
            sun += group(stroke(f"M{x} {y-82}v-13", "ffdc58", 8), f"rotate({30*i} {x} {y})")
        sun += dot(x, y, 64, g("sun"))
        sun += stroke(f"M{x-40} {y-25}q4 -12 24 -20", "fffcbb", 6)
        s += sun + cloud(1381, 305, .68) + cloud(234, 270, .93)
        s += cloud(443, 402, .56) + cloud(1130, 372, .41)
        for x, y, z in [(393, 111, .8), (435, 83, .52)]:
            s += at(stroke("M-17 -9Q-6 -9 0 1Q8 -11 19 -9", "448da1", 4), x, y, z, -10)
    else:
        s += cloud(116, 334, .65) + cloud(w-143, 243, .8) + cloud(459, 518, .75)
    # Distant layers scaled to keep the horizon behind the guides.
    layers = path("M0 470Q180 328 428 480T928 461Q1230 293 1600 479V760H0", "9adbcc")
    for i in range(54):
        x = i*31
        y = 514+32*sin((x-420)/157)
        layers += pine(x, y, rand.uniform(.18, .59), "8ccfc2", "81c9bd")
    layers += path("M0 495Q230 399 544 527T1130 501Q1360 411 1600 470V745H0", g("hill"))
    for i in range(44):
        x = i*38
        y = 592+30*sin((x-400)/151)
        layers += pine(x, y, rand.uniform(.32, .9), "69bf93", "50b28d")
    layers += path("M0 503C395 491 507 694 984 555Q1220 494 1600 561V808H0", g("front"))
    for i in range(28):
        x = i*65
        y = 600+19*sin(x/79)
        layers += bush(x, y, rand.uniform(.44, 1), ["9dd86b", "6fc360", "54aa5c"])
    layers += path("M0 564 Q399 602 730 612Q1192 614 1600 553V1000H0", g("lawn"))
    layers += path("M806 609C594 646 959 659 723 729C594 768 546 842 882 875Q1120 896 895 1000H1240C1342 840 986 826 839 801C720 783 776 764 832 729C935 656 668 640 816 609Z", g("path"))
    layers += path("M0 704Q335 700 655 800Q786 845 604 869Q394 891 732 1000H0", "bce555", .43)
    layers += path("M1600 735Q1361 745 1149 803Q1410 848 1409 1000H1600Z", "a6de59", .65)
    for _ in range(360):
        x, y = rand.randrange(1600), rand.randrange(616, 1004)
        if 619 < x < 1250 and y > 677:
            continue
        layers += oval(x, y, (y-480)*rand.uniform(.007, .04), rand.uniform(1, 3), rand.choice(["ecff9b", "5da844", "83bf40"]), .44)
    for x, y, size in [(110, 617, 1.46), (224, 612, 1), (320, 600, .63), (1471, 611, 1.25), (1359, 613, .84)]:
        layers += deciduous(x, y, size, ["a0d749", "70c143", "47a955"])
    for x in [27, 109, 183, 252, 1371, 1456, 1534, 1597]:
        layers += bush(x, 608, rand.uniform(.6, 1.2), ["c5eb5b", "7cc641", "58ac43"], 13)
    s += group(layers, f"scale({w/1600} {h/1000})")
    for right in [False, True]:
        flip = f"translate({w} 0) scale(-1 1)" if right else ""
        s += group(frame(h, tall, right), flip)
        scale = .57 if tall else 1
        side = bush(41, 702, 1.07, ["afdf4a", "6ac341", "4da941"], 16)
        side += bush(10, 784, .92, ["9adc65", "49b75b", "268c54"], 10)
        side += grass(104, 760, 1.4, "6fb334")
        s += group(group(side, f"scale({scale} {h/1000})"), flip)
    for _ in range(52):
        x, y = rand.randrange(1, w), rand.randrange(int(h*.8), h)
        if not tall and .48 < x/w < .79:
            continue
        s += grass(x, y, rand.uniform(.17, .62), rand.choice(["80c341", "9ace44", "69b446"]))
    for x, y, size in [(91, 807, 16), (124, 820, 11), (368, 889, 15), (485, 922, 9), (588, 957, 12),
                       (1505, 805, 20), (1446, 851, 10), (1303, 897, 16), (1264, 921, 9), (1344, 942, 19)]:
        x = w*x/1600
        y = h*y/1000
        s += stroke(f"M{x} {y} q4 9 -2 24", "519943", 3)
        s += flower(x, y, size, rand.choice(["ffffff", "ff9c86", "ffdb4a"]), angle=x%52)
    for right in [False, True]:
        flip = f"translate({w} 0) scale(-1 1)" if right else ""
        s += group(corner(h, tall, right), flip)
    if not tall:
        s += stroke("M85 410Q131 445 147 397T114 376T192 364", "fffef1", 4, .96, "4 11")
        s += butterfly(205, 345, .9, 29, "ff917c", "fa5248")
        s += butterfly(1468, 447, .75, -28, "ffe373", "fb9e2c")
    else:
        s += butterfly(89, 458, .86, 21, "ff9c7e", "f86d50")
    render("grove_tall" if tall else "grove", w, h, s, 1.5, 3.6, True)


if __name__ == "__main__":
    draw(False)
    draw(True)
