"""Editable 16x16 drawings and the rune's authorized fine vein paths.

Each character is one pixel; dots and omitted trailing columns are transparent.
Material legends index the measured vanilla ramps in generate_artifact_sprites.py.
"""

MATERIAL_KEYS = {
    "stone": "012345",
    "calcite": "abcdef",
    "amethyst": "uvwxyzW",
    "sea": "ABCDEF",
    "wind": "klmn",
    "gold": "abcde",
    "copper": "OPQRS",
    "green": "ghij",
    "fire": "fF!@$",
    "red": "rt*+",
    "amber": "KLMN",
    "bark": "6789",
    "feather": "GHIJ",
    "echo": "qXY?",
    "prismarine": "JKLN",
    "membrane": "pPjt",
}

# The user requested the supplied rune itself, not another tilted interpretation.
# These seven shade levels preserve its chassis and bevel; the flat face replaces
# every colored icon and its cast shadow. This map is independent of screenshot scale.
RUNE_REFERENCE_CHASSIS = """
................
....11111111....
...1344444431...
..134444444440..
..1444444444440.
.13444444444440.
.14444444444440.
.14444444444450.
.15444444444450.
.05444444444540.
.02544444445520.
.02255666554220.
..023333333220..
...0233333200...
....0000000.....
................
"""

# Stone cells are doubled, but the user explicitly requested one-pixel mineral
# cracks across the full 32px rune. Keep these paths separate so they never inherit
# the stone's two-pixel stroke width. Branch origins lie on the main lightning path.
RUNE_VEIN_MAIN = (
    (23, 2), (22, 5), (19, 7), (20, 10), (17, 12), (18, 15),
    (14, 17), (15, 20), (12, 22), (12, 25), (9, 27), (8, 29),
)
RUNE_VEIN_BRANCHES = (
    ((19, 7), (16, 6), (14, 4)),
    ((20, 10), (23, 11), (24, 13), (27, 14), (29, 16)),
    ((18, 15), (20, 17), (23, 18)),
    ((14, 17), (10, 16), (9, 13), (6, 12), (3, 14)),
    ((12, 22), (9, 21), (7, 22), (5, 21)),
    ((12, 25), (16, 25), (17, 27), (20, 28)),
)

# Deliberate material planes replace the sparse overlays of the first set.
# Trailing transparent pixels are omitted so the silhouettes remain easy to edit.
PIXEL_MAPS = {
    "still_hourglass": ("stone sea wind amethyst", """
................
...0124443210
...0345554310
...03BnnBBA20
...03.BnnA.20
...03..Dy..20
...03..Dy..20
...03...z..20
...03...y..20
...03..By..20
...03.BDyy.20
...03.Bxyx.20
...03.Avyv.20
...0123333210
...0011111100
................
"""),
    "hunters_prism": ("amethyst green", """
................
.......uu
......uxvu
.....uxyyvu
....uxzzwwvu
...uxyghhgwvu
..uxwgiggigwvu
.uxwwhigghhwvvu
.uvwwhigghhwvvu
..uvwghgghgwvu
...uvwghhgvvu
....uvwwwvvu
.....uvvvvu
......uvvu
.......uu
................
"""),
    "soul_anchor": ("gold echo", """
................
......aaaa
.....abcdba
.....ad..ca
......abba
......adda
......acba
....aabccbaa
......a?Xa
..ab..aYXa..ba
..adc.aXXa.bca
...adcabbabca
....adcddcba
.....abccba
......aaaa
................
"""),
    "rebound_core": ("stone wind sea", """
................
......11111
....1klmmmn1
...1kmnnnml1
..1kmnl11mm1
..1kmn1..1l1
.1kmn1.1B1
.1kml1.AED1
.1kml1.AFB1.1kk1
.1kml1..AB11klm1
..1kml1...1kmnl1
...1kmlllllmnml1
....1knnmmmml1
.....1klllll1
.......11111
................
"""),
    "essence_vessel": ("stone wind sea amethyst", """
................
.....uvwwvu
.....uxzyvu
......1mm1
......1ll1
.....1AEEB1
...uuwABBBvuu
..uABBAnBBDDAvu
..uABnEDBDDDAvu
..uAnEDBFDDDAvu
..uABCDBDDDDAvu
...uACBDDDDAvu
....uvCCCCvvu
....uvwvvwwu
.....uvvvvu
................
"""),
    "nullstone": ("stone echo", """
................
......00
.....0230
....024330
...02432310
..02433q2210
..0243qX02110
..0232qY012110
..032qX012110
..032q0021110
...0221qX110
....021q0210
.....021110
......0110
.......00
................
"""),
    "deepcore_geode": ("stone sea wind", """
................
.......00
....0002300
...02432A1230
..02432ABBD310
..0432AnEFDB310
.0242ABDEEDBA310
.043ABFDDDDAB210
.032ABFDDFFAB210
..02ABECDDDB110
..032ABCCAB2110
...032ABBA2110
....032222110
.....022110
.......00
................
"""),
    "verdant_spindle": ("gold amber bark green", """
................
............aa
...........adec
..........aggb
.........aghb
........abhia
........aKMKa
.......aKNNKa
......aKLMKahg
....ghKMMKaghi
...giiKLMKag
...gh6MMKaa
....689aa
...689a
..67aa
................
"""),
    "crimson_chalice": ("gold red", """
................
................
...aaabbbaaa
..abedddcccba
..act**tttbca
...bctttttcb
...bdcbbbccb
....bdcccba
....bcdccba
.....bccba
......bb
......cd
.....acba
...abcddccba
..aabbbbbbaaa
................
"""),
    "forked_stormstone": ("stone wind", """
................
....00......0
...0240....0230
...24l10...23k10
...23m10...23l10
....23l10.23m10
....23m1013k10
.....23l13m10
.....023lml10
......023m10
.......03l10
.......03m10
.......03l10
.......02110
........000
................
"""),
    "usurpers_coin": ("stone gold", """
................
................
.....aaabaaa
....abcdcc110
...abcddc23410
..abdecd2334310
..abdcdb2313310
..abcbdc2313310
..abcddb2332310
...abcdb232110
...abccbb22110
....abccbb110
.....abbb110
......aaaa0
................
................
"""),
    "stormglass": ("sea wind", """
................
................
......AAAA
....ABDDDCA
...ABDFFDDCA
..ABDFnDDDDCA
..ABDnnBDDDDCA
..ABDnmmBBDDCA
..ABBkmmmBBCCA
..ABCklmmmBCCA
...ABBBklmCCA
....ABCklBCA
.....ABCCCA
......AAAA
................
................
"""),
    "rift_pearl": ("amethyst echo sea", """
................
................
......uuu
....uvxyvuu
...uxzzyvwqu
..uxzzxyvwqvu
..uxzzxywqvvu
..uxyzxwFqvvu
..uvxxywqwwvu
..uvwwyFqwwvu
...uvwwqvvvu
....uvvqvvu
.....uvvvu
......uuu
................
................
"""),
    "echo_bell": ("gold amethyst", """
................
......aaaa
.....abcba
.....ad.ba
......abba
.....abcba
....abdccba
....bdecbbba
....bdccbbba
...abdcbbbcba
..abdccbbbbbba
.aabcdddccccba
..aaabvvvbaaa
......vwvu
.......uv
................
"""),
    "horizon_dial": ("gold sea wind", """
................
.......aa
......acba
......a..a
......abba
....abcAAcba
...abcABBBcba
..abcABCDDAbca
..adcABDnABbca
..abcABDmmAbca
..abcABlmCAbca
...abcABBBcba
....abcddcba
.....abccba
......abba
................
"""),
    "clockwork_scarab": ("copper red", """
................
....O......O
....OP....PO
.....OPQQPO
....OPRSSQPO
..OOOPQ*tQPOOO
.OQR.OPQtrQPO.QO
..O.OPRQQQPO.O
...OPRSQQQPO
..OOPRSQQQPOO
.OQR.PRSQPPPO.QO
..O.OPRQQPPO.O
....OPRQQPO
.....OPQPO
......OOO
................
"""),
    "emberheart": ("stone fire", """
................
.......00
.....002210
....02432f10
...02321fF110
..0231fF!F0210
..0321f!@Ff1210
..0321F@$!F0210
..0321F!@!F0210
...021fF!F1210
...0211fF11210
....022fF2110
.....02122110
......021110
.......000
................
"""),
    "abyssal_iris": ("prismarine sea wind", """
................
................
................
................
.....JJKKJJ
...JKNLLLLKJJ
..JKNLABBBALKJ
.JNLABCDnBAALKJ
.JKLABDDAABALKJ
..JKLABDDAABKJ
...JKLABBBLKJ
.....JKLLKJ
................
................
................
................
"""),
    "furnace_ember": ("stone fire", """
................
.........00
.........0f10
........0fF10
........0F!f10
.......0F@!f10
......0F$!f110
......0F@Ff210
.....0F!Ff2210
....0F!Ff2210
...02F!f2210
..023Ff2210
..023f2210
...021110
....000
................
"""),
    "seekers_eye": ("amethyst feather green", """
................
................
................
......uvvu
....uvHIIHvu
...vHIJJJIGvu
..uHIJhjhgJIGu
..vHIJijggJIGv
..vHIJhgghJIGv
...vHIJhhJIGv
....uvHIIGvu
.....uvvvvu
......uvvu
................
................
................
"""),
    "heartwood_resin": ("amber bark", """
................
................
.....66
....678766
...67KLMK76
..67KLMNNLK6
..68KLMNNNMLK6
..68KLMNNMLKK
..67KLMMLLKK6
...67KLLLKK76
....67KKK786
.....678876
......6776
................
................
................
"""),
    "storm_plume": ("membrane wind", """
................
..........pp
.........pnlp
........pnmmp
.......pnmmkpp
......pnnmlkp
.....pnmmlp
....pnmmkkp
....pnmlpp
...pnmlkp
..pnnlkpp
...pmlp
...plpp
..plp
..pp
................
"""),
}
