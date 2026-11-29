package com.example.florea.map;

/** Pure screen-space logo rules. No Android objects or work in the loader required. */
public final class LabelPolicy {
    private LabelPolicy() { }

    /** What a store shows at the current zoom, richest first. */
    public enum Level { LOGO, BADGE, DOT, NONE }

    /** Smallest category badge diameter (dp) that still reads as an icon. */
    public static final double BADGE_MIN_DP = 10;
    /** Largest badge diameter (dp) and its share of the store's safe-circle diameter. */
    public static final double BADGE_MAX_DP = 13;
    public static final double BADGE_RADIUS_FACTOR = 1.0;
    /** Diameter (dp) of the plain dot shown when a store is too small for a badge. */
    public static final double DOT_MAX_DP = 7;

    /** Badge diameter in screen pixels for a store whose safe circle has this radius. */
    public static double badgeDiameter(double radiusPixels, double density) {
        return Math.min(radiusPixels * BADGE_RADIUS_FACTOR, BADGE_MAX_DP * density);
    }

    /**
     * Level of detail. Stores with a brand logo that fits show the logo; otherwise a category
     * badge (rounded icon) when the store is big enough, else a plain dot. Stores that are
     * too small even for a dot show nothing.
     */
    public static Level level(double logoScale, double radiusPixels, double density) {
        if (logoScale > 0) return Level.LOGO;
        if (badgeDiameter(radiusPixels, density) >= BADGE_MIN_DP * density) return Level.BADGE;
        if (radiusPixels >= 1.2 * density) return Level.DOT;
        return Level.NONE;
    }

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
