package com.example.florea.map;

import com.example.florea.model.MallData;
import com.example.florea.model.MapShape;
import com.example.florea.model.Store;
import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;

public class HitTesterTest {
    private final MapShape uniqlo = MapShape.polygon(60,60, 780,60, 780,260, 650,260, 650,390, 60,390);

    private Store store(String id, MapShape geometry) {
        return new Store(id, id, "FASHION", "A", "SHOP", "10:00 - 22:00", "Mock store",
                Store.Status.OPEN, geometry, 100, 100, 30);
    }

    @Test public void concaveAnchorDoesNotSelectItsEmptyEntranceRecess() {
        assertTrue(uniqlo.contains(700, 150));
        assertTrue(uniqlo.contains(600, 350));
        assertFalse(uniqlo.contains(700, 300));
        assertNull(HitTester.find(Collections.singletonList(store("A-001", uniqlo)), 700, 300));
    }

    @Test public void polygonEdgesAndNearBorderPointsArePrecise() {
        assertTrue(uniqlo.contains(650, 300));
        assertTrue(uniqlo.contains(649.99, 300));
        assertFalse(uniqlo.contains(650.01, 300));
        assertTrue(uniqlo.contains(780, 260));
        assertFalse(uniqlo.contains(780.01, 260));
    }

    @Test public void rectangleBoundariesAndWalkwayAreHandled() {
        MapShape rectangle = MapShape.rectangle(10, 20, 80, 60);
        assertTrue(rectangle.contains(10, 20)); assertTrue(rectangle.contains(90, 80));
        assertFalse(rectangle.contains(90.01, 50));
        assertNull(HitTester.find(Collections.singletonList(store("A", rectangle)), 500, 500));
    }

    @Test public void sharedBorderWinnerUsesStableSortedIds() {
        Store a = store("A", MapShape.rectangle(0, 0, 100, 100));
        Store b = store("B", MapShape.rectangle(100, 0, 100, 100));
        MallData data = new MallData(MapShape.rectangle(0, 0, 200, 100), Collections.emptyList(),
                Collections.emptyList(), Arrays.asList(b, a),
                Collections.singletonMap("FASHION", new MallData.Category("FASHION", "Fashion", "#CBBDD6")),
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
        assertSame(a, HitTester.find(data.stores, 100, 50));
        assertSame(b, HitTester.find(data.stores, 100.01, 50));
    }

    @Test public void filteredBorderCanSelectMatchingNeighborButNeverExcludedFootprints() {
        Store a = store("A", MapShape.rectangle(0, 0, 100, 100));
        Store b = store("B", MapShape.rectangle(100, 0, 100, 100));
        assertSame(b, HitTester.find(Arrays.asList(a, b), Collections.singleton("B"), 100, 50));
        assertNull(HitTester.find(Arrays.asList(a, b), Collections.singleton("B"), 50, 50));
    }

    @Test public void transformedTapSelectsSameActualGeometryIncludingEdges() {
        Viewport viewport = new Viewport(60, 60, 2940, 1940);
        viewport.resize(1080, 1600, 32);
        viewport.zoom(6, 300, 400, 400, 500); viewport.pan(90, -120);
        Store anchor = store("A-001", uniqlo);
        for (double[] p : new double[][]{{700,150}, {649.99,300}, {650,300}}) {
            double screenX = viewport.screenX(p[0]), screenY = viewport.screenY(p[1]);
            assertSame(anchor, HitTester.find(Collections.singletonList(anchor),
                    viewport.worldX(screenX), viewport.worldY(screenY)));
        }
        assertNull(HitTester.find(Collections.singletonList(anchor),
                viewport.worldX(viewport.screenX(700)), viewport.worldY(viewport.screenY(300))));
    }
}
