#!/usr/bin/env python3
import json
import math
import os
import pathlib
import sqlite3
import subprocess
import sys
import tarfile
import tempfile

APP = "dev.tkuenneth.librarian.debug"
DATABASE = "librarian.db"
DATABASE_FILES = [DATABASE, f"{DATABASE}-wal", f"{DATABASE}-shm"]
SCHEMAS = pathlib.Path(__file__).resolve().parent.parent / "app/schemas/dev.tkuenneth.librarian.data.LibrarianDatabase"
COVER_PREFIX = "test_"
COVER_SIZE = 512
ARCHIVE = "/data/local/tmp/librarian_test_records.tar"

RECORDS = [
    ("The Copper Meridians", [
        ("Meridian Weather Report", "ring_and_line", ["#0b0b12", "#f2e9d0", "#e0703a"]),
        ("Nine Copper Mornings", "nine_discs", ["#1d2a3a", "#c9773b", "#f0d9b5"]),
        ("The Cartographer Sleeps Late", "contours", ["#efe6d2", "#3c5a5e", "#b3472f"]),
        ("Parade Of Borrowed Suns", "rising_suns", ["#2b1b3d", "#f4a340", "#f7e3a1"]),
    ]),
    ("Lantern Harbour Union", [
        ("Harbour Lights For Nobody", "harbour_lights", ["#12233b", "#f6c85f", "#e8eef2"]),
        ("Union Of Small Hours", "clock_blocks", ["#f3ead7", "#c0392b", "#1f2d3a"]),
        ("A Lantern For Each Window", "window_grid", ["#2a1f2d", "#f2b84b", "#7a4b6a"]),
        ("Saltgrass And Sodium Light", "diagonal_bands", ["#e9e2c8", "#e58b2a", "#3f6b63"]),
    ]),
    ("Glass Orchard Radio", [
        ("Static From The Orchard", "dot_matrix", ["#101418", "#7be0c3", "#f25f7a"]),
        ("Signal Works Overtime", "stepped_bars", ["#f0f0ea", "#1b3b6f", "#ff6b35"]),
        ("Velvet On The Wire", "wires", ["#3a0f2e", "#f3c6d3", "#f7f1e5"]),
        ("Dial Tone Garden", "petal_dial", ["#dff0e2", "#2f7d5b", "#f2a541"]),
    ]),
    ("Hollow Pine Telegraph", [
        ("Telegraph To The Pines", "pines", ["#e7dcc3", "#31513f", "#a8532c"]),
        ("Hollow Year Almanac", "moon_phases", ["#1e2233", "#e8e2cf", "#c98b3c"]),
        ("Letters From Pinefold", "envelope", ["#f4efe4", "#8c2f39", "#2f4858"]),
        ("Woodsmoke Arithmetic", "smoke_columns", ["#30343b", "#d9d3c7", "#d1603d"]),
    ]),
    ("Marlowe Tidewright Quintet", [
        ("Blue Hour At Tidewright's", "blue_blocks", ["#0f2747", "#5fa8d3", "#f1e9da"]),
        ("Quintet For An Empty Pier", "pier_lines", ["#f2ede1", "#1d1d1b", "#2a7f9e"]),
        ("Marlowe Counts To Five", "five_shapes", ["#e94f37", "#f6f7eb", "#393e41"]),
        ("The Switchyard At Dusk", "crossing_tracks", ["#f0a202", "#1a1a2e", "#f5f0e6"]),
    ]),
]


def rect(x, y, w, h, fill):
    return f'<rect x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h:.1f}" fill="{fill}"/>'


def circle(cx, cy, r, fill="none", stroke="none", width=0):
    return f'<circle cx="{cx:.1f}" cy="{cy:.1f}" r="{r:.1f}" fill="{fill}" stroke="{stroke}" stroke-width="{width}"/>'


def line(x1, y1, x2, y2, stroke, width):
    return (f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{stroke}" '
            f'stroke-width="{width}" stroke-linecap="round"/>')


def path(d, fill="none", stroke="none", width=0):
    return f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{width}" stroke-linecap="round"/>'


def polygon(points, fill):
    joined = " ".join(f"{x:.1f},{y:.1f}" for x, y in points)
    return f'<polygon points="{joined}" fill="{fill}"/>'


def ring_and_line(a, b, c):
    return [rect(0, 0, 600, 600, a), circle(300, 300, 170, stroke=b, width=6), circle(300, 300, 60, fill=c),
            line(60, 470, 540, 130, b, 6)]


def nine_discs(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for index in range(9):
        column, row = index % 3, index // 3
        shapes.append(circle(130 + column * 170, 130 + row * 170, 62 - index * 3, fill=b if index % 2 == 0 else c))
    return shapes


def contours(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for index in range(7):
        radius = 250 - index * 34
        shapes.append(path(
            f"M {300 - radius} 320 C {300 - radius} {320 - radius * 1.1:.1f}, {300 + radius * 0.8:.1f} "
            f"{300 - radius:.1f}, {300 + radius} 300 S {300 - radius * 0.2:.1f} {330 + radius:.1f}, {300 - radius} 320 Z",
            stroke=b, width=4))
    shapes.append(circle(330, 300, 12, fill=c))
    return shapes


def rising_suns(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for index in range(5):
        shapes.append(circle(80 + index * 110, 430 - index * 70, 70 - index * 8, fill=b if index % 2 == 0 else c))
    shapes.append(rect(0, 500, 600, 100, a))
    shapes.append(line(0, 500, 600, 500, c, 4))
    return shapes


def harbour_lights(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for index in range(6):
        x = 70 + index * 92
        shapes.append(circle(x, 250, 16, fill=b))
        shapes.append(line(x, 300, x, 300 + 40 + (index % 3) * 60, b, 10))
    shapes.append(line(30, 285, 570, 285, c, 3))
    return shapes


def clock_blocks(a, b, c):
    shapes = [rect(0, 0, 600, 600, a), rect(60, 60, 220, 220, b), rect(320, 320, 220, 220, c)]
    shapes += [circle(430, 170, 110, stroke=c, width=8), line(430, 170, 430, 90, c, 8), line(430, 170, 490, 200, c, 8)]
    shapes.append(circle(170, 430, 110, fill=b))
    return shapes


def window_grid(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    lit = {1, 4, 6, 9, 11, 14}
    for index in range(16):
        column, row = index % 4, index // 4
        shapes.append(rect(70 + column * 122, 70 + row * 122, 94, 94, b if index in lit else c))
    return shapes


def diagonal_bands(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for index in range(5):
        offset = index * 150 - 150
        shapes.append(polygon([(offset, 600), (offset + 70, 600), (offset + 670, 0), (offset + 600, 0)],
                              b if index % 2 == 0 else c))
    return shapes


def dot_matrix(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for row in range(10):
        for column in range(10):
            wave = math.sin(column * 0.7) * 2.2 + 4.5
            shapes.append(circle(57 + column * 54, 57 + row * 54, 5 + (9 if abs(row - wave) < 1.2 else 0),
                                 fill=c if abs(row - wave) < 1.2 else b))
    return shapes


def stepped_bars(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    heights = [120, 260, 180, 400, 300, 460, 220, 340]
    for index, height in enumerate(heights):
        shapes.append(rect(52 + index * 64, 540 - height, 44, height, c if index in (3, 5) else b))
    return shapes


def wires(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for index in range(6):
        y = 120 + index * 70
        shapes.append(path(f"M 0 {y} Q 300 {y + 90 - index * 12} 600 {y}", stroke=b if index % 2 == 0 else c, width=5))
    shapes.append(circle(300, 300, 26, fill=c))
    return shapes


def petal_dial(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for index in range(10):
        angle = math.radians(index * 36)
        shapes.append(circle(300 + math.cos(angle) * 180, 300 + math.sin(angle) * 180, 46, fill=b))
    shapes.append(circle(300, 300, 86, fill=c))
    return shapes


def pines(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for index, (x, height) in enumerate([(110, 300), (230, 380), (350, 260), (470, 340)]):
        shapes.append(polygon([(x, 520 - height), (x - 60, 520), (x + 60, 520)], b))
    shapes.append(line(40, 200, 560, 160, c, 4))
    shapes.append(rect(0, 520, 600, 80, c))
    return shapes


def moon_phases(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for index in range(5):
        x = 90 + index * 105
        shapes.append(circle(x, 300, 42, fill=b))
        shapes.append(circle(x + (index - 2) * 22, 300, 42, fill=a if index != 2 else b))
    shapes.append(line(60, 420, 540, 420, c, 4))
    return shapes


def envelope(a, b, c):
    return [rect(0, 0, 600, 600, a), rect(90, 170, 420, 260, c),
            path("M 90 170 L 300 330 L 510 170", stroke=a, width=6), rect(400, 200, 70, 86, b)]


def smoke_columns(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for index in range(4):
        x = 120 + index * 120
        shapes.append(path(f"M {x} 520 C {x - 60} 400, {x + 60} 300, {x} 200 S {x - 50} 110, {x + 10} 60",
                           stroke=b, width=10 - index))
        shapes.append(rect(x - 22, 520, 44, 40, c))
    return shapes


def blue_blocks(a, b, c):
    return [rect(0, 0, 600, 600, a), rect(0, 0, 210, 600, b), rect(250, 360, 300, 190, c),
            circle(400, 190, 90, stroke=c, width=10)]


def pier_lines(a, b, c):
    shapes = [rect(0, 0, 600, 600, a), rect(0, 380, 600, 220, c)]
    for index in range(9):
        shapes.append(line(300 + (index - 4) * 16, 150, 300 + (index - 4) * 78, 600, b, 5))
    shapes.append(line(120, 150, 480, 150, b, 5))
    return shapes


def five_shapes(a, b, c):
    return [rect(0, 0, 600, 600, a), circle(140, 150, 70, fill=b), rect(270, 80, 140, 140, c),
            polygon([(500, 80), (430, 220), (570, 220)], b), rect(90, 330, 190, 190, b), circle(430, 430, 100, fill=c)]


def crossing_tracks(a, b, c):
    shapes = [rect(0, 0, 600, 600, a)]
    for offset in (-36, 36):
        shapes.append(line(40 + offset, 600, 420 + offset, 0, b, 8))
        shapes.append(line(560 + offset, 600, 180 + offset, 0, b, 8))
    shapes.append(circle(470, 130, 54, fill=c))
    return shapes


COVERS = {function.__name__: function for function in (
    ring_and_line, nine_discs, contours, rising_suns, harbour_lights, clock_blocks, window_grid, diagonal_bands,
    dot_matrix, stepped_bars, wires, petal_dial, pines, moon_phases, envelope, smoke_columns, blue_blocks,
    pier_lines, five_shapes, crossing_tracks)}


def adb(*arguments, check=True):
    command = [os.path.join(os.environ["ANDROID_HOME"], "platform-tools", "adb"), "-s", os.environ["ANDROID_SERIAL"]]
    return subprocess.run([*command, *arguments], check=check, stdout=subprocess.PIPE).stdout


def in_app(*arguments, check=True):
    return adb("exec-out", "run-as", APP, *arguments, check=check)


def names_in(folder):
    return in_app("ls", folder).decode().split() if folder in in_app("ls").decode().split() else []


def write_cover(folder, number, design, colors):
    svg = folder / f"{number:02d}.svg"
    png = folder / f"{number:02d}.png"
    jpg = folder / f"{COVER_PREFIX}{number:02d}.jpg"
    shapes = "".join(COVERS[design](*colors))
    svg.write_text(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 600 600">{shapes}</svg>')
    subprocess.run(["rsvg-convert", "-w", str(COVER_SIZE), "-h", str(COVER_SIZE), "-o", str(png), str(svg)], check=True)
    subprocess.run(["magick", str(png), "-quality", "90", str(jpg)], check=True)
    return jpg


def open_database(folder):
    existing = names_in("databases")
    for name in DATABASE_FILES:
        if name in existing:
            (folder / name).write_bytes(in_app("cat", f"databases/{name}"))
    database = sqlite3.connect(folder / DATABASE)
    if DATABASE not in existing:
        schema = json.loads(max(SCHEMAS.glob("*.json"), key=lambda file: int(file.stem)).read_text())["database"]
        for entity in schema["entities"]:
            for statement in [entity["createSql"], *(index["createSql"] for index in entity["indices"])]:
                database.execute(statement.replace("${TABLE_NAME}", entity["tableName"]))
        for statement in schema["setupQueries"]:
            database.execute(statement)
        database.execute(f"PRAGMA user_version = {schema['version']}")
    return database


def add_records(database, folder):
    used = {row[0] for row in database.execute("SELECT cover FROM records")}
    covers = []
    number = 0
    for artist, albums in RECORDS:
        for album, design, colors in albums:
            number += 1
            cover = write_cover(folder, number, design, colors)
            if cover.name in used:
                continue
            added = database.execute(
                "INSERT OR IGNORE INTO records (artist, album, kind, artist_key, album_key, cover) VALUES (?, ?, 'Lp', ?, ?, ?)",
                (artist, album, artist.lower(), album.lower(), cover.name)).rowcount
            if added:
                covers.append(cover)
    return covers


def remove_records(database):
    covers = [row[0] for row in database.execute("SELECT cover FROM records WHERE substr(cover, 1, ?) = ?",
                                                 (len(COVER_PREFIX), COVER_PREFIX))]
    database.executemany("DELETE FROM records WHERE cover = ?", [(cover,) for cover in covers])
    return covers


def install(database_file, covers):
    archive = database_file.parent / "records.tar"
    with tarfile.open(archive, "w", format=tarfile.USTAR_FORMAT) as tar:
        tar.add(database_file, f"databases/{DATABASE}")
        for cover in covers:
            tar.add(cover, f"files/covers/{cover.name}")
    adb("push", str(archive), ARCHIVE)
    try:
        in_app("rm", "-f", *(f"databases/{name}" for name in DATABASE_FILES[1:]))
        in_app("mkdir", "-p", "databases", "files/covers")
        in_app("tar", "-xof", ARCHIVE)
    finally:
        adb("shell", "rm", "-f", ARCHIVE)


def main():
    removing = sys.argv[1:] == ["--remove"]
    if sys.argv[1:] and not removing:
        sys.exit(f"Usage: {sys.argv[0]} [--remove]")
    if f"package:{APP}" not in adb("shell", "pm", "list", "packages", APP).decode().split():
        sys.exit(f"{APP} is not installed")
    adb("shell", "am", "force-stop", APP)
    with tempfile.TemporaryDirectory() as work:
        folder = pathlib.Path(work)
        database = open_database(folder)
        covers = remove_records(database) if removing else add_records(database, folder)
        database.commit()
        database.execute("PRAGMA journal_mode = DELETE")
        total = database.execute("SELECT count(*) FROM records").fetchone()[0]
        database.close()
        if covers:
            install(folder / DATABASE, [] if removing else covers)
            if removing:
                in_app("rm", "-f", *(f"files/covers/{cover}" for cover in covers))
    print(f"{'Removed' if removing else 'Added'} {len(covers)} test records, the library now has {total}")


if __name__ == "__main__":
    main()
