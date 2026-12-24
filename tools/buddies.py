"""Draw the four guides in their listening and smiling poses."""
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


def owl(happy):
    s = oval(198, 262, 119, 102, g("sea"))
    s += oval(200, 279, 87, 82, g("cream"))
    for row, cols in enumerate([3, 2, 1]):
        for i in range(cols):
            s += at(path("M-13 -2Q-4 0 0 3Q6 -1 13 -2Q1 19 -13 -2", "f2b277", .75),
                    200 + (i - (cols-1)/2)*36, 295+row*19)
    s += mirrored(path("M105 222C79 220 46 283 58 319Q61 328 72 319Q78 332 89 319Q94 329 103 321Q132 293 128 249", g("deep")))
    s += mirrored(stroke("M77 273Q66 303 73 312M91 287Q85 306 89 313", "7de0c3", 5, .5))
    foot = oval(148, 356, 35, 14, "9d4e32", .35)
    for x in (130, 148, 166):
        foot += oval(x, 356, 13, 17 if x == 148 else 15, g("gold"))
        foot += oval(x-3, 351, 5, 3, "fff4a1", .65)
    s += mirrored(foot) + scarf("gold")
    head = "M55 127 C34 102 32 55 42 40 C49 29 88 49 113 65 Q191 30 281 62 C312 47 357 25 361 44 Q368 90 345 126 C397 268 247 274 200 271 C86 278 14 219 55 127Z"
    s += path(head, g("sea"))
    s += mirrored(path("M51 58Q73 65 92 81Q74 84 62 101Z", "177789", .6))
    s += path("M150 54Q168 20 203 26L191 39Q218 20 244 40L225 49L190 71Z", "57d3bf")
    s += stroke("M166 48Q176 37 187 36M122 70Q132 63 144 61", "beffe1", 5, .68)
    s += path("M197 122 C109 45 23 125 67 211 C94 266 164 245 199 263 C233 247 307 270 337 209 C376 118 286 49 197 122", "09617c", .38)
    s += path("M200 116 C118 40 31 124 68 205 C94 260 164 242 200 257 C236 242 306 260 332 205 C369 124 282 40 200 116Z", g("cream"))
    s += mirrored(oval(135, 165, 60, 61, "fffef1"))
    s += mirrored(stroke("M111 123Q119 115 130 116", "ae5a32", 5, .75))
    s += eyes(60, 164, 38, happy)
    s += path("M176 198 Q201 176 224 198 Q221 219 200 227Q182 221 176 198", "a84d32")
    s += path("M176 196 Q201 173 224 196Q198 196 200 217Q190 209 176 196", g("gold"))
    s += stroke("M188 193L196 190", "ffffc0", 3.8)
    for x, y in [(155, 79), (200, 91), (245, 79), (177, 66), (223, 66)]:
        s += at(path("M-9 -7Q0 -1 9 -7Q0 16 -9 -7", "97edcb"), x, y)
    return s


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
    ear = path("M54 161C33 113 46 26 59 21Q79 17 143 90Z", g("orange"))
    ear += path("M62 131Q46 93 64 48Q93 63 113 103Z", "934135")
    ear += path("M65 124Q59 86 67 73Q90 77 100 108Z", "ff9a76")
    s += mirrored(ear)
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


def bunny(happy):
    s = oval(291, 321, 35, 33, g("cream"))
    s += oval(200, 295, 84, 71, g("white"))
    s += mirrored(oval(142, 356, 38, 19, g("white"), angle=-8))
    s += mirrored(stroke("M129 361L130 367M139 360L141 367", "dfb49c", 3))
    s += mirrored(oval(141, 302, 23, 39, g("white"), angle=-40))
    s += scarf("lily")
    s += oval(145, 100, 44, 94, g("white"), angle=-12)
    s += oval(145, 101, 25, 73, g("pink"), angle=-11)
    s += oval(263, 104, 45, 95, g("white"), angle=22)
    s += oval(263, 103, 26, 74, g("pink"), angle=22)
    s += path("M80 161Q104 95 199 96Q291 91 320 158C396 294 32 334 65 199Q67 181 80 161", g("white"))
    s += path("M163 103Q174 89 204 85L196 93Q217 84 229 100Z", "fffdf5")
    s += mirrored(stroke("M120 150Q129 142 140 144", "a86150", 5))
    s += eyes(59, 184, 25, happy, "ff968c")
    s += mirrored(stroke("M73 209L48 206M73 217L47 222", "b97158", 3, .76))
    s += smile(199, .95, "db6b69", False)
    s += path("M188 217L189 228Q199 233 208 228L210 216Q201 220 200 211Z", "fffefe")
    s += stroke("M199 218V228", "dfbcac", 1.7)
    s += leaf(281, 121, 1.05, 67, "6ac888", "399f80")
    s += leaf(280, 115, .8, 24, "90cc66", "40a86b")
    s += flower(272, 114, 25, "ff8c95", "ffbe3d", -7)
    return s


def bear(happy):
    s = oval(205, 283, 99, 84, g("brown"))
    s += oval(206, 309, 66, 49, g("cream"))
    s += mirrored(oval(137, 350, 40, 25, g("fur"), angle=-8))
    s += mirrored(stroke("M120 353Q122 355 123 362M131 352Q133 355 134 361", "9d4e30", 4, .78))
    s += oval(273, 303, 26, 44, g("brown"), angle=31)
    s += scarf("red", -1)
    s += mirrored(dot(91, 96, 58, g("fur")))
    s += mirrored(dot(91, 99, 36, "904433"))
    s += mirrored(dot(91, 102, 25, "eb8966"))
    s += path("M52 176C52 76 165 24 264 66Q365 99 348 202C327 290 59 307 52 176", g("fur"))
    s += path("M139 71Q169 41 196 43L188 55Q208 34 241 55L221 61L196 78Z", "eba86c")
    s += stroke("M120 93Q140 80 159 77M174 71L181 68", "ffcd8c", 7, .8)
    s += oval(201, 208, 61, 43, g("cream"))
    s += mirrored(stroke("M114 126Q124 117 137 120", "803734", 7))
    s += eyes(65, 166, 24, happy, "ff9582")
    s += smile(190, 1.22)
    paw = oval(98, 280, 31, 56, g("brown"), angle=-44)
    paw += oval(73, 249, 41, 44, g("fur"), angle=-20)
    paw += oval(75, 255, 20, 16, "9b4835", angle=-20)
    for x, y in [(49, 244), (63, 231), (80, 228), (94, 238)]:
        paw += dot(x, y, 6.5, "9d4e38")
    s += paw
    return s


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
    for name, draw in [("ollie", owl), ("pip", fox), ("clover", bunny), ("maple", bear)]:
        for happy in [False, True]:
            render(name + ("_happy" if happy else ""), 400, 400, DEFS + draw(happy), 2, 4)
    render("launcher_owl", 432, 432, DEFS + at(owl(False), 61, 68, .78), 1)
    stump()
