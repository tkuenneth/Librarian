import os
import random
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

ARTWORK = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(ARTWORK)
FONTS = os.path.join(ARTWORK, "fonts")
ICON = os.path.join(ARTWORK, "app_icon.svg")
PREVIEW = os.path.join("artwork", "GitHub social media preview.png")
SVG = "{http://www.w3.org/2000/svg}"

WIDTH, HEIGHT = 1280, 640
CENTRE = WIDTH / 2
SHELF_TOP = 452
SHELF_THICKNESS = 16
SHELF_SHADOW = 18

SENTENCE = "Recognizes vinyl records and keeps them in a library"
SENTENCE_BASELINE = 142
SENTENCE_SIZE = 43
NAME_BEFORE_THE_OWL, NAME_AFTER_THE_OWL = "Libr", "rian"
NAME_SIZE = 284
GAP_IN_THE_NAME_FOR_THE_LETTER_A = (555.95, 741.93)
LETTER_HEIGHT = 0.514 * NAME_SIZE
STEM_WIDTH = 40.3
STEM_LEFT = 682.6
STEM_ROUNDING = 4
BOWL_RADIUS = 76
BOWL_X, BOWL_Y = 634.9, SHELF_TOP - BOWL_RADIUS + 3
OPENING_RADIUS = 58.5
OWL_PARTS = ("face", "eye-left", "eye-right", "beak")
OWL_CENTRE = (54, 39.6)
OWL_SCALE = 3.11

SHELF_LABEL_TEXT = "tkuenneth.dev"
LABEL_WIDTH, LABEL_HEIGHT = 300, 56
LABEL_TOP = SHELF_TOP + 4
LABEL_SIZE = 34
LABEL_ROUNDING = 8

GROOVE_DISTANCE = 26
FIRST_GROOVE = 118
LAST_GROOVE = 1000
WIDE_GROOVE_EVERY = 4

SPINE_WIDTHS = (13, 15, 17, 19, 24)
SPINE_DROPS = (0, 0, 3, 7, 12)
SPINE_TOP = SHELF_TOP + 22
TITLED_FROM_WIDTH = 15
TITLE_DROPS = (16, 22, 30)
TITLE_LENGTHS = (26, 38, 52)
SEED = 33

LIGHT_VIOLET = "#4A1FB8"
DARK_VIOLET = "#290870"
NEAR_BLACK = "#100502"
BEHIND_THE_RECORDS = "#1B0550"
SHELF = "#6D4CC6"
SHELF_EDGE = "#A48BE6"
GROOVE = "#7B5BD0"
SPINE_VIOLETS = ("#3A1C8C", "#4B2C9E", "#341680", "#5C3BAE", "#432692", "#2F1278")
AMBER = "#FFB95C"
CORAL = "#FF5A6E"
LAVENDER = "#E9DDFF"
WHITE = "#FFFFFF"
SOFT_WHITE = "#DDD2FF"
COLOURED_SPINES = {9: AMBER, 27: CORAL, 47: AMBER, 57: LAVENDER, 63: CORAL}


def rect(x, y, width, height, fill, extra=""):
    return f'<rect x="{x:.2f}" y="{y:.2f}" width="{width:.2f}" height="{height:.2f}" fill="{fill}"{extra}/>'


def circle(x, y, radius, fill, extra=""):
    return f'<circle cx="{x:.2f}" cy="{y:.2f}" r="{radius:.2f}" fill="{fill}"{extra}/>'


def text(x, y, size, content, colour, weight, anchor="start"):
    return (f'<text x="{x:.2f}" y="{y:.2f}" font-family="Barlow" font-weight="{weight}" font-size="{size}" '
            f'text-anchor="{anchor}" fill="{colour}">{content}</text>')


def record_grooves_as_rings_around_the_owl():
    drawn = []
    for index, radius in enumerate(range(FIRST_GROOVE, LAST_GROOVE, GROOVE_DISTANCE)):
        stroke = 2.5 if index % WIDE_GROOVE_EVERY else 5
        opacity = max(0.05, 0.34 - 0.013 * index)
        drawn.append(circle(BOWL_X, BOWL_Y, radius, "none",
                            f' stroke="{GROOVE}" stroke-width="{stroke}" opacity="{opacity:.3f}"'))
    return drawn


def spines_of_vinyl_records_filling_the_shelf_below_the_name():
    chance = random.Random(SEED)
    drawn = [rect(0, SHELF_TOP, WIDTH, HEIGHT - SHELF_TOP, BEHIND_THE_RECORDS)]
    x, index = -10, 0
    while x < WIDTH:
        width = chance.choice(SPINE_WIDTHS)
        top = SPINE_TOP + chance.choice(SPINE_DROPS)
        plain = chance.choice(SPINE_VIOLETS)
        colour = COLOURED_SPINES.get(index, plain)
        drawn.append(rect(x, top, width - 1.5, HEIGHT - top, colour, ' rx="1.5"'))
        drawn.append(rect(x, top, 2, HEIGHT - top, WHITE, ' opacity="0.10"'))
        if width >= TITLED_FROM_WIDTH:
            title_top = top + chance.choice(TITLE_DROPS)
            length = chance.choice(TITLE_LENGTHS)
            ink, opacity = (DARK_VIOLET, 0.75) if index in COLOURED_SPINES else (SHELF_EDGE, 0.55)
            drawn.append(rect(x + width / 2 - 2.4, title_top, 3.4, length, ink, f' rx="1.7" opacity="{opacity}"'))
        x += width
        index += 1
    return drawn


def shelf_board_the_name_stands_on():
    return [
        rect(0, SHELF_TOP, WIDTH, SHELF_THICKNESS, SHELF),
        rect(0, SHELF_TOP, WIDTH, 3, SHELF_EDGE),
        rect(0, SHELF_TOP + SHELF_THICKNESS, WIDTH, SHELF_SHADOW, "url(#under)"),
    ]


def owl_face_of_the_app_icon():
    paths = {path.get("id"): path for path in ET.parse(ICON).getroot().iter(SVG + "path")}
    x, y = BOWL_X - OWL_CENTRE[0] * OWL_SCALE, BOWL_Y - OWL_CENTRE[1] * OWL_SCALE
    return [
        f'<g transform="translate({x:.2f} {y:.2f}) scale({OWL_SCALE})">',
        *(f'<path fill="{paths[part].get("fill")}" d="{paths[part].get("d")}"/>' for part in OWL_PARTS),
        "</g>",
    ]


def letter_a_with_the_owl_in_its_round_opening():
    stem_on_the_right = rect(STEM_LEFT, SHELF_TOP - LETTER_HEIGHT, STEM_WIDTH, LETTER_HEIGHT, WHITE, f' rx="{STEM_ROUNDING}"')
    round_bowl_on_the_left = circle(BOWL_X, BOWL_Y, BOWL_RADIUS, WHITE)
    dark_violet_opening = circle(BOWL_X, BOWL_Y, OPENING_RADIUS, DARK_VIOLET)
    return [stem_on_the_right, round_bowl_on_the_left, dark_violet_opening, *owl_face_of_the_app_icon()]


def app_name_with_the_owl_looking_out_of_its_middle_letter_a():
    return [
        text(GAP_IN_THE_NAME_FOR_THE_LETTER_A[0], SHELF_TOP, NAME_SIZE, NAME_BEFORE_THE_OWL, WHITE, 700, "end"),
        text(GAP_IN_THE_NAME_FOR_THE_LETTER_A[1], SHELF_TOP, NAME_SIZE, NAME_AFTER_THE_OWL, WHITE, 700),
        *letter_a_with_the_owl_in_its_round_opening(),
    ]


def lavender_label_hanging_from_the_shelf_board_over_the_records():
    left = CENTRE - LABEL_WIDTH / 2
    rounding = f' rx="{LABEL_ROUNDING}"'
    return [
        rect(left, LABEL_TOP + 4, LABEL_WIDTH, LABEL_HEIGHT, NEAR_BLACK, rounding + ' opacity="0.4" filter="url(#soft)"'),
        rect(left, LABEL_TOP, LABEL_WIDTH, LABEL_HEIGHT, LAVENDER, rounding),
        text(CENTRE, LABEL_TOP + 40, LABEL_SIZE, SHELF_LABEL_TEXT, DARK_VIOLET, 700, "middle"),
    ]


def violet_ground_lighter_at_the_top_left():
    return rect(0, 0, WIDTH, HEIGHT, "url(#ground)")


def dark_veil_that_calms_the_top_behind_the_sentence():
    return rect(0, 0, WIDTH, HEIGHT, "url(#calm)")


def svg():
    return "\n".join([
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{WIDTH}" height="{HEIGHT}" viewBox="0 0 {WIDTH} {HEIGHT}">',
        "<defs>",
        '<linearGradient id="ground" x1="0" y1="0" x2="1" y2="1">'
        f'<stop offset="0" stop-color="{LIGHT_VIOLET}"/><stop offset="1" stop-color="{DARK_VIOLET}"/></linearGradient>',
        '<linearGradient id="under" x1="0" y1="0" x2="0" y2="1">'
        f'<stop offset="0" stop-color="{NEAR_BLACK}" stop-opacity="0.55"/>'
        f'<stop offset="1" stop-color="{NEAR_BLACK}" stop-opacity="0"/></linearGradient>',
        f'<radialGradient id="calm" gradientUnits="userSpaceOnUse" cx="{CENTRE}" cy="80" r="620">'
        f'<stop offset="0" stop-color="{DARK_VIOLET}" stop-opacity="0.45"/>'
        f'<stop offset="1" stop-color="{DARK_VIOLET}" stop-opacity="0"/></radialGradient>',
        '<filter id="soft" x="-30%" y="-200%" width="160%" height="500%"><feGaussianBlur stdDeviation="6"/></filter>',
        "</defs>",
        violet_ground_lighter_at_the_top_left(),
        *record_grooves_as_rings_around_the_owl(),
        dark_veil_that_calms_the_top_behind_the_sentence(),
        *spines_of_vinyl_records_filling_the_shelf_below_the_name(),
        *shelf_board_the_name_stands_on(),
        *app_name_with_the_owl_looking_out_of_its_middle_letter_a(),
        *lavender_label_hanging_from_the_shelf_board_over_the_records(),
        one_sentence_above_the_name(),
        "</svg>",
    ]) + "\n"


def one_sentence_above_the_name():
    return text(CENTRE, SENTENCE_BASELINE, SENTENCE_SIZE, SENTENCE, SOFT_WHITE, 500, "middle")


def font_environment(folder):
    configuration = os.path.join(folder, "fonts.conf")
    with open(configuration, "w", encoding="utf-8") as target:
        target.write('<?xml version="1.0"?><!DOCTYPE fontconfig SYSTEM "fonts.dtd"><fontconfig>'
                     f'<dir>{FONTS}</dir><cachedir>{os.path.join(folder, "cache")}</cachedir></fontconfig>')
    return dict(os.environ, FONTCONFIG_FILE=configuration, PANGOCAIRO_BACKEND="fc")


def write_preview(root):
    png = os.path.join(root, PREVIEW)
    os.makedirs(os.path.dirname(png), exist_ok=True)
    with tempfile.TemporaryDirectory() as folder:
        source, rendered = os.path.join(folder, "preview.svg"), os.path.join(folder, "preview.png")
        with open(source, "w", encoding="utf-8", newline="\n") as target:
            target.write(svg())
        subprocess.run(["rsvg-convert", "-w", str(WIDTH), "-h", str(HEIGHT), "-o", rendered, source],
                       check=True, env=font_environment(folder))
        subprocess.run(["magick", rendered, "-strip", "-alpha", "off", "PNG24:" + png], check=True)
    print("wrote " + PREVIEW.replace(os.sep, "/"))


write_preview(sys.argv[1] if len(sys.argv) > 1 else ROOT)
