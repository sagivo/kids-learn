"""Draw Pip and Maple in their listening and smiling poses."""
from paint import *

INK = "392737"
CREAM = "fff2d6"
DEFS = "<defs>" + "".join([
    grad("eye", "281c2c", "342432", "704039"),
    grad("cream", "fffdf3", "fff1d9", "ffd8b0"),
    grad("white", "fffef4", "fff9e9", "f1d5bf"),
    grad("sea", "64dbc9", "26a7aa", "137892", x=30),
    grad("deep", "218e9a", "155679"),
    grad("orange", "ffc04f", "ff883a", "df4b27", x=36),
    grad("tail", "ffb238", "fa762f", "ce4327", x=46),
    grad("brown", "d99359", "b86a43", "8d4232", x=42),
    grad("fur", "edae72", "cb784a", "a05338", x=30),
    grad("pink", "ffb4a4", "f17e7d"),
    grad("gold", "ffea74", "ffb527", "ff8720"),
    grad("scarf", "69e1c3", "10af9b", "088587"),
    grad("red", "ff9675", "ff5f57", "da4148"),
    grad("lily", "c9a0ff", "a271dc", "8147b7"),
    grad("blue", "81d4f7", "4ea3e3", "2976c5"),
]) + "</defs>"


def eyes(x, y, r, happy, blush="ff9389"):
    s = ""
    for direction in (-1, 1):
        u = 200 + x * direction
        v = u + r * 0.86 * direction
        s += oval(v, y + r * .98, r * .86, r * .43, blush, .72)
        s += oval(v - r * .26, y + r * .92, r * .12, r * .09, "fff7de", .82)
        s += oval(v + r * .1, y + r * .84, r * .076, r * .073, "fff7de", .76)
        if happy:
            s += at(stroke("M-17 3 Q-1 -22 17 3", INK, 8), u, y, r / 24)
        else:
            e = oval(0, 2, 22, 25, "ad6149", .2) + oval(0, 0, 21.6, 24.8, g("eye"))
            e += oval(-.6, -3.2, 19, 20, "2e2130")
            e += oval(-6, -9, 8.2, 8.8, "fffef7") + dot(8, 3.8, 3.65, "fffdf9")
            e += stroke("M-9 17Q1 23 10 15", "d3885b", 2.7, .6)
            s += at(e, u, y, r / 24)
    return s


def smile(y, r=1, nose=INK, wide=True):
    s = ""
    if wide:
        s += path("M-18 14 Q0 8 18 14 Q14 38 0 37 Q-16 37 -18 14", INK)
        s += path("M-10 29 Q0 21 10 29 Q0 42 -10 29", "ff7f83")
    s += path("M-24 4Q-17 20 0 5Q16 20 24 4L24 15Q8 23 0 13Q-11 23 -24 15Z", CREAM)
    s += stroke("M-23 9C-22 20 -6 20 0 8 C5 20 21 20 23 9", INK, 4)
    s += path("M-15 0C-18 -11 17 -11 15 0Q0 22 -15 0", nose)
    s += oval(-4, -3, 5.5, 2.3, "ffffff", .58, -8)
    return at(s, 200, y, r)


def scarf(name, side=1):
    end = path("M257 259Q321 265 315 326L297 318L285 329Q256 305 257 259", g(name))
    end += stroke("M283 308L304 297M288 313L307 303", "fff8df", 3, .64)
    end += path("M253 257Q316 225 349 266L333 271L335 285Q287 291 253 257", g(name))
    end += stroke("M316 256L320 278M323 256L327 277", "fff8df", 3, .64)
    if side == -1:
        end = group(end, "translate(400 0) scale(-1 1)")
    front = path("M98 239 Q195 277 301 237 Q307 259 289 277 Q202 315 108 276Q90 263 98 239", "7b3e34", .22)
    front += path("M94 233Q200 256 304 232Q312 255 288 272Q201 308 110 271Q92 261 94 233", g(name))
    front += stroke("M129 268Q171 283 214 280", "fff6cb", 4, .37)
    front += oval(277 if side == 1 else 123, 265, 17, 16, g(name))
    return end + front


def mirrored(s):
    return s + group(s, "translate(400 0) scale(-1 1)")


def fox(happy):
    tail = "M252 306C278 232 347 261 365 192C394 227 422 343 283 357Q238 359 252 306"
    s = path(tail, g("tail"))
    s += clip("tailcut", tail, path("M346 292L356 270L333 279L338 255L310 257L377 161L418 277Z", g("cream")))
    s += oval(197, 289, 96, 74, g("orange"))
    s += oval(201, 311, 58, 50, g("cream"))
    s += mirrored(oval(140, 352, 36, 20, g("brown"), angle=-6))
    s += mirrored(oval(133, 346, 13, 5, "f3b678", .58, -24))
    s += mirrored(oval(133, 291, 24, 43, g("tail"), angle=-23))
    s += mirrored(oval(144, 314, 22, 19, g("brown"), angle=-40))
    s += scarf("scarf", -1)
    return s + fox_head(happy)


def fox_head(happy):
    ear = path("M54 161C33 113 46 26 59 21Q79 17 143 90Z", g("orange"))
    ear += path("M62 131Q46 93 64 48Q93 63 113 103Z", "934135")
    ear += path("M65 124Q59 86 67 73Q90 77 100 108Z", "ff9a76")
    s = mirrored(ear)
    head = "M57 137Q114 13 251 65Q304 79 342 138L367 160L353 161L373 193L354 190C359 280 38 303 46 190L27 194L47 162L32 163Z"
    s += path(head, g("orange"))
    s += path("M144 68Q151 49 191 40L182 53Q211 34 233 53L215 66Z", "ffb84b")
    s += stroke("M127 84Q144 73 165 71M180 65L192 62", "ffe780", 6, .8)
    s += clip("cheek", head, path("M10 139Q85 215 132 188Q164 172 200 193Q234 174 265 187Q315 208 390 142V287H10Z", g("cream")))
    s += mirrored(path("M71 176Q89 187 101 183L90 176Z", "cd4b27"))
    s += mirrored(stroke("M111 121Q123 111 136 115", "994031", 6))
    s += eyes(68, 161, 26, happy, "ff836f")
    s += smile(190, 1.17)
    return s


def bear(happy):
    s = oval(205, 283, 99, 84, g("brown"))
    s += oval(206, 309, 66, 49, g("cream"))
    s += mirrored(oval(137, 350, 40, 25, g("fur"), angle=-8))
    s += mirrored(stroke("M120 353Q122 355 123 362M131 352Q133 355 134 361", "9d4e30", 4, .78))
    s += oval(273, 303, 26, 44, g("brown"), angle=31)
    s += scarf("red", -1)
    s += bear_head(happy)
    paw = oval(98, 280, 31, 56, g("brown"), angle=-44)
    paw += oval(73, 249, 41, 44, g("fur"), angle=-20)
    paw += oval(75, 255, 20, 16, "9b4835", angle=-20)
    for x, y in [(49, 244), (63, 231), (80, 228), (94, 238)]:
        paw += dot(x, y, 6.5, "9d4e38")
    s += paw
    return s


def bear_head(happy):
    s = mirrored(dot(91, 96, 58, g("fur")))
    s += mirrored(dot(91, 99, 36, "904433"))
    s += mirrored(dot(91, 102, 25, "eb8966"))
    s += path("M52 176C52 76 165 24 264 66Q365 99 348 202C327 290 59 307 52 176", g("fur"))
    s += path("M139 71Q169 41 196 43L188 55Q208 34 241 55L221 61L196 78Z", "eba86c")
    s += stroke("M120 93Q140 80 159 77M174 71L181 68", "ffcd8c", 7, .8)
    s += oval(201, 208, 61, 43, g("cream"))
    s += mirrored(stroke("M114 126Q124 117 137 120", "803734", 7))
    s += eyes(65, 166, 24, happy, "ff9582")
    s += smile(190, 1.22)
    return s


def logo():
    # Stagger the two faces so both sets of ears stay visible at icon sizes.
    art = at(group(fox_head(False), "translate(-200 -150)"), 172, 160, .89, -9)
    art += at(group(bear_head(False), "translate(-200 -156)"), 340, 346, .94, 9)
    mark = render("buddies_logo", 512, 512, DEFS + art, 1, 0)
    web = Path(__file__).resolve().parents[1] / "web/art"
    mark.resize((192, 192), Image.Resampling.LANCZOS).save(web / "logo.png")


def stump():
    s = "<defs>" + grad("log", "eea653", "cf7737", "a85432", x=24) + grad("top", "ffedb2", "ffbe63") + "</defs>"
    s += oval(200, 121, 191, 22, "356849", .22)
    s += path("M41 41L359 41Q357 91 368 109C352 139 52 138 31 112Q43 90 41 41", g("log"))
    for x, l in [(52, 28), (74, 57), (110, 30), (136, 43), (180, 48), (225, 28), (272, 33), (310, 52), (342, 55)]:
        s += stroke(f"M{x} 60q-3 14 {int((x-200)/18)} {l}", "8c4226", 6, .52)
        s += stroke(f"M{x+9} 72l1 12", "ffc46a", 4, .55)
    s += oval(200, 49, 160, 36, "974e2e", .55)
    s += oval(200, 43, 160, 33, g("top"))
    for r in (89, 120, 147):
        s += stroke(f"M{200-r} 43a{r} {r*.176} 0 1 1 {2*r} 0a{r} {r*.176} 0 1 1 {-2*r} 0", "d48845", 2.8, .72)
    s += oval(200, 38, 110, 20, "ac5c43", .28)
    s += mirrored(leaf(45, 126, .9, -54, "7bc74b", "489c41") + leaf(45, 126, .72, -8, "aee659", "86c449"))
    s += flower(348, 121, 11) + flower(56, 116, 9, "ffe062", "ee9036")
    render("stump", 400, 150, s)


if __name__ == "__main__":
    for name, draw in [("pip", fox), ("maple", bear)]:
        for happy in [False, True]:
            render(name + ("_happy" if happy else ""), 400, 400, DEFS + draw(happy), 2, 4)
    logo()
    stump()
