"""Deterministic pixel art for the altar's panel and its player-inventory preview."""

from random import Random

from PIL import Image, ImageDraw


SIZE = (340, 264)

STONE = (17, 15, 31)
RECESS = (12, 11, 25)
VIOLET = (166, 111, 236)
GOLD = (181, 147, 92)
DIM_GOLD = (98, 79, 64)


def diamond(draw: ImageDraw.ImageDraw, x: int, y: int, radius: int, color: tuple[int, int, int]) -> None:
    draw.polygon([(x, y - radius), (x + radius, y),
                  (x, y + radius), (x - radius, y)], outline=color)


def frame() -> Image.Image:
    image = Image.new("RGBA", SIZE, STONE + (255,))
    pixels = image.load()
    rng = Random(65022)
    for y in range(2, SIZE[1] - 2):
        for x in range(2, SIZE[0] - 2):
            grain = rng.choice((-2, -1, 0, 0, 0, 1, 2))
            pixels[x, y] = tuple(max(0, channel + grain) for channel in STONE) + (255,)

    draw = ImageDraw.Draw(image)
    for bounds, color in (
        ((0, 0, 339, 263), (7, 6, 17)),
        ((1, 1, 338, 262), DIM_GOLD),
        ((3, 3, 336, 260), (60, 48, 74)),
        ((5, 5, 334, 258), (36, 31, 58)),
    ):
        draw.rectangle(bounds, outline=color)

    for x, direction_x in ((9, 1), (330, -1)):
        for y, direction_y in ((9, 1), (254, -1)):
            draw.line([(x, y + direction_y * 11), (x, y),
                       (x + direction_x * 11, y)], fill=GOLD)
            draw.line([(x + direction_x * 3, y + direction_y * 9),
                       (x + direction_x * 3, y + direction_y * 3),
                       (x + direction_x * 9, y + direction_y * 3)], fill=(85, 60, 102))
            diamond(draw, x + direction_x * 2, y + direction_y * 2, 2, VIOLET)

    # The side inset matches the top inset, with the gold line as the chamber's upper edge.
    draw.rectangle((18, 18, 321, 153), fill=RECESS, outline=(65, 48, 86))
    draw.line((20, 20, 319, 20), fill=(34, 28, 57))
    draw.line((18, 18, 321, 18), fill=DIM_GOLD)
    diamond(draw, 170, 18, 3, GOLD)
    for x in (157, 183):
        draw.line((x - 9, 18, x + 9, 18), fill=DIM_GOLD)

    # Only a divider marks the inventory area; its slots sit on the ordinary stone background.
    draw.line((7, 157, 332, 157), fill=(68, 52, 83))
    diamond(draw, 170, 157, 4, VIOLET)
    return image


def slot(draw: ImageDraw.ImageDraw, x: int, y: int) -> None:
    draw.rectangle((x, y, x + 17, y + 17), fill=(16, 13, 32))
    draw.line((x, y, x + 17, y), fill=(56, 42, 80))
    draw.line((x, y, x, y + 17), fill=(56, 42, 80))
    draw.line((x, y + 17, x + 17, y + 17), fill=(155, 120, 185))
    draw.line((x + 17, y, x + 17, y + 17), fill=(155, 120, 185))


def player_placeholder(draw: ImageDraw.ImageDraw) -> None:
    """Mark the space that will hold Minecraft's live player model, not a baked-in texture."""
    draw.rectangle((59, 171, 108, 242), outline=(61, 47, 78))
    skin = (191, 143, 103)
    hair = (58, 39, 34)
    shirt = (54, 142, 148)
    trousers = (54, 66, 132)
    draw.rectangle((78, 171, 92, 186), fill=skin, outline=(91, 62, 58))
    draw.rectangle((78, 171, 92, 175), fill=hair)
    draw.rectangle((80, 181, 81, 181), fill=(34, 32, 40))
    draw.rectangle((89, 181, 90, 181), fill=(34, 32, 40))
    draw.rectangle((76, 187, 94, 217), fill=shirt, outline=(25, 79, 88))
    draw.rectangle((70, 188, 75, 217), fill=shirt, outline=(25, 79, 88))
    draw.rectangle((95, 188, 100, 217), fill=shirt, outline=(25, 79, 88))
    draw.rectangle((78, 218, 84, 239), fill=trousers, outline=(30, 37, 74))
    draw.rectangle((86, 218, 92, 239), fill=trousers, outline=(30, 37, 74))
    draw.rectangle((77, 240, 85, 242), fill=(43, 38, 40))
    draw.rectangle((86, 240, 93, 242), fill=(43, 38, 40))


def inventory_preview(image: Image.Image) -> Image.Image:
    preview = image.copy()
    draw = ImageDraw.Draw(preview)
    player_placeholder(draw)
    for row in range(3):
        for column in range(9):
            slot(draw, 138 + column * 18, 170 + row * 18)
    for column in range(9):
        slot(draw, 138 + column * 18, 226)
    for row in range(4):
        slot(draw, 41, 171 + row * 18)
    slot(draw, 110, 225)
    return preview
