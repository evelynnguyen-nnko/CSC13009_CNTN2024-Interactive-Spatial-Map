package com.example.florea.map;

import org.junit.Test;
import static org.junit.Assert.*;

public class ViewportTest {
    private Viewport viewport() {
        Viewport v = new Viewport(0, 0, 1000, 1000);
        v.resize(500, 500, 20);
        return v;
    }

    @Test public void fittedViewContainsWholeMapAndCentersSmallerAxis() {
        Viewport v = new Viewport(60, 60, 2940, 1940);
        v.resize(1080, 1600, 32);
        assertEquals(32, v.screenX(60), 1e-6);
        assertEquals(1048, v.screenX(2940), 1e-6);
        assertEquals(800, v.screenY(1000), 1e-6);
        assertTrue(v.screenY(60) >= 32);
        assertTrue(v.screenY(1940) <= 1568);
        assertTrue(v.isAtFit());
    }

    @Test public void worldScreenRoundTripAfterPanAndZoom() {
        Viewport v = viewport();
        v.zoom(4, 250, 250, 250, 250); v.pan(-73, 48);
        for (double x : new double[]{0, .01, 123.45, 500, 999.99}) {
            assertEquals(x, v.worldX(v.screenX(x)), 1e-9);
            assertEquals(x, v.worldY(v.screenY(x)), 1e-9);
        }
    }

    @Test public void offCentrePinchKeepsWorldPointUnderFocus() {
        Viewport v = viewport();
        double x = v.worldX(350), y = v.worldY(280);
        v.zoom(2, 350, 280, 350, 280);
        assertEquals(x, v.worldX(350), 1e-8);
        assertEquals(y, v.worldY(280), 1e-8);
    }

    @Test public void movingPinchFocusIncludesTwoFingerTranslation() {
        Viewport v = viewport();
        double x = v.worldX(200), y = v.worldY(210);
        v.zoom(1.3, 200, 210, 230, 235);
        assertEquals(x, v.worldX(230), 1e-8);
        assertEquals(y, v.worldY(235), 1e-8);
    }

    @Test public void boundedPanCannotMoveLargeMapPastEitherEdge() {
        Viewport v = viewport(); v.zoom(4, 250, 250, 250, 250);
        v.pan(1e8, 1e8);
        assertEquals(20, v.screenX(0), 1e-6); assertEquals(20, v.screenY(0), 1e-6);
        v.pan(-1e8, -1e8);
        assertEquals(480, v.screenX(1000), 1e-6); assertEquals(480, v.screenY(1000), 1e-6);
    }

    @Test public void fittedSmallAxisStaysCenteredWhenDragged() {
        Viewport v = new Viewport(0, 0, 1000, 500); v.resize(500, 800, 20);
        v.pan(2000, -2000);
        assertEquals(250, v.screenX(500), 1e-6);
        assertEquals(400, v.screenY(250), 1e-6);
    }

    @Test public void zoomLimitsAndResetTransformAreExact() {
        Viewport v = viewport();
        v.zoom(1e8, 250, 250, 250, 250);
        assertEquals(v.getFitScale() * Viewport.MAX_ZOOM, v.getScale(), 1e-8);
        v.zoom(1e-8, 250, 250, 250, 250);
        assertEquals(v.getFitScale(), v.getScale(), 1e-8);
        assertTrue(v.isAtFit());
        v.zoom(3, 250, 250, 250, 250); v.pan(30, -10);
        v.setTransform(v.getFitScale(), v.getDefaultX(), v.getDefaultY());
        assertTrue(v.isAtFit());
    }

    @Test public void resizePreservesRelativeZoomAndMeaningfulWorldFocus() {
        Viewport v = viewport(); v.resize(500, 700, 20);
        v.zoom(3, 250, 350, 250, 350); v.pan(15, -10);
        double focusX = v.worldX(250), focusY = v.worldY(350);
        v.resize(900, 600, 20);
        assertEquals(3, v.getScale() / v.getFitScale(), 1e-8);
        assertEquals(focusX, v.worldX(450), 1e-8);
        assertEquals(focusY, v.worldY(300), 1e-8);
    }

    @Test public void emptySizeAndInvalidGestureDoNotCorruptTransform() {
        Viewport v = viewport(); double scale = v.getScale();
        v.resize(0, 0, 20); v.zoom(Double.NaN, 0, 0, 0, 0);
        v.setTransform(Double.POSITIVE_INFINITY, 0, 0);
        assertEquals(scale, v.getScale(), 0);
        assertTrue(v.isAtFit());
    }

    @Test public void locateUsesAvailableViewportAndKeepsAnEdgeTargetVisibleWithinZoomLimits() {
        Viewport v = viewport();
        double[] middle = v.focusTransform(500, 500, 100, 80);
        v.setTransform(middle[0], middle[1], middle[2]);
        assertEquals(250, v.screenX(500), 1e-6); assertEquals(250, v.screenY(500), 1e-6);
        assertTrue(v.getScale() > v.getFitScale());
        double[] edge = v.focusTransform(950, 50, 40, 40);
        v.setTransform(edge[0], edge[1], edge[2]);
        assertTrue(v.screenX(950) >= 0 && v.screenX(950) <= 500);
        assertTrue(v.screenY(50) >= 0 && v.screenY(50) <= 500);
        assertTrue(v.getScale() <= v.getFitScale() * Viewport.MAX_ZOOM);
    }
}
