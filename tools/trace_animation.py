#!/usr/bin/env python3
"""Turns a flat, outlined hand-drawn animation into vector outlines for the engine.

    tools/trace_animation.py VIDEO OUT.flip [--check DIR]

Works on drawings with a plain background, dark cloth, light areas and black lines. Every
distinct drawing is traced once and keeps its own hold time, so the rhythm of the original
survives. With --check, each traced drawing is painted next to its frame and compared.

The file (big endian): "FLIP", version, tick rate, colour count, RGB colours; frame width and
height, and the left, top and right of the part in use; a timeline of (drawing, ticks); then per
drawing its shapes, each a colour and a closed outline: its first point and then steps, in quarter
pixels. Later shapes cover earlier ones. Where the stage shows through a gap between the figures,
the shapes around it are cut open, so that a scene can stand behind the film.

Needs numpy, OpenCV and ffmpeg.
"""

import argparse
import os
import struct
import subprocess
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import cv2
import numpy as np

UP = 4  # tracing happens on an enlarged frame, for outlines finer than a pixel
FOOT = 16  # rows added below, so that robes run on past the edge of the screen
BACKGROUND, LINE, CLOTH, WHITE, SKIN, HAIR = range(6)

# Specks below this many square pixels are compression noise.
SMALLEST = {BACKGROUND: 8, LINE: 7, CLOTH: 6, WHITE: 2}


def frames(path):
    probe = subprocess.run(
        ["ffprobe", "-v", "error", "-select_streams", "v", "-show_entries", "stream=width,height,r_frame_rate",
         "-of", "csv=p=0", path], capture_output=True, text=True, check=True).stdout.strip().split(",")
    width, height = int(probe[0]), int(probe[1])
    top, bottom = map(int, probe[2].split("/"))
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-vsync", "0", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.uint8).reshape(-1, height, width, 3), round(top / bottom)


def drawings(film):
    """Splits the film where the picture changes. Fades to black are left out."""
    cuts = [0]
    for i in range(1, len(film)):
        if (np.abs(film[i].astype(int) - film[i - 1]).max(2) > 40).sum() > 800:
            cuts.append(i)
    held = [(a, b - a) for a, b in zip(cuts, cuts[1:] + [len(film)])]
    return [(start, hold) for start, hold in held if film[start, 0].mean() > 60]


def segment(frame, background):
    """Labels every pixel of the enlarged frame.

    An edge between two flat tones lies where the brightness is halfway between them. Which two
    tones meet is known from the nearest area that is clearly paper or clearly light.
    """
    body = frame[:-3]  # the last rows carry a dark border from the encoder
    body = np.concatenate([body, np.repeat(body[-1:], 3 + FOOT, 0)])
    calm = cv2.bilateralFilter(body, 5, 14, 1.4)  # evens out compression noise, not edges
    big = cv2.resize(calm, None, fx=UP, fy=UP, interpolation=cv2.INTER_CUBIC)
    big = cv2.GaussianBlur(big, (0, 0), 1.5)
    grey = big.astype(np.float32).mean(2)
    disc = lambda r: cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (2 * r + 1, 2 * r + 1))
    far = lambda mask: cv2.distanceTransform((~mask).astype(np.uint8), cv2.DIST_L2, 5)
    paper = cv2.erode((np.abs(big.astype(int) - background).max(2) < 14).astype(np.uint8), disc(4)) > 0
    light = grey > 134
    to_paper, to_light = far(paper), far(light)
    near_light = to_light < to_paper
    labels = np.full(grey.shape, CLOTH, np.int32)
    labels[grey < 27] = LINE
    labels[~near_light & (grey > 62) & (to_paper < 16)] = BACKGROUND
    # Fingers are only a few pixels wide: their lines never get dark and their skin never bright.
    # So what counts as light is judged against the brightest and darkest pixel close by.
    high, low = cv2.dilate(grey, disc(7)), cv2.erode(grey, disc(7))
    middle = np.maximum(cv2.GaussianBlur((high + low) / 2, (0, 0), 2), 84)
    labels[near_light & (to_light < 6) & ((grey > middle) | (grey > high - 26))] = WHITE
    # Every edge towards paper or light is drawn with a line, however faint the encoder left it.
    open_area = (labels == BACKGROUND) | (labels == WHITE)
    labels[(labels == CLOTH) & (far(open_area) < 3.2)] = LINE
    return labels, big


def outline(contour, scale):
    """Smooths away the staircase, keeps corners, and drops points that add nothing."""
    points = contour[:, 0].astype(np.float32)
    n = len(points)
    if n >= 24:
        kernel = np.exp(-0.5 * (np.arange(-9, 10) / 3.2) ** 2)
        kernel /= kernel.sum()
        padded = np.concatenate([points[-9:], points, points[:9]])
        points = np.stack([np.convolve(padded[:, k], kernel, "valid") for k in (0, 1)], 1)
    slim = cv2.approxPolyDP(points.astype(np.float32).reshape(-1, 1, 2), 0.75, True)[:, 0]
    return (slim + 0.5) / scale


def trace(frame, background):
    """Shapes of one drawing, in order of painting. Only the part around the figures is examined."""
    drawn = np.abs(frame[:-3].astype(int) - background).max(2) > 40
    rows, columns = np.where(drawn.any(1))[0], np.where(drawn.any(0))[0]
    top, left, right = max(rows[0] - 8, 0), max(columns[0] - 8, 0), columns[-1] + 9
    corner = np.array([left, top])
    return [(color, line + corner) for color, line in trace_part(frame[top:, left:right], background)]


def trace_part(frame, background):
    cv2.setNumThreads(1)
    labels, big = segment(frame, background)
    shapes = []
    # The whole figure in line colour goes below everything else. Without it the stage would shine
    # through where the soft edges of two neighbours meet.
    under = cv2.erode((labels != BACKGROUND).astype(np.uint8), cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (5, 5)))
    layers = [(LINE, under)] + [(kind, (labels == kind).astype(np.uint8)) for kind in (BACKGROUND, LINE, CLOTH, WHITE)]
    for layer, (kind, area_mask) in enumerate(layers):
        count, parts, stats, _ = cv2.connectedComponentsWithStats(area_mask, connectivity=4)
        for part in range(1, count):
            area = stats[part, cv2.CC_STAT_AREA]
            if area < SMALLEST[kind] * UP * UP:
                continue
            x, y, w, h = stats[part, :4]
            if kind == BACKGROUND and (x == 0 or y == 0):
                continue  # the stage itself
            mask = (parts[y:y + h, x:x + w] == part).astype(np.uint8)
            color = kind
            if kind == WHITE:
                core = cv2.erode(mask, np.ones((3, 3), np.uint8)) if area > 400 else mask
                inside = big[y:y + h, x:x + w][core > 0].astype(float)
                bright = inside[inside.mean(1) >= np.percentile(inside.mean(1), 60)]
                # Skin is always a little warm and cloth never is. Single fingers have lost their
                # colour to compression, but they are also dimmer than any cuff.
                warm = (bright[:, 0] - bright[:, 1]).mean()
                level = bright.mean()
                if level < 155:
                    continue  # a speck left by the encoder
                finger = level < 222 and area < 60 * UP * UP
                color = SKIN if warm > 2 or (warm > 0 and level < 246) or finger else WHITE
            padded = cv2.copyMakeBorder(mask, 1, 1, 1, 1, cv2.BORDER_CONSTANT)
            found, _ = cv2.findContours(padded, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
            contour = max(found, key=cv2.contourArea) + np.array([x - 1, y - 1])
            line = outline(contour, UP)
            if len(line) >= 3:
                shapes.append((layer > 0, -cv2.contourArea(contour), color, line))
    # A shape inside another is always smaller, so this order is also the order of painting.
    shapes.sort(key=lambda shape: shape[:2])
    return part_hair([(color, line) for _, _, color, line in shapes], (labels == CLOTH).astype(np.uint8))


def part_hair(shapes, cloth):
    """Gives beard and head cord their own colour, so that clothes can be recoloured without them.

    Both sit right at the crown of the headscarf: the highest white shape with the long scarf
    hanging just below it. A raised cuff has none.
    """
    whites = [line for color, line in shapes if color == WHITE and area_of(line) > 100]
    scarves = [(line.min(0), line.max(0)) for line in whites if area_of(line) > 400]

    def is_crown(line):
        x, y = line[:, 0].mean(), line[:, 1].min()
        return any(low[0] < x < high[0] and -1 < low[1] - y < 35 for low, high in scarves)

    crowns = [line for line in whites if is_crown(line)]
    if not crowns:
        return shapes
    crown = min(crowns, key=lambda line: line[:, 1].min())
    middle, top = crown[:, 0].mean(), crown[:, 1].min()
    left, right, low = middle - 38, middle + 45, top + 75

    def at_head(line):
        (x0, y0), (x1, y1) = line.min(0), line.max(0)
        return x0 > left and x1 < right and y0 > top - 4 and y1 < low and area_of(line) > 12

    # Dark specks between fingers belong to the lines. They must not take the colour of the clothes.
    speck = lambda color, line: color == CLOTH and area_of(line) < 60
    parted = [(HAIR if color == CLOTH and at_head(line) else LINE if speck(color, line) else color, line) for color, line in shapes]
    if any(color == HAIR and line[:, 1].max() > top + 36 for color, line in parted):
        return parted
    # The beard runs into the robe. It is what comes off first when the dark area is worn down.
    x, y, x2, y2 = (max(int(v * UP), 0) for v in (left, top + 14, right, low + 20))
    dark = cloth[y:y2, x:x2]
    for radius in range(1, 12):
        disc = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (2 * radius + 1, 2 * radius + 1))
        count, parts, stats, _ = cv2.connectedComponentsWithStats(cv2.erode(dark, disc), connectivity=4)
        found = []
        for part in range(1, count):
            px, py, w, h, area = stats[part]
            inside = px > 2 and py > 2 and px + w < x2 - x - 2 and py + h < (low - top - 14) * UP
            if inside and area > 60 * UP and py + h > 24 * UP:
                found.append((area, part))
        if found:
            beard = cv2.dilate((parts == max(found)[1]).astype(np.uint8), disc) & dark
            outlines, _ = cv2.findContours(cv2.copyMakeBorder(beard, 1, 1, 1, 1, cv2.BORDER_CONSTANT), cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
            line = outline(max(outlines, key=cv2.contourArea) + np.array([x - 1, y - 1]), UP)
            return parted + [(HAIR, line)]
    return parted


def area_of(line):
    return cv2.contourArea(line.astype(np.float32))


def crosses(a, b, line):
    """Whether the segment from a to b properly crosses an edge of the outline."""
    c, d = line, np.roll(line, -1, 0)
    side = lambda p, q, r: (q[..., 0] - p[..., 0]) * (r[..., 1] - p[..., 1]) - (q[..., 1] - p[..., 1]) * (r[..., 0] - p[..., 0])
    apart = side(a, b, c) * side(a, b, d) < -1e-9
    return bool((apart & (side(c, d, a) * side(c, d, b) < -1e-9)).any())


def punch(line, gap):
    """Cuts a gap into an outline by way of a slit of no width, so that it stays one closed line."""
    turn = lambda ring: np.sum(ring[:, 0] * np.roll(ring[:, 1], -1) - np.roll(ring[:, 0], -1) * ring[:, 1])
    if turn(line) * turn(gap) > 0:
        gap = gap[::-1]
    distance = np.hypot(*(line[:, None] - gap[None]).transpose(2, 0, 1))
    for flat in np.argsort(distance, None):
        i, k = np.unravel_index(flat, distance.shape)
        if not crosses(line[i], gap[k], line) and not crosses(line[i], gap[k], gap):
            return np.concatenate([line[: i + 1], gap[k:], gap[: k + 1], line[i:]])
    raise ValueError("no room for a slit")


def open_gaps(shapes):
    """Replaces patches in the colour of the stage by real openings in everything below them."""
    result = []
    for color, line in shapes:
        if color != BACKGROUND:
            result.append((color, line))
            continue
        for index, (below, around) in enumerate(result):
            ring = around.astype(np.float32).reshape(-1, 1, 2)
            inside = [cv2.pointPolygonTest(ring, (float(x), float(y)), False) > 0 for x, y in line]
            if all(inside):
                result[index] = (below, punch(around, line))
    return result


def short_edges(line):
    """Splits long edges, so that every step fits in a signed byte."""
    points = []
    for a, b in zip(line, np.roll(line, -1, 0)):
        pieces = int(np.ceil(np.abs(b - a).max() / 30)) or 1
        points += [a + (b - a) * k / pieces for k in range(pieces)]
    return np.array(points)


def steps(points):
    return np.diff(points, axis=0).astype(np.int8).tobytes()


def silhouette(shapes):
    return np.concatenate([line for _, line in shapes])


def paint(shapes, colors, size, scale=1):
    picture = np.empty((size[1] * scale, size[0] * scale, 3), np.uint8)
    picture[:] = colors[BACKGROUND]
    for color, line in shapes:
        cv2.fillPoly(picture, [np.round(line * scale * 16 - 8).astype(np.int32)], [int(c) for c in colors[color]], cv2.LINE_AA, 4)
    return picture


def main():
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("video")
    options.add_argument("out")
    options.add_argument("--check")
    args = options.parse_args()

    film, rate = frames(args.video)
    held = drawings(film)
    height, width = film.shape[1:3]
    background = np.median(film[held[0][0], : height // 3].reshape(-1, 3), 0)
    with ProcessPoolExecutor(max_workers=max(1, os.cpu_count() // 2)) as pool:
        book = list(pool.map(trace, [film[start] for start, _ in held], [background] * len(held)))

    # Colours are measured, not chosen: the middle value of everything traced as one kind.
    samples = {kind: [] for kind in range(6)}
    for (start, _), shapes in list(zip(held, book))[::6]:
        for color, line in shapes:
            mask = np.zeros((height, width), np.uint8)
            cv2.fillPoly(mask, [line.astype(np.int32)], 1)
            mask = cv2.erode(mask, np.ones((5, 5), np.uint8))
            tone = film[start][mask > 0]
            limits = {CLOTH: (34, 60), WHITE: (245, 256), SKIN: (205, 250), HAIR: (18, 60)}.get(color)
            if limits is not None and len(tone):
                samples[color].append(tone[(tone.mean(1) > limits[0]) & (tone.mean(1) < limits[1])])
    colors = [background, np.array([14, 14, 14])] + [np.median(np.concatenate(samples[k]), 0) for k in (CLOTH, WHITE, SKIN, HAIR)]
    colors = [np.round(c).astype(int) for c in colors]

    with open(args.out, "wb") as out:
        out.write(b"FLIP" + struct.pack(">BBB", 1, rate, len(colors)))
        for color in colors:
            out.write(bytes(int(c) for c in color))
        everything = np.concatenate([silhouette(shapes) for shapes in book])
        left, top, right = everything[:, 0].min(), everything[:, 1].min(), everything[:, 0].max()
        # Frame size, then the box that the figures use over the whole film.
        out.write(struct.pack(">5H", width, height, int(left), int(top), int(np.ceil(right))))
        out.write(struct.pack(">H", len(held)))
        for index, (_, hold) in enumerate(held):
            out.write(struct.pack(">HB", index, hold))
        out.write(struct.pack(">H", len(book)))
        for shapes in map(open_gaps, book):
            out.write(struct.pack(">H", len(shapes)))
            for color, line in shapes:
                line = short_edges(line)
                out.write(struct.pack(">BH", color, len(line)))
                fine = np.round(line * 4).astype(int)
                out.write(struct.pack(">hh", *fine[0]) + steps(fine))

    points = sum(len(line) for shapes in book for _, line in shapes)
    print(f"{len(book)} drawings, {points} points, {Path(args.out).stat().st_size // 1024} KB, box {left:.0f}-{right:.0f} x {top:.0f}")
    print("colours", ["#%02X%02X%02X" % tuple(c) for c in colors])
    if args.check:
        Path(args.check).mkdir(parents=True, exist_ok=True)
        worst = []
        for index, ((start, _), shapes) in enumerate(zip(held, book)):
            mine = paint(shapes, colors, (width, height))
            error = np.abs(mine.astype(int) - film[start]).mean(2)[:-3]
            figure = error[int(top):, int(left):int(right)]
            worst.append(((figure > 60).mean() * 100, figure.mean(), index))
            both = np.hstack([film[start][380:, 380:880], paint(shapes, colors, (width, height), 1)[380:, 380:880]])
            cv2.imwrite(f"{args.check}/{index:02d}.png", both[..., ::-1])
        print("pixels that differ clearly: mean %.2f %%, worst %.2f %% (drawing %d)" % (np.mean([w[0] for w in worst]), *[max(worst)[k] for k in (0, 2)]))


if __name__ == "__main__":
    main()
