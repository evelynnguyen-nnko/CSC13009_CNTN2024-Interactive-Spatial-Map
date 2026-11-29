"""Small shared geometry helpers for offline generation/validation (world units)."""
EPS = 1e-7


def rectangle(x, y, width, height):
    return dict(type="rectangle", x=x, y=y, width=width, height=height)


def vertices(shape):
    if shape["type"] == "polygon":
        return shape["vertices"]
    x, y, w, h = (shape[k] for k in ("x", "y", "width", "height"))
    return [[x, y], [x + w, y], [x + w, y + h], [x, y + h]]


def bounds(shape):
    points = vertices(shape)
    xs, ys = zip(*points)
    return min(xs), min(ys), max(xs), max(ys)


def cross(a, b, p):
    return (b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0])


def on_segment(p, a, b):
    return (abs(cross(a, b, p)) < EPS
            and min(a[0], b[0]) - EPS <= p[0] <= max(a[0], b[0]) + EPS
            and min(a[1], b[1]) - EPS <= p[1] <= max(a[1], b[1]) + EPS)


def contains(shape, p, boundary=True):
    points = vertices(shape)
    inside = False
    for a, b in zip(points, points[1:] + points[:1]):
        if on_segment(p, a, b):
            return boundary
        if (a[1] > p[1]) != (b[1] > p[1]):
            x = a[0] + (p[1] - a[1]) * (b[0] - a[0]) / (b[1] - a[1])
            if p[0] < x:
                inside = not inside
    return inside


def area(shape):
    points = vertices(shape)
    return abs(sum(a[0] * b[1] - b[0] * a[1]
                   for a, b in zip(points, points[1:] + points[:1]))) / 2


def segments_intersect(a, b, c, d):
    if any((on_segment(p, u, v)) for p, u, v in
           ((a, c, d), (b, c, d), (c, a, b), (d, a, b))):
        return True
    return cross(a, b, c) * cross(a, b, d) < 0 and cross(c, d, a) * cross(c, d, b) < 0


def convex_overlap(first, second):
    """Separating-axis test: boundary contact is allowed; positive area is not.

    Dataset v1 deliberately supports convex store footprints only.
    """
    a, b = vertices(first), vertices(second)
    for points in (a, b):
        for start, end in zip(points, points[1:] + points[:1]):
            axis = (-(end[1] - start[1]), end[0] - start[0])
            pa = [p[0] * axis[0] + p[1] * axis[1] for p in a]
            pb = [p[0] * axis[0] + p[1] * axis[1] for p in b]
            if min(max(pa), max(pb)) <= max(min(pa), min(pb)) + EPS:
                return False
    return True
