"""Generate the altar's exact pixel-art panel, tab icons, and a labelled layout preview."""

from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

from altar_panel_art import GOLD, VIOLET, diamond, frame, inventory_preview


ROOT = Path(__file__).resolve().parents[1]
TEXTURES = ROOT / "src/main/resources/assets/aetherial/textures/gui"
PREVIEW = ROOT / "docs/altar-inscription-preview.png"


def tab_icon(mode: str) -> Image.Image:
    icon = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(icon)
    if mode == "room":
        draw.ellipse((2, 2, 14, 14), outline=GOLD)
        diamond(draw, 8, 8, 4, VIOLET)
    elif mode == "extraction":
        draw.polygon([(3, 3), (8, 1), (13, 3), (11, 9), (8, 12), (5, 9)], outline=VIOLET)
        draw.line([(8, 4), (8, 14)], fill=GOLD)
        draw.line([(5, 11), (8, 14), (11, 11)], fill=GOLD)
        draw.point((8, 6), fill=(246, 231, 255))
    else:
        draw.line([(2, 4), (7, 5), (8, 6), (9, 5), (14, 4)], fill=GOLD)
        draw.line([(2, 4), (2, 12), (7, 13), (8, 14), (9, 13), (14, 12), (14, 4)], fill=GOLD)
        draw.line([(8, 6), (8, 13)], fill=(196, 152, 231))
        diamond(draw, 8, 3, 2, VIOLET)
        draw.point((8, 3), fill=(250, 241, 255))
    icon.save(TEXTURES / f"tab_{mode}.png")
    return icon


def preview(panel: Image.Image, tabs: dict[str, Image.Image]) -> None:
    image = Image.new("RGBA", (370, 264))
    image.alpha_composite(inventory_preview(panel), (0, 0))
    draw = ImageDraw.Draw(image)
    font = ImageFont.truetype("C:/Windows/Fonts/consola.ttf", 10)
    small = ImageFont.truetype("C:/Windows/Fonts/consola.ttf", 8)
    pale = (226, 216, 242)
    muted = (157, 143, 177)

    draw.text((20, 7), "AETHERIAL ALTAR", font=font, fill=pale)
    draw.text((20, 25), "INSCRIPTION", font=small, fill=GOLD)

    for index, mode in enumerate(("inscription", "extraction", "room")):
        y = 20 + index * 30
        selected = mode == "inscription"
        draw.rectangle((343, y, 369, y + 27),
                       fill=(65, 43, 92) if selected else (28, 23, 44),
                       outline=VIOLET if selected else (84, 67, 97))
        if selected:
            draw.rectangle((343, y + 4, 344, y + 23), fill=(255, 212, 148))
        image.alpha_composite(tabs[mode], (348, y + 6))

    draw.rectangle((24, 47, 197, 59), fill=(23, 20, 39), outline=(99, 79, 125))
    draw.text((29, 48), "Search enchantments...", font=small, fill=muted)
    for index, name in enumerate(("Sharpness", "Smite", "Bane of Arthropods", "Power")):
        y = 63 + 12 * index
        if index == 0:
            draw.rectangle((22, y - 1, 200, y + 10), fill=(58, 39, 81), outline=(132, 85, 180))
            diamond(draw, 29, y + 4, 3, VIOLET)
        draw.text((37, y), name, font=small, fill=pale if index == 0 else muted)

    draw.line((207, 46, 207, 112), fill=(78, 58, 102))
    draw.rectangle((215, 45, 312, 59), fill=(44, 34, 62), outline=(128, 97, 155))
    draw.text((223, 47), "CRAFT GLYPH", font=small, fill=pale)
    draw.text((215, 63), "SHARPNESS", font=small, fill=(255, 217, 157))
    draw.text((255, 75), "LEVEL V", font=small, fill=(210, 170, 250))
    draw.text((20, 123), "165 ESSENCE / 220 XP", font=small, fill=pale)
    draw.rounded_rectangle((240, 119, 320, 134), radius=2, fill=(75, 45, 112), outline=VIOLET)
    draw.text((256, 122), "INSCRIBE", font=small, fill=pale)

    PREVIEW.parent.mkdir(parents=True, exist_ok=True)
    image.resize((1110, 792), Image.Resampling.NEAREST).save(PREVIEW)


def main() -> None:
    TEXTURES.mkdir(parents=True, exist_ok=True)
    panel = frame()
    panel.save(TEXTURES / "altar_panel.png")
    tabs = {mode: tab_icon(mode) for mode in ("room", "extraction", "inscription")}
    preview(panel, tabs)


if __name__ == "__main__":
    main()
