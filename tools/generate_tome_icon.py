"""Regenerate item sprites, preserving the purple Minecraft-style Inscription Tome."""

from generate_block_art import items


if __name__ == "__main__":
    # Share the drawing source so this entry point preserves the selected purple Tome too.
    items()
