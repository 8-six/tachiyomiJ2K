#!/usr/bin/env python3
"""Turn the app's rounded font into one that draws every letter as a box, in place.

    box_font.py core/designsystem/src/main/res/font/nunito_variable.ttf

`font_check.sh` runs it on a copy of the project. Needs fontTools (`pip install fonttools`).
"""

from __future__ import annotations

import sys
from pathlib import Path

from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

BEARING = 40
BOX_HEIGHT = 480
# Tables that would still move, join or vary the letters.
SHAPING = ("GSUB", "GPOS", "fpgm", "prep", "cvt ", "gasp", "HVAR", "MVAR", "STAT", "avar", "fvar", "gvar")


def draw_boxes(path: Path) -> None:
    font = instantiateVariableFont(TTFont(path), {"wght": 400})
    glyphs = font["glyf"]
    metrics = font["hmtx"]

    for name in font.getGlyphOrder():
        width = metrics[name][0]
        pen = TTGlyphPen(None)

        if width > 2 * BEARING and name != "space":
            pen.moveTo((BEARING, 0))
            pen.lineTo((BEARING, BOX_HEIGHT))
            pen.lineTo((width - BEARING, BOX_HEIGHT))
            pen.lineTo((width - BEARING, 0))
            pen.closePath()

        glyphs[name] = pen.glyph()
        metrics[name] = (width, BEARING)

    for table in SHAPING:
        if table in font:
            del font[table]

    font.save(path)


if __name__ == "__main__":
    draw_boxes(Path(sys.argv[1]))
