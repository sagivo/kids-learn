"""Illustrated reading and math covers. The large type is drawn as paths."""
from paint import *

DEFS = "<defs>" + "".join([
    grad("violet", "b29af5", "cfb9fd", "ead9ff"),
    grad("warm", "ffcd63", "ffdf8d", "fff0c2"),
    grad("pink", "ff9a77", "ff5b5a", "f44746"),
    grad("mint", "4eecd1", "1fc0b3", "09999b"),
    grad("gold", "ffec74", "ffc142", "ff9928"),
    grad("blue", "76cbfa", "258deb", "3560da"),
    grad("book", "7c86f4", "6041b8", "422999"),
    grad("page", "fffdf6", "fff3d8", "ffdbac", x=85, y=30),
    grad("page2", "f9cf9e", "ffefd6", "fffdf7", x=50, y=-4),
    grad("frame", "cf8753", "ffd285", "f98d42", x=85, y=20),
]) + "</defs>"


def sparkle(x, y, size, color, angle=0):
    return at(path("M0 -26 Q3 -3 21 0Q3 3 0 26 Q-4 3 -21 0Q-4 -4 0 -26", color), x, y, size, angle)


def star(x, y, size, angle):
    d = "M-7 -22 Q0 -37 7 -22L12 -13L24 -11Q39 -10 26 2L18 10L20 22Q22 35 8 27L0 23L-10 28Q-23 34 -19 19L-17 10L-27 0Q-37 -11 -22 -12L-11 -13Z"
    s = group(path(d, "ef8e23"), "translate(0 4)") + path(d, g("gold"))
    s += stroke("M-3 -18L1 -24M-25 -7L-17 -8", "fffca4", 4)
    return at(s, x, y, size, angle)


def book():
    s = oval(268, 320, 180, 27, "7654ac", .22)
    for side in [-1, 1]:
        p = path("M270 219Q199 182 92 211Q81 215 82 222L99 314Q102 327 116 324Q213 304 253 338L270 338Z", g("book"))
        p += path("M270 212Q182 174 95 202Q79 205 83 216L100 303Q102 314 117 312Q214 297 255 329L270 329Z", "8c71f2")
        p += path("M263 322Q200 294 111 303L97 211L268 220Z", "ce8052")
        p += path("M266 319Q184 289 111 296L99 207Q194 181 266 213Z", "ffcd8e")
        p += stroke("M117 288Q185 278 247 304M106 271Q181 256 235 283", "ecad68", 3.5)
        p += path("M268 315Q216 277 114 283L103 201Q200 177 268 216Z", "fff5d4")
        p += path("M268 308Q210 266 119 276L108 195Q204 175 266 215Z", "ffdca1")
        p += path("M270 316Q209 262 127 266L115 178Q216 161 270 212Z", g("page" if side == 1 else "page2"))
        for i in range(3):
            p += stroke(f"M{149+i*2} {206+i*17}Q198 {203+i*17} 243 {224+i*17}", "e3ad73", 5, .56)
        if side == -1:
            p += path("M166 270L189 274L192 329L180 316L169 325Z", "f94258")
            p += stroke("M172 279L175 307", "ff7e69", 3)
        s += p if side == 1 else group(p, "translate(540 0) scale(-1 1)")
    s += stroke("M270 215V310", "d39164", 3.5)
    s += stroke("M250 326Q267 322 289 326", "4131a6", 4)
    return s


def abacus():
    s = ""
    for v, col, left in [(194, "pink", 1), (240, "blue", 2), (286, "mint", 3)]:
        s += rect(126, v-3, 300, 11, 6, "a95934")
        s += rect(128, v-5, 300, 5, 2, "ffd190")
        for i in range(5):
            u = 155 + 37*i + (78 if i >= left else 0)
            s += oval(u+1, v+3, 17, 23, "ae5836", .63)
            s += oval(u, v, 17.3, 22, g(col))
            s += oval(u-5.5, v-9, 5, 7, "ffffff", .73, 26)
    for u in [104, 406]:
        s += rect(u-2, 155, 35, 173, 12, "a35132")
        s += rect(u-5, 145, 33, 174, 13, g("frame"))
        s += rect(u+1, 155, 5, 147, 2, "ffe7a0", .68)
        s += rect(u-16, 311, 59, 21, 9, "a8542a")
        s += rect(u-18, 306, 59, 19, 9, g("frame"))
    s += rect(98, 144, 336, 25, 9, "bb6234")
    s += rect(96, 138, 336, 24, 9, "ffb254")
    s += rect(104, 140, 320, 5, 3, "ffe395")
    for u in [116, 412]:
        s += dot(u, 151, 6, "b05c37") + dot(u-1, 149, 5, "e09455")
    return oval(269, 325, 200, 19, "c88043", .3) + group(s, "rotate(-4 270 260)")


def letter(ch, x, y, angle, scale, col, shade):
    d, shine = {
        "A": ("M-44 54L-6 -42Q0 -57 7 -41L44 54 M-30 28H30", "M-36 21L-14 -33"),
        "B": ("M-30 -46V51 M-30 -46H2C47 -46 44 -1 7 -1H-30H10C51 -1 49 51 7 51H-30", "M-34 -41V-2 M-20 -52H3"),
        "C": ("M36 -33C6 -71 -47 -40 -43 6 C-39 53 5 70 39 34", "M-45 -11Q-39 -44 -6 -54"),
        "1": ("M-28 -18L5 -48V48H-23H35", "M-28 -25L-1 -50"),
        "2": ("M-39 -23C-30 -61 28 -57 32 -28 C40 14 -26 15 -39 48H39", "M-41 -29Q-26 -58 -1 -54"),
        "3": ("M-32 -36C0 -64 45 -44 33 -16Q26 0 0 0C58 0 41 73 -32 40", "M-31 -43Q-13 -60 10 -53"),
    }[ch]
    s = ""
    for i in range(12, 0, -3):
        s += group(stroke(d, shade, 34), f"translate({i*.24} {i})")
    # Use a group with a single object bounding box for the face gradients.
    s += stroke(d, g(col), 34) + stroke(shine, "fffddd", 6, .65)
    return at(s, x, y, scale, angle)


def cover(reading):
    s = DEFS + rect(0, 0, 540, 370, 0, g("violet" if reading else "warm"))
    s += dot(267, 226, 192, "ffffff", .16) + dot(267, 226, 154, "ffffff", .18)
    for direction in [1, -1]:
        cloud = path("M-10 69C29 55 45 74 48 92Q72 86 79 105H-10", "ffffff", .42)
        cloud += path("M-10 186C39 157 55 195 56 219Q113 208 126 245C193 221 211 277 215 283H-10", "ffffff", .42)
        cloud += path("M-10 285Q18 254 67 270T122 311Q182 270 292 343V390H-10",
                      "a085df" if reading else "ffa94d", .67)
        s += cloud if direction == 1 else group(cloud, "translate(540 26) scale(-1 1)")
    for x, y, r in [(82, 47, 6), (105, 151, 4), (44, 178, 5), (406, 37, 5), (451, 139, 4), (478, 223, 8)]:
        s += dot(x, y, r, "fffef2", .91)
    s += star(75, 129, .87, -11) + star(461, 83, .74, 14)
    s += sparkle(119, 72, .71, "ffffff", -15) + sparkle(427, 174, .9, "ffffff", 7)
    s += sparkle(64, 252, .9, "ffffff", 7) + sparkle(482, 282, .7, "ffffff", -6)
    if reading:
        s += book()
        s += letter("A", 172, 115, -14, .98, "pink", "bd3452")
        s += letter("B", 271, 92, 5, 1.0, "gold", "e17425")
        s += letter("C", 370, 119, 14, .98, "mint", "107c85")
        s += sparkle(213, 154, .62, "fffce2")
    else:
        s += abacus()
        s += letter("1", 172, 85, -12, .84, "mint", "09747e")
        s += letter("2", 262, 71, 1, .83, "pink", "c2353a")
        s += letter("3", 358, 72, 10, .75, "blue", "3340aa")
    render("reading" if reading else "math", 540, 370, s, 2, 3.8, True)


if __name__ == "__main__":
    cover(True)
    cover(False)
