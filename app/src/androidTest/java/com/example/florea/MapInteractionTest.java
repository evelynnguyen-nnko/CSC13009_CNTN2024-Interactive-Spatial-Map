package com.example.florea;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.florea.map.MallMapView;
import com.example.florea.map.HitTester;
import com.example.florea.map.Viewport;
import com.example.florea.model.MallData;
import com.example.florea.model.Store;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.Assert.*;

/** Real Android MotionEvents exercise detectors + map-local coordinate conversion. */
@RunWith(AndroidJUnit4.class)
public class MapInteractionTest {
    private ActivityScenario<MainActivity> scenario;

    @Before public void launch() {
        scenario = ActivityScenario.launch(MainActivity.class);
        scenario.onActivity(a -> a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        await(() -> {
            AtomicBoolean ready = new AtomicBoolean();
            scenario.onActivity(a -> {
                MallMapView map = a.findViewById(R.id.mall_map);
                ready.set(map.getMapData() != null && map.getViewport().isReady() && map.getHeight() > 0);
            });
            return ready.get();
        });
    }

    @After public void close() {
        if (scenario != null) {
            scenario.onActivity(a -> a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
            scenario.close();
        }
    }

    @Test public void localAssetsLoadAll180AndConcaveCourtyardIsNotAStore() {
        double[] courtyard = new double[2];
        scenario.onActivity(a -> {
            MallMapView map = a.findViewById(R.id.mall_map);
            assertEquals(180, map.getMapData().stores.size());
            assertEquals(8, map.getMapData().categories.size());
            long rectangles = map.getMapData().stores.stream().filter(s -> s.geometry.rectangle).count();
            assertTrue(rectangles > 0 && rectangles < 180);
            assertTrue(map.getViewport().isAtFit());
            for (Store store : map.getMapData().stores) {
                assertSame(store, HitTester.find(map.getMapData().stores, store.labelX, store.labelY));
            }
            com.example.florea.model.MapShape garden = map.getMapData().gardens.get(0);
            courtyard[0] = (garden.left + garden.right) / 2;
            courtyard[1] = (garden.top + garden.bottom) / 2;
            assertFalse(map.getMapData().storesById.get("B-013").geometry.contains(courtyard[0], courtyard[1]));
        });
        tapStore("B-013");
        assertSelected("B-013");
        tapWorld(courtyard[0], courtyard[1]);
        assertSelected(null);
        screenshot("phase-2-fit.png");
    }

    @Test public void pinchAndPanThenTapTogglesCorrectStoreAndEmptyWalkwayClears() {
        pinch(false);
        assertSelected(null);
        drag(-80, -40);
        assertSelected(null);
        tapStore("A-033");
        assertSelected("A-033");
        screenshot("phase-2-zoom-selected.png");
        tapStore("A-033");
        assertSelected(null);
        tapStore("A-033");
        tapPublicWalkway();
        assertSelected(null);
    }

    @Test public void inwardPinchReturnsToOriginalFitWithoutResetAndKeepsSelection() {
        pinch(false);
        tapStore("A-033");
        float[] focus = new float[2], span = new float[2];
        scenario.onActivity(a -> {
            MallMapView map = a.findViewById(R.id.mall_map);
            focus[0] = map.getWidth() * .5f; focus[1] = map.getHeight() * .5f;
            // Start with separated fingers, then close them. Starting at the centre
            // gives no inward distance and cannot express zooming out on an emulator.
            span[0] = map.getWidth() * .43f; span[1] = map.getWidth() * .02f;
        });
        long down = SystemClock.uptimeMillis();
        touch(down, MotionEvent.ACTION_DOWN, focus[0] - span[0], focus[1]);
        touch(down, MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                focus[0] - span[0], focus[1], focus[0] + span[0], focus[1]);
        for (int i = 1; i <= 20; i++) {
            float half = span[0] + (span[1] - span[0]) * i / 20;
            touch(down, MotionEvent.ACTION_MOVE, focus[0] - half, focus[1], focus[0] + half, focus[1]);
        }
        touch(down, MotionEvent.ACTION_POINTER_UP | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                focus[0] - span[1], focus[1], focus[0] + span[1], focus[1]);
        touch(down, MotionEvent.ACTION_UP, focus[0] - span[1], focus[1]);
        scenario.onActivity(a -> {
            Viewport v = ((MallMapView) a.findViewById(R.id.mall_map)).getViewport();
            assertEquals("Inward pinch must reach fit without Reset", 1,
                    v.getScale() / v.getFitScale(), 1e-6);
            assertTrue(v.isAtFit());
        });
        assertSelected("A-033");
    }

    @Test public void deselectionRestoresExactBaseAppearanceAndResetKeepsSelection() {
        Bitmap[] before = new Bitmap[1], after = new Bitmap[1];
        String[] closed = new String[1];
        scenario.onActivity(a -> {
            MallMapView map = a.findViewById(R.id.mall_map);
            closed[0] = map.getMapData().stores.stream().filter(s -> s.status == Store.Status.CLOSED)
                    .findFirst().get().id;
            before[0] = capture(map);
        });
        tapStore(closed[0]); assertSelected(closed[0]);
        tapStore(closed[0]); assertSelected(null);
        scenario.onActivity(a -> {
            MallMapView map = a.findViewById(R.id.mall_map);
            assertEquals(Store.Status.CLOSED, map.getMapData().storesById.get(closed[0]).status);
            after[0] = capture(map);
        });
        assertTrue("Unselected map must return to its original pixels", before[0].sameAs(after[0]));
        before[0].recycle(); after[0].recycle();
        pinch(false); tapStore("A-033");
        scenario.onActivity(a -> {
            a.findViewById(R.id.reset_view).performClick();
            assertFalse(((MallMapView) a.findViewById(R.id.mall_map)).getViewport().isAtFit());
        });
        awaitFit(); assertSelected("A-033");
    }

    @Test public void pointerTransitionPansWithoutJumpAndNewGestureCancelsReset() {
        pinch(true);
        assertSelected(null);
        scenario.onActivity(a -> a.findViewById(R.id.reset_view).performClick());
        SystemClock.sleep(50);
        drag(-60, -30);
        double[] settled = new double[3];
        scenario.onActivity(a -> {
            Viewport v = ((MallMapView) a.findViewById(R.id.mall_map)).getViewport();
            settled[0] = v.getScale(); settled[1] = v.getTranslationX(); settled[2] = v.getTranslationY();
        });
        SystemClock.sleep(350);
        scenario.onActivity(a -> {
            Viewport v = ((MallMapView) a.findViewById(R.id.mall_map)).getViewport();
            assertEquals(settled[0], v.getScale(), 1e-6);
            assertEquals(settled[1], v.getTranslationX(), 1e-4);
            assertEquals(settled[2], v.getTranslationY(), 1e-4);
        });
    }

    @Test public void recreationAndRealLandscapeKeepSelectionDataAndValidViewport() {
        pinch(false); tapStore("A-033");
        MallData[] original = new MallData[1]; double[] ratio = new double[1];
        scenario.onActivity(a -> {
            MallMapView map = a.findViewById(R.id.mall_map);
            original[0] = map.getMapData();
            ratio[0] = map.getViewport().getScale() / map.getViewport().getFitScale();
        });
        scenario.recreate();
        assertSelected("A-033");
        scenario.onActivity(a -> {
            MallMapView map = a.findViewById(R.id.mall_map);
            assertSame(original[0], map.getMapData());
            assertEquals(ratio[0], map.getViewport().getScale() / map.getViewport().getFitScale(), 1e-5);
            a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        });
        await(() -> {
            AtomicBoolean landscape = new AtomicBoolean();
            scenario.onActivity(a -> landscape.set(a.getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE
                    && ((MallMapView) a.findViewById(R.id.mall_map)).getWidth()
                    > ((MallMapView) a.findViewById(R.id.mall_map)).getHeight()));
            return landscape.get();
        });
        assertSelected("A-033");
        scenario.onActivity(a -> {
            MallMapView map = a.findViewById(R.id.mall_map);
            assertTrue(map.getHeight() > 0);
            assertEquals(180, map.getMapData().stores.size());
            a.findViewById(R.id.reset_view).performClick();
        });
        awaitFit(); assertSelected("A-033");
        screenshot("phase-2-landscape.png");
    }

    private void pinch(boolean continueOneFinger) {
        float[] focus = new float[2], halfSpan = new float[2]; double[] worldFocus = new double[2];
        scenario.onActivity(a -> {
            MallMapView map = a.findViewById(R.id.mall_map);
            // Keep both fingers inside the View and the focus away from clamp edges.
            focus[0] = map.getWidth() * .55f; focus[1] = map.getHeight() * .5f;
            halfSpan[0] = map.getWidth() * .14f; halfSpan[1] = map.getWidth() * .43f;
            worldFocus[0] = map.getViewport().worldX(focus[0]);
            worldFocus[1] = map.getViewport().worldY(focus[1]);
        });
        long down = SystemClock.uptimeMillis();
        touch(down, MotionEvent.ACTION_DOWN, focus[0] - halfSpan[0], focus[1]);
        touch(down, MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                focus[0] - halfSpan[0], focus[1], focus[0] + halfSpan[0], focus[1]);
        for (int i = 1; i <= 12; i++) {
            float half = halfSpan[0] + (halfSpan[1] - halfSpan[0]) * i / 12;
            touch(down, MotionEvent.ACTION_MOVE, focus[0] - half, focus[1], focus[0] + half, focus[1]);
        }
        scenario.onActivity(a -> {
            Viewport v = ((MallMapView) a.findViewById(R.id.mall_map)).getViewport();
            double ratio = v.getScale() / v.getFitScale();
            // ScaleGestureDetector first consumes platform minimum-span/touch slop.
            // Assert actual zoom, rather than assuming every initial span is applied.
            assertTrue("Pinch must change scale; observed ratio=" + ratio, ratio > 1.2);
            // MotionEvent/detector coordinates use float precision. Measure focal
            // drift in screen pixels; pure Java tests cover the exact inverse math.
            assertEquals(focus[0], v.screenX(worldFocus[0]), .01);
            assertEquals(focus[1], v.screenY(worldFocus[1]), .01);
        });
        touch(down, MotionEvent.ACTION_POINTER_UP | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                focus[0] - halfSpan[1], focus[1], focus[0] + halfSpan[1], focus[1]);
        double[] before = new double[1];
        scenario.onActivity(a -> before[0] = ((MallMapView) a.findViewById(R.id.mall_map)).getViewport().getTranslationX());
        if (continueOneFinger) {
            for (int i = 1; i <= 6; i++) touch(down, MotionEvent.ACTION_MOVE, focus[0] - halfSpan[1] + i * 10, focus[1]);
            scenario.onActivity(a -> {
                double moved = ((MallMapView) a.findViewById(R.id.mall_map)).getViewport().getTranslationX() - before[0];
                assertTrue("Remaining finger should pan, without a focus jump", moved > 5 && moved < 80);
            });
        }
        touch(down, MotionEvent.ACTION_UP, focus[0] - halfSpan[1] + (continueOneFinger ? 60 : 0), focus[1]);
    }

    private void drag(float dx, float dy) {
        float[] start = new float[2];
        scenario.onActivity(a -> {
            MallMapView map = a.findViewById(R.id.mall_map);
            start[0] = map.getWidth() * .55f; start[1] = map.getHeight() * .55f;
        });
        long down = SystemClock.uptimeMillis(); touch(down, MotionEvent.ACTION_DOWN, start);
        for (int i = 1; i <= 10; i++) touch(down, MotionEvent.ACTION_MOVE, start[0] + dx * i / 10, start[1] + dy * i / 10);
        touch(down, MotionEvent.ACTION_UP, start[0] + dx, start[1] + dy);
    }

    private void tapStore(String id) {
        double[] point = new double[2];
        scenario.onActivity(a -> {
            Store store = ((MallMapView) a.findViewById(R.id.mall_map)).getMapData().storesById.get(id);
            point[0] = store.labelX; point[1] = store.labelY;
        });
        tapWorld(point[0], point[1]);
    }

    private void tapPublicWalkway() {
        double[] point = new double[2];
        scenario.onActivity(a -> {
            MallData.Label zone = ((MallMapView) a.findViewById(R.id.mall_map)).getMapData().zones.stream()
                    .filter(z -> "North Arcade".equals(z.text)).findFirst().get();
            point[0] = zone.x; point[1] = zone.y;
        });
        tapWorld(point[0], point[1]);
    }

    private void tapWorld(double x, double y) {
        float[] point = new float[2];
        scenario.onActivity(a -> {
            MallMapView map = a.findViewById(R.id.mall_map);
            point[0] = (float) map.getViewport().screenX(x); point[1] = (float) map.getViewport().screenY(y);
            assertTrue("Target must be visible", point[0] >= 0 && point[0] <= map.getWidth()
                    && point[1] >= 0 && point[1] <= map.getHeight());
        });
        long down = SystemClock.uptimeMillis();
        touch(down, MotionEvent.ACTION_DOWN, point); touch(down, MotionEvent.ACTION_UP, point);
    }

    private void touch(long down, int action, float... xy) {
        int count = xy.length / 2;
        MotionEvent.PointerProperties[] properties = new MotionEvent.PointerProperties[count];
        MotionEvent.PointerCoords[] coordinates = new MotionEvent.PointerCoords[count];
        for (int i = 0; i < count; i++) {
            properties[i] = new MotionEvent.PointerProperties(); properties[i].id = i;
            properties[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
            coordinates[i] = new MotionEvent.PointerCoords(); coordinates[i].x = xy[i * 2];
            coordinates[i].y = xy[i * 2 + 1]; coordinates[i].pressure = 1; coordinates[i].size = 1;
        }
        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, count,
                properties, coordinates, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        scenario.onActivity(a -> ((MallMapView) a.findViewById(R.id.mall_map)).dispatchTouchEvent(event));
        event.recycle(); SystemClock.sleep(16);
    }

    private void assertSelected(String id) {
        scenario.onActivity(a -> assertEquals(id, ((MallMapView) a.findViewById(R.id.mall_map)).getSelectedId()));
    }

    private void awaitFit() {
        await(() -> {
            AtomicBoolean fit = new AtomicBoolean();
            scenario.onActivity(a -> fit.set(((MallMapView) a.findViewById(R.id.mall_map)).getViewport().isAtFit()));
            return fit.get();
        });
    }

    private interface Condition { boolean check(); }
    private void await(Condition condition) {
        long deadline = SystemClock.uptimeMillis() + 8000;
        while (SystemClock.uptimeMillis() < deadline) { if (condition.check()) return; SystemClock.sleep(40); }
        fail("Timed out waiting for map state");
    }

    private Bitmap capture(MallMapView map) {
        Bitmap bitmap = Bitmap.createBitmap(map.getWidth(), map.getHeight(), Bitmap.Config.ARGB_8888);
        map.draw(new Canvas(bitmap)); return bitmap;
    }

    private void screenshot(String name) {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        // Snapshot only the Canvas View; this is not a full display screenshot.
        Bitmap[] result = new Bitmap[1];
        scenario.onActivity(a -> result[0] = capture(a.findViewById(R.id.mall_map)));
        Bitmap bitmap = result[0];
        assertNotNull(bitmap);
        File directory = InstrumentationRegistry.getInstrumentation().getTargetContext().getExternalFilesDir(null);
        try (FileOutputStream output = new FileOutputStream(new File(directory, name))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output));
        } catch (Exception error) { throw new AssertionError(error); }
        finally { bitmap.recycle(); }
    }
}
