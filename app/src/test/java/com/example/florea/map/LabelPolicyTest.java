package com.example.florea.map;

import org.junit.Test;
import static org.junit.Assert.*;

public class LabelPolicyTest {
    @Test public void smallStoresKeepNamesUntilZoomAndSpaceAllowAReadableLogo() {
        assertEquals(0, LabelPolicy.logoScale(80, 200, 100, false, 1, 1), 0);
        assertEquals(0, LabelPolicy.logoScale(8, 200, 100, false, 4, 1), 0);
        assertTrue(LabelPolicy.logoScale(80, 200, 100, false, 2, 1) > 0);
    }

    @Test public void anchorsCanShowTheirMarkAtFitButNeverStretchItsAspectRatio() {
        double size = LabelPolicy.logoScale(70, 220, 100, true, 1, 1);
        assertTrue(size > 0);
        assertEquals(2.2, (220 * size) / (100 * size), 1e-9);
    }

    @Test public void logoCornersRemainInsideSafeCircleAcrossStoreSizesAndDensities() {
        for (double density : new double[]{1, 2, 3}) for (int radius = 1; radius <= 200; radius += 3)
            for (int width : new int[]{32, 128, 256}) for (int height : new int[]{24, 128, 256}) {
                double scale = LabelPolicy.logoScale(radius, width, height, true, 4, density);
                assertTrue(Math.hypot(width * scale / 2, height * scale / 2) <= radius * .78 + 1e-7);
                assertTrue(width * scale <= 112 * density + 1e-7);
                assertTrue(height * scale <= 42 * density + 1e-7);
            }
    }

    @Test public void levelFallsFromLogoToCategoryBadgeToDotToNothing() {
        assertEquals(LabelPolicy.Level.LOGO, LabelPolicy.level(1.0, 5, 1));
        assertEquals(LabelPolicy.Level.BADGE, LabelPolicy.level(0, 40, 1));
        assertEquals(LabelPolicy.Level.DOT, LabelPolicy.level(0, 6, 1));
        assertEquals(LabelPolicy.Level.NONE, LabelPolicy.level(0, .5, 1));
    }

    @Test public void badgeNeverExceedsItsSafeCircleOrTheMaximumSize() {
        for (double density : new double[]{1, 2, 3}) for (int radius = 1; radius <= 300; radius += 7) {
            double d = LabelPolicy.badgeDiameter(radius, density);
            assertTrue(d <= radius * LabelPolicy.BADGE_RADIUS_FACTOR + 1e-9);
            assertTrue(d <= LabelPolicy.BADGE_MAX_DP * density + 1e-9);
        }
    }

    @Test public void missingOrInvalidImageDimensionsUseTheBrandName() {
        assertEquals(0, LabelPolicy.logoScale(80, 0, 100, true, 1, 1), 0);
        assertEquals(0, LabelPolicy.logoScale(80, 100, 0, true, 1, 1), 0);
        assertEquals(0, LabelPolicy.logoScale(0, 100, 100, true, 1, 1), 0);
    }
}
