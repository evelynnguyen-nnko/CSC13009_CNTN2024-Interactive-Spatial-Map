package com.example.florea.map;

/** Pure screen-space logo rules. No Android objects or work in the loader required. */
public final class LabelPolicy {
    private LabelPolicy() { }

    /** Scale from source bitmap pixels to screen pixels; zero means show the name.
     * The complete rectangular mark (including corners) fits inside the safe circle.
     */
    public static double logoScale(double radiusPixels, int sourceWidth, int sourceHeight,
                                   boolean anchor, double relativeZoom, double density) {
        if (sourceWidth <= 0 || sourceHeight <= 0 || radiusPixels <= 0 || density <= 0) return 0;
        if (!anchor && relativeZoom < 1.8) return 0;
        double scale = Math.min(radiusPixels * 1.56 / Math.hypot(sourceWidth, sourceHeight),
                Math.min((anchor ? 112 : 88) * density / sourceWidth,
                        (anchor ? 42 : 28) * density / sourceHeight));
        double minHeight = sourceWidth > sourceHeight * 6 ? 6 : 10;
        return sourceWidth * scale >= 20 * density && sourceHeight * scale >= minHeight * density ? scale : 0;
    }
}
