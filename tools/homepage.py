"""Render the static homepage illustrations with the game's drawing tools."""
from pathlib import Path

import buddies
import covers
import meadow
import paint
from paint import at, flower, g, grad, group, leaf, oval, path, stroke


def friends():
    # Use the owl's golden gradient for the stars and scarf.
    art = buddies.DEFS + covers.DEFS.replace('id="gold"', 'id="yellow"').replace('id="pink"', 'id="coral"').replace('id="blue"', 'id="cobalt"')
    art += oval(400, 505, 360, 35, "467423", .22)
    art += oval(396, 529, 235, 23, "587226", .23)
    for x, scale in [(90, 1.2), (166, 1.45), (645, 1.3), (725, 1.1)]:
        art += meadow.grass(x, 486, scale, "65b342")
    for x, y, scale, angle, draw in [
        (174, 365, .76, -10, buddies.fox),
        (638, 345, .86, 10, buddies.bunny),
        (397, 280, 1.03, -3, buddies.owl),
    ]:
        art += oval(x, 495, 92, 15, "507022", .26)
        art += at(group(draw(False), "translate(-200 -200)"), x, y, scale, angle)
    art += at(group(covers.book(), "translate(-270 -255)"), 398, 486, 1.15)
    art += covers.letter("A", 142, 149, -18, .62, "coral", "ce4357")
    art += covers.letter("2", 632, 97, 14, .62, "cobalt", "3755ba")
    art += covers.star(345, 48, .98, -14)
    art += covers.star(764, 183, .68, 10)
    for x, y, scale in [(73, 218, .6), (228, 81, .5), (497, 60, .5), (702, 135, .65),
                        (31, 344, .4), (236, 418, .5), (550, 401, .38)]:
        art += covers.sparkle(x, y, scale, "ffbc24", 8)
    for x, y, size, petals in [(45, 498, 23, "fffdf5"), (83, 512, 14, "ffa18a"),
                               (726, 489, 23, "ff8c8e"), (707, 515, 16, "fffef1"),
                               (626, 547, 11, "fffcf1"), (147, 541, 13, "fffef4")]:
        art += leaf(x, y+20, .62, 54, "5ab751", "369653")
        art += leaf(x, y+20, .5, -58, "6cbc40", "439e45")
        art += flower(x, y, size, petals, angle=x % 60)
    paint.render("friends", 800, 600, art, 2, 3)


def landscape():
    art = "<defs>" + grad("lawn", "c4e968", "85cf54") + grad("cap", "ff9754", "f04428")
    art += grad("stalk", "e99d57", "fff1c7") + "</defs>"
    art += path("M0 135Q118 299 380 283T736 158Q855 24 1120 88T1600 22V420H0", "afe2c8")
    for x in range(714, 1600, 34):
        art += meadow.pine(x, 201, meadow.rand.uniform(.32, .9), "8ad3b6", "75c7ac")
    art += path("M0 232Q195 319 473 280T1020 172Q1430 192 1600 85V420H0", "99d971")
    for x in range(715, 1670, 63):
        art += meadow.bush(x, 245, meadow.rand.uniform(.58, 1.05), ["a5db58", "76c354", "54af55"])
    art += path("M0 255Q380 358 828 218T1600 198V420H0", g("lawn"))
    for _ in range(245):
        x, y = meadow.rand.randrange(1600), meadow.rand.randrange(299, 420)
        art += oval(x, y, meadow.rand.randrange(3, 16), 2.4, meadow.rand.choice(["e5ff87", "69b443"]), .5)
    for x in range(126, 1510, 69):
        art += meadow.grass(x, meadow.rand.randrange(302, 385), meadow.rand.uniform(.3, .65), "85c541")
    for x, y in [(228, 314), (318, 341), (534, 304), (693, 264), (1391, 310)]:
        art += flower(x, y, 12, angle=x % 60)
    for right in [False, True]:
        side = meadow.deciduous(-7, 249, 1.04, ["afe262", "7dcc4c", "49af5e"])
        side += meadow.bush(25, 292, 1.39, ["a7e353", "75c345", "4eac4b"], 14)
        side += at(meadow.corner(400, False, right), -18, 9, .92)
        art += group(side, "translate(1600 0) scale(-1 1)" if right else "translate(-42 0)")
    paint.render("meadow", 1600, 420, art, 1.6, 3)


if __name__ == "__main__":
    paint.OUT = Path(__file__).resolve().parents[1] / "web/art"
    paint.OUT.mkdir(parents=True, exist_ok=True)
    friends()
    landscape()
    trail = stroke("M7 86Q84 97 70 58C61 30 31 72 81 70Q120 67 138 38", "509995", 3, .8, "5 9")
    paint.render("butterfly", 196, 106, trail + meadow.butterfly(158, 32, .87, 22, "ff996e", "ff4f54"))
    paint.render("cloud", 300, 144, meadow.cloud(150, 113, 1))
    paint.render("owl", 352, 364, buddies.DEFS + at(buddies.owl(False), -24, -16), .6)
