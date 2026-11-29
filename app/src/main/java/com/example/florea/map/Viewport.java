package com.example.florea.map;

/** Pure Java math: screen = world * scale + translation (map-local pixels). */
public final class Viewport {
    private final double left, top, right, bottom;
    private double width, height, padding, fitScale, scale = 1, translationX, translationY;
    private boolean ready;
    public static final double MAX_ZOOM = 12;

    public Viewport(double left, double top, double right, double bottom) {
        if (right <= left || bottom <= top) throw new IllegalArgumentException("Invalid map bounds");
        this.left = left; this.top = top; this.right = right; this.bottom = bottom;
    }

    /** Keep relative zoom/world focus when orientation or available map size changes. */
    public void resize(double width, double height, double padding) {
        if (width <= 0 || height <= 0) return;
        double focusX = ready ? worldX(this.width / 2) : (left + right) / 2;
        double focusY = ready ? worldY(this.height / 2) : (top + bottom) / 2;
        double relativeZoom = ready ? scale / fitScale : 1;
        this.width = width; this.height = height;
        this.padding = Math.max(0, Math.min(padding, Math.min(width, height) / 4));
        fitScale = Math.min((width - 2 * this.padding) / (right - left),
                (height - 2 * this.padding) / (bottom - top));
        ready = true;
        setTransform(fitScale * relativeZoom, width / 2 - focusX * fitScale * relativeZoom,
                height / 2 - focusY * fitScale * relativeZoom);
    }

    public boolean pan(double dx, double dy) {
        return setTransform(scale, translationX + dx, translationY + dy);
    }

    /** Includes a moving two-finger focus, so two-finger translation does not jump. */
    public boolean zoom(double factor, double oldFocusX, double oldFocusY, double focusX, double focusY) {
        if (!ready || !Double.isFinite(factor) || factor <= 0) return false;
        double wx = worldX(oldFocusX), wy = worldY(oldFocusY);
        double nextScale = clamp(scale * factor, fitScale, fitScale * MAX_ZOOM);
        return setTransform(nextScale, focusX - wx * nextScale, focusY - wy * nextScale);
    }

    public boolean setTransform(double nextScale, double x, double y) {
        if (!ready || !Double.isFinite(nextScale) || !Double.isFinite(x) || !Double.isFinite(y)) return false;
        nextScale = clamp(nextScale, fitScale, fitScale * MAX_ZOOM);
        x = clampAxis(x, left, right, width, nextScale);
        y = clampAxis(y, top, bottom, height, nextScale);
        boolean changed = Math.abs(nextScale - scale) > 1e-9
                || Math.abs(x - translationX) > 1e-7 || Math.abs(y - translationY) > 1e-7;
        scale = nextScale; translationX = x; translationY = y;
        return changed;
    }

    /** Target camera for the actual unobscured MapView, clamped when applied. */
    public double[] focusTransform(double worldX, double worldY, double objectWidth, double objectHeight) {
        double target = Math.min((width - 2 * padding) * .65 / Math.max(1, objectWidth),
                (height - 2 * padding) * .65 / Math.max(1, objectHeight));
        target = clamp(target, fitScale * 1.5, fitScale * MAX_ZOOM);
        return new double[]{target, width / 2 - worldX * target, height / 2 - worldY * target};
    }

    private double clampAxis(double translation, double start, double end, double size, double zoom) {
        if ((end - start) * zoom <= size - 2 * padding + 1e-7) return size / 2 - (start + end) / 2 * zoom;
        return clamp(translation, size - padding - end * zoom, padding - start * zoom);
    }

    private static double clamp(double value, double min, double max) { return Math.max(min, Math.min(value, max)); }
    public double worldX(double x) { return (x - translationX) / scale; }
    public double worldY(double y) { return (y - translationY) / scale; }
    public double screenX(double x) { return x * scale + translationX; }
    public double screenY(double y) { return y * scale + translationY; }
    public double getScale() { return scale; }
    public double getTranslationX() { return translationX; }
    public double getTranslationY() { return translationY; }
    public double getFitScale() { return fitScale; }
    public double getDefaultX() { return width / 2 - (left + right) / 2 * fitScale; }
    public double getDefaultY() { return height / 2 - (top + bottom) / 2 * fitScale; }
    public boolean isReady() { return ready; }
    public boolean isAtFit() {
        return ready && Math.abs(scale - fitScale) < 1e-7
                && Math.abs(translationX - getDefaultX()) < 1e-4 && Math.abs(translationY - getDefaultY()) < 1e-4;
    }
}
