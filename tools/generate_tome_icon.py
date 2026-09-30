"""Regenerate vanilla-style geode item sprites, including the Inscription Tome."""

from generate_block_art import items


if __name__ == "__main__":
    # One drawing source keeps this older entry point from restoring the superseded ornate Tome.
    items()
