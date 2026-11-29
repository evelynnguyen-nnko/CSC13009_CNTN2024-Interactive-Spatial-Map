package com.example.florea.model;

/** Immutable world geometry. No Android drawing or screen coordinates here. */
public final class MapShape {
    private static final double EPSILON = 1e-6;
    private final double[] points;
    public final boolean rectangle;
    public final double left, top, right, bottom;

    private MapShape(boolean rectangle, double[] vertices) {
        this.rectangle = rectangle;
        points = vertices.clone();
        double l = points[0], r = l, t = points[1], b = t;
        for (int i = 0; i < points.length; i += 2) {
            l = Math.min(l, points[i]); r = Math.max(r, points[i]);
            t = Math.min(t, points[i + 1]); b = Math.max(b, points[i + 1]);
        }
        left = l; top = t; right = r; bottom = b;
    }

    public static MapShape rectangle(double x, double y, double width, double height) {
        if (width <= 0 || height <= 0) throw new IllegalArgumentException("Empty rectangle");
        return new MapShape(true, new double[]{x, y, x + width, y, x + width, y + height, x, y + height});
    }

    public static MapShape polygon(double... vertices) {
        if (vertices.length < 6 || vertices.length % 2 != 0) {
            throw new IllegalArgumentException("A polygon needs at least three vertices");
        }
        return new MapShape(false, vertices);
    }

    public int vertexCount() { return points.length / 2; }
    public double x(int index) { return points[index * 2]; }
    public double y(int index) { return points[index * 2 + 1]; }

    /** Boundary-inclusive ray casting also handles the two concave L anchors. */
    public boolean contains(double x, double y) {
        if (x < left - EPSILON || x > right + EPSILON
                || y < top - EPSILON || y > bottom + EPSILON) return false;
        if (rectangle) return true;
        boolean inside = false;
        int count = vertexCount();
        for (int i = 0, j = count - 1; i < count; j = i++) {
            double ax = x(j), ay = y(j), bx = x(i), by = y(i);
            double dx = bx - ax, dy = by - ay;
            double cross = dx * (y - ay) - dy * (x - ax);
            if (Math.abs(cross) <= EPSILON * Math.max(1, Math.hypot(dx, dy))
                    && x >= Math.min(ax, bx) - EPSILON && x <= Math.max(ax, bx) + EPSILON
                    && y >= Math.min(ay, by) - EPSILON && y <= Math.max(ay, by) + EPSILON) return true;
            if ((ay > y) != (by > y) && x < ax + (y - ay) * dx / dy) inside = !inside;
        }
        return inside;
    }
}
