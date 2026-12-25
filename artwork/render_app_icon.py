import math
import os
import subprocess
import tempfile

ARTWORK = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(ARTWORK)
SVG = os.path.join(ARTWORK, "app_icon.svg")
STORE_PNG = os.path.join(ARTWORK, "play_store_icon.png")
RES = os.path.join(ROOT, "app", "src", "main", "res")
BACKGROUND = os.path.join(RES, "values", "ic_launcher_background.xml")
FOREGROUND = os.path.join(RES, "drawable", "ic_launcher_foreground.xml")
MONOCHROME = os.path.join(RES, "drawable", "ic_launcher_monochrome.xml")
ADAPTIVE = os.path.join(RES, "mipmap-anydpi", "ic_launcher.xml")

SIZE = 108
CENTRE = SIZE / 2
SCALE = 0.92
STORE_PIXELS = 512
STORE_KEYLINE = 0.75

VIOLET = "#290870"
INDIGO = "#231167"
NEAR_BLACK = "#100502"
WING_VIOLET = "#4A2C9E"
AMBER = "#FFB95C"
WHITE = "#FFFFFF"
LAVENDER = "#E9DDFF"

HEAD_TOP = 21.5
RECORD_Y = 67
RECORD_RADII = (24, 6.5)
RECORD_LEFT, RECORD_RIGHT = CENTRE - RECORD_RADII[0], CENTRE + RECORD_RADII[0]
RECORD_THICKNESS = 3
RECORD_STEP = 4.5
LABEL_RADII = (13.5, 3.6)
CUT_OUT_AROUND_THE_FEET_RADII = (17.5, 4.3)
HALF_OF_THE_GAP_BEHIND_THE_OWL = 15.5
FOOT_RADII = (3.4, 2.3)
EYE_RADII = (3, 4.1)
EYES_LEAN_OUTWARDS_BY_DEGREES = 20


def number(value):
    return f"{value:.2f}".rstrip("0").rstrip(".")


def point(x, y):
    return f"{number(CENTRE + (x - CENTRE) * SCALE)},{number(CENTRE + (y - CENTRE) * SCALE)}"


def move(x, y):
    return f"M{point(x, y)}"


def line(x, y):
    return f"L{point(x, y)}"


def curve(*points):
    return "C" + " ".join(point(x, y) for x, y in points)


def arc(radii, tilt, large, clockwise, x, y):
    return f"A{number(radii[0] * SCALE)},{number(radii[1] * SCALE)} {tilt} {large} {clockwise} {point(x, y)}"


def closed(*parts):
    return " ".join(parts) + " Z"


def mirror(points):
    return [(SIZE - x, y) for x, y in points]


def ellipse(x, y, radii, tilt=0):
    dx = radii[0] * math.cos(math.radians(tilt))
    dy = radii[0] * math.sin(math.radians(tilt))
    return closed(
        move(x - dx, y - dy),
        arc(radii, tilt, 1, 0, x + dx, y + dy),
        arc(radii, tilt, 1, 0, x - dx, y - dy),
    )


def symmetric(start, right_half):
    points = [start] + right_half
    left_half = mirror(points)[::-1][1:]
    curves = right_half + left_half
    return closed(move(*start), *(curve(*curves[i:i + 3]) for i in range(0, len(curves), 3)))


def record_edge(y):
    return closed(
        move(RECORD_LEFT, y),
        arc(RECORD_RADII, 0, 0, 0, RECORD_RIGHT, y),
        line(RECORD_RIGHT, y + RECORD_THICKNESS),
        arc(RECORD_RADII, 0, 0, 1, RECORD_LEFT, y + RECORD_THICKNESS),
    )


def top_record_edge():
    return closed(
        move(RECORD_LEFT, RECORD_Y),
        line(RECORD_RIGHT, RECORD_Y),
        line(RECORD_RIGHT, RECORD_Y + RECORD_THICKNESS),
        arc(RECORD_RADII, 0, 0, 1, RECORD_LEFT, RECORD_Y + RECORD_THICKNESS),
    )


def back_of(radii):
    return RECORD_Y - radii[1] * math.sqrt(1 - (HALF_OF_THE_GAP_BEHIND_THE_OWL / radii[0]) ** 2)


def themed_top_record():
    gap_left, gap_right = CENTRE - HALF_OF_THE_GAP_BEHIND_THE_OWL, CENTRE + HALF_OF_THE_GAP_BEHIND_THE_OWL
    return closed(
        move(gap_left, back_of(RECORD_RADII)),
        arc(RECORD_RADII, 0, 0, 0, RECORD_LEFT, RECORD_Y),
        line(RECORD_LEFT, RECORD_Y + RECORD_THICKNESS),
        arc(RECORD_RADII, 0, 0, 0, RECORD_RIGHT, RECORD_Y + RECORD_THICKNESS),
        line(RECORD_RIGHT, RECORD_Y),
        arc(RECORD_RADII, 0, 0, 0, gap_right, back_of(RECORD_RADII)),
        line(gap_right, back_of(CUT_OUT_AROUND_THE_FEET_RADII)),
        arc(CUT_OUT_AROUND_THE_FEET_RADII, 0, 1, 1, gap_left, back_of(CUT_OUT_AROUND_THE_FEET_RADII)),
    )


def wing(points):
    return closed(move(*points[0]), *(curve(*points[i:i + 3]) for i in range(1, len(points), 3)))


HEAD_AND_BODY = symmetric((54, HEAD_TOP), [
    (64.5, HEAD_TOP), (71, 28.5), (71, 38),
    (71, 42), (72, 44.5), (72, 49),
    (72, 57.5), (65, 63.5), (54, 63.5),
])
HEART_SHAPED_FACE = symmetric((54, 30.5), [
    (56, 27), (59, 25.5), (62, 25.5),
    (66.5, 25.5), (69, 29.5), (69, 34.5),
    (69, 42.5), (61.5, 47), (54, 51),
])
BEAK = symmetric((54, 37), [(56.6, 38.8), (56.8, 42.2), (54, 46)])
LEFT_WING = [
    (36.6, 44), (43, 47), (47, 53), (47.5, 62.8),
    (40.5, 61.5), (36, 56), (36, 49),
    (36, 47), (36.2, 45.5), (36.6, 44),
]
LEFT_EYE = ellipse(46.6, 35.5, EYE_RADII, -EYES_LEAN_OUTWARDS_BY_DEGREES)
RIGHT_EYE = ellipse(61.4, 35.5, EYE_RADII, EYES_LEAN_OUTWARDS_BY_DEGREES)
LEFT_FOOT = ellipse(48.8, 64.5, FOOT_RADII)
RIGHT_FOOT = ellipse(59.2, 64.5, FOOT_RADII)
FRONT_RIMS_OF_THE_LOWER_RECORDS = [
    ("lowest vinyl record: only its front rim shows", "record-bottom", NEAR_BLACK, record_edge(RECORD_Y + 2 * RECORD_STEP)),
    ("middle vinyl record: only its front rim shows", "record-middle", NEAR_BLACK, record_edge(RECORD_Y + RECORD_STEP)),
]

OWL_STANDING_ON_A_STACK_OF_THREE_VINYL_RECORDS = FRONT_RIMS_OF_THE_LOWER_RECORDS + [
    ("top vinyl record, seen at a slant: front rim", "record-top-edge", NEAR_BLACK, top_record_edge()),
    ("top vinyl record: surface", "record-top", INDIGO, ellipse(CENTRE, RECORD_Y, RECORD_RADII)),
    ("top vinyl record: paper label in the middle", "record-label", AMBER, ellipse(CENTRE, RECORD_Y, LABEL_RADII)),
    ("owl: left foot, standing on the label", "foot-left", WHITE, LEFT_FOOT),
    ("owl: right foot, standing on the label", "foot-right", WHITE, RIGHT_FOOT),
    ("owl: head and body in one egg shape", "body", VIOLET, HEAD_AND_BODY),
    ("owl: left wing, folded against the body", "wing-left", WING_VIOLET, wing(LEFT_WING)),
    ("owl: right wing, folded against the body", "wing-right", WING_VIOLET, wing(mirror(LEFT_WING))),
    ("owl: heart-shaped face", "face", WHITE, HEART_SHAPED_FACE),
    ("owl: left eye, an upright oval", "eye-left", NEAR_BLACK, LEFT_EYE),
    ("owl: right eye, an upright oval", "eye-right", NEAR_BLACK, RIGHT_EYE),
    ("owl: narrow beak between and below the eyes", "beak", AMBER, BEAK),
]
OWL_AND_RECORDS_IN_ONE_COLOUR_WITHOUT_WINGS_AND_LABEL = [(what, name, WHITE, path) for what, name, _, path in FRONT_RIMS_OF_THE_LOWER_RECORDS] + [
    ("top vinyl record as a ring, open at the back where the owl stands", "record-top", WHITE, themed_top_record()),
    ("owl: left foot", "foot-left", WHITE, LEFT_FOOT),
    ("owl: right foot", "foot-right", WHITE, RIGHT_FOOT),
    ("owl: head and body with the heart-shaped face cut out", "body-without-face", WHITE, f"{HEAD_AND_BODY} {HEART_SHAPED_FACE}"),
    ("owl: left eye, an upright oval", "eye-left", WHITE, LEFT_EYE),
    ("owl: right eye, an upright oval", "eye-right", WHITE, RIGHT_EYE),
    ("owl: narrow beak between and below the eyes", "beak", WHITE, BEAK),
]


def report(path):
    print("wrote " + os.path.relpath(path, ROOT).replace(os.sep, "/"))


def write(path, lines):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as target:
        target.write("\n".join(lines) + "\n")
    report(path)


def svg(transform=""):
    return [
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{SIZE}" height="{SIZE}" viewBox="0 0 {SIZE} {SIZE}">',
        f'  <rect id="background" width="{SIZE}" height="{SIZE}" fill="{LAVENDER}"/>',
        f'  <g id="foreground"{transform}>',
        *(f'    <path id="{name}" fill="{colour}" d="{path}"/>' for _, name, colour, path in OWL_STANDING_ON_A_STACK_OF_THREE_VINYL_RECORDS),
        "  </g>",
        "</svg>",
    ]


def write_store_icon():
    bottom = RECORD_Y + 2 * RECORD_STEP + RECORD_THICKNESS + RECORD_RADII[1]
    middle = CENTRE + ((HEAD_TOP + bottom) / 2 - CENTRE) * SCALE
    scale = SIZE * STORE_KEYLINE / ((bottom - HEAD_TOP) * SCALE)
    transform = f' transform="translate({CENTRE} {CENTRE}) scale({scale}) translate({-CENTRE} {-middle})"'
    with tempfile.TemporaryDirectory() as folder:
        source, rendered = os.path.join(folder, "icon.svg"), os.path.join(folder, "icon.png")
        with open(source, "w", encoding="utf-8") as target:
            target.write("\n".join(svg(transform)))
        size = str(STORE_PIXELS)
        subprocess.run(["rsvg-convert", "-w", size, "-h", size, "-o", rendered, source], check=True)
        subprocess.run(["magick", rendered, "-strip", "PNG32:" + STORE_PNG], check=True)
    report(STORE_PNG)


def write_background():
    write(BACKGROUND, [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<resources>",
        f'    <color name="ic_launcher_background">{LAVENDER}</color>',
        "</resources>",
    ])


def write_layer(target, shapes):
    lines = [
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        f'    android:width="{SIZE}dp"',
        f'    android:height="{SIZE}dp"',
        f'    android:viewportWidth="{SIZE}"',
        f'    android:viewportHeight="{SIZE}">',
    ]
    for _, _, colour, path in shapes:
        lines.append("    <path")
        lines.append(f'        android:fillColor="{colour}"')
        if path.count("M") > 1:
            lines.append('        android:fillType="evenOdd"')
        lines.append(f'        android:pathData="{path}" />')
    lines.append("</vector>")
    write(target, lines)


def write_adaptive():
    write(ADAPTIVE, [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">',
        '    <background android:drawable="@color/ic_launcher_background" />',
        '    <foreground android:drawable="@drawable/ic_launcher_foreground" />',
        '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />',
        "</adaptive-icon>",
    ])


write(SVG, svg())
write_store_icon()
write_background()
write_layer(FOREGROUND, OWL_STANDING_ON_A_STACK_OF_THREE_VINYL_RECORDS)
write_layer(MONOCHROME, OWL_AND_RECORDS_IN_ONE_COLOUR_WITHOUT_WINGS_AND_LABEL)
write_adaptive()
