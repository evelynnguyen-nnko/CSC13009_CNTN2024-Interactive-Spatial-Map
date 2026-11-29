package com.example.florea;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.ImageView;
import android.graphics.drawable.BitmapDrawable;
import com.example.florea.data.BrandAssets;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.florea.map.MallMapView;
import com.example.florea.map.HitTester;
import com.example.florea.map.Viewport;
import com.example.florea.model.MallData;
import com.example.florea.model.Store;
import com.example.florea.state.MapState;
import com.example.florea.state.MapViewModel;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.Assert.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.pressImeActionButton;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.assertion.ViewAssertions.matches;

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
                View panel = a.findViewById(R.id.bottom_sheet);
                ready.set(map.getMapData() != null && map.getViewport().isReady() && map.getHeight() > 0
                        && mapBoundsReady(a) && panel.getHeight() == panel.getLayoutParams().height
                        && sheetState(a) == BottomSheetBehavior.STATE_COLLAPSED);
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

    @Test public void zoomLevelsShowLogoThenCategoryBadgeThenDotWithoutCrashing() {
        double[] levels = {1, 2, 3.5, 6};
        for (int i = 0; i < levels.length; i++) {
            double zoom = levels[i];
            scenario.onActivity(a -> {
                Viewport v = map(a).getViewport();
                double cx = 1450, cy = 700;
                double scale = v.getFitScale() * zoom;
                assertTrue(v.setTransform(scale, map(a).getWidth() / 2.0 - cx * scale, map(a).getHeight() / 2.0 - cy * scale)
                        || zoom == 1);
                map(a).invalidate();
            });
            screenshot("phase-6-zoom-" + i + ".png");
        }
        scenario.onActivity(a -> assertTrue(map(a).getViewport().getScale() / map(a).getViewport().getFitScale() > 5));
    }

    @Test public void landscapeDefaultPanelSitsAtTopRightWithIconOnlyToolbar() {
        scenario.onActivity(a -> a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
        await(() -> {
            AtomicBoolean ready = new AtomicBoolean();
            scenario.onActivity(a -> ready.set(a.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE
                    && mapBoundsReady(a) && map(a).getHeight() > 0));
            return ready.get();
        });
        scenario.onActivity(a -> {
            View panel = a.findViewById(R.id.bottom_sheet), body = a.findViewById(R.id.map_body);
            assertTrue("Panel must start at the top of the map column", panel.getTop() <= 1);
            assertEquals("Panel fills the column height", body.getHeight(), panel.getHeight());
            assertEquals(View.GONE, a.findViewById(R.id.expand_sheet).getVisibility());
            assertTrue(a.findViewById(R.id.legend_button) instanceof android.widget.ImageButton);
            assertTrue(a.findViewById(R.id.reset_view) instanceof android.widget.ImageButton);
        });
        uiScreenshot("phase-6-landscape-default.png");
    }

    @Test public void unavailableAndClosedStoresCanBeSelectedAndDeselectedWithoutChangingStatus() {
        String[] ids = {"A-002", "A-003"};
        Store.Status[] expected = {Store.Status.UNAVAILABLE, Store.Status.CLOSED};
        for (int i = 0; i < ids.length; i++) {
            tapStore(ids[i]); assertSelected(ids[i]);
            scenario.onActivity(a -> assertNotNull(ui(a).selectedId));
            tapStore(ids[i]); assertSelected(null);
            int index = i;
            scenario.onActivity(a -> assertEquals(expected[index], map(a).getMapData().storesById.get(ids[index]).status));
        }
    }

    @Test public void repeatedPanPinchTapFilterResetCyclesStayConsistent() {
        for (int cycle = 0; cycle < 4; cycle++) {
            pinch(false); drag(-60, -30);
            tapStore("A-033");
            category("FOOD_BEVERAGE");
            clickView(R.id.clear_filters);
            drag(60, 30);
            clickView(R.id.reset_view); awaitFit();
            scenario.onActivity(a -> {
                assertEquals(180, map(a).getMapData().stores.size());
                assertEquals(180, ui(a).results.size());
                assertEquals(ui(a).selectedId, map(a).getSelectedId());
                assertTrue(map(a).getViewport().isAtFit());
            });
        }
        scenario.onActivity(a -> assertTrue(ui(a).favoriteIds.isEmpty()));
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

    @Test public void searchFilterEmptyAndClearStaySynchronizedWithCanvasAndSavedIds() {
        tapStore("A-033"); clickView(R.id.favorite_button);
        query("MUJI"); assertSelected(null);
        scenario.onActivity(a -> {
            MapState.Snapshot ui = ui(a);
            assertEquals(1, ui.results.size()); assertEquals("E-001", ui.results.get(0).id);
            assertEquals(1, map(a).getMatchingIds().size()); assertTrue(map(a).getFavoriteIds().contains("A-033"));
        });
        tapStore("A-033"); assertSelected(null); // filtered footprint cannot be selected
        query("zz_no_store_123"); clickView(R.id.expand_sheet); awaitExpanded();
        assertFirstRowText(R.id.empty_title, "No stores found");
        uiScreenshot("phase-3-empty.png");
        clickFirstRow(R.id.empty_action); awaitCollapsed();
        scenario.onActivity(a -> {
            assertEquals(180, map(a).getMatchingIds().size()); assertEquals(1, ui(a).favoriteIds.size());
            assertEquals("", ((EditText) a.findViewById(R.id.search_input)).getText().toString());
        });
        tapStore("A-033"); category("FOOD_BEVERAGE"); assertSelected(null);
        scenario.onActivity(a -> assertEquals(42, ui(a).results.size()));
        clickView(R.id.clear_filters);
        scenario.onActivity(a -> { assertEquals(180, ui(a).results.size()); assertEquals(1, ui(a).favoriteIds.size()); });
    }

    @Test public void favoriteSavedLocateAndRemoveSynchronizeInBothDirections() {
        tapStore("A-033"); clickView(R.id.favorite_button);
        scenario.onActivity(a -> {
            assertEquals("1", ((TextView) a.findViewById(R.id.saved_button)).getText().toString());
            assertTrue(map(a).getFavoriteIds().contains("A-033"));
        });
        clickView(R.id.expand_sheet); awaitExpanded(); uiScreenshot("phase-3-details.png");
        clickView(R.id.saved_button); awaitExpanded();
        assertFirstRowText(R.id.row_name, "Tommy Hilfiger"); uiScreenshot("phase-3-saved.png");
        clickFirstRow(R.id.row_locate); awaitLocated("A-033");
        clickView(R.id.saved_button); awaitExpanded(); clickFirstRow(R.id.row_remove);
        scenario.onActivity(a -> {
            assertTrue(ui(a).favoriteIds.isEmpty()); assertTrue(map(a).getFavoriteIds().isEmpty());
            assertEquals("A-033", ui(a).selectedId); assertEquals("A-033", map(a).getSelectedId());
            assertEquals(MapState.SheetMode.SAVED, ui(a).mode);
            assertEquals("0", ((TextView) a.findViewById(R.id.saved_button)).getText().toString());
        });
        assertFirstRowText(R.id.empty_title, "Your favorite places will appear here");
    }

    @Test public void locatingSavedOutsideFilterClearsConditionsAndResetPreservesNewState() {
        tapStore("E-001"); clickView(R.id.favorite_button); category("FASHION_SPORTS");
        assertSelected(null); clickView(R.id.saved_button); awaitExpanded();
        assertFirstRowText(R.id.row_name, "MUJI"); clickFirstRow(R.id.row_locate); awaitLocated("E-001");
        scenario.onActivity(a -> { assertFalse(ui(a).filtered); assertEquals(1, ui(a).favoriteIds.size()); });
        category("HOME_LIFESTYLE"); query("MUJI"); assertSelected("E-001");
        pinch(false); clickView(R.id.reset_view); awaitFit();
        scenario.onActivity(a -> {
            assertEquals("MUJI", ui(a).query); assertEquals("HOME_LIFESTYLE", ui(a).categoryId);
            assertEquals(1, ui(a).favoriteIds.size()); assertEquals("E-001", ui(a).selectedId);
            assertEquals(1, ui(a).results.size()); assertTrue(map(a).getViewport().isAtFit());
        });
    }

    @Test public void recreationAndLandscapeRetainFilterFavoritesSelectionAndExpandedSavedSheet() {
        query("mu"); category("HOME_LIFESTYLE"); tapStore("E-001"); clickView(R.id.favorite_button);
        clickView(R.id.saved_button); awaitExpanded();
        MallData[] original = new MallData[1];
        scenario.onActivity(a -> original[0] = map(a).getMapData());
        scenario.recreate(); awaitExpanded();
        scenario.onActivity(a -> a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
        await(() -> {
            AtomicBoolean ready = new AtomicBoolean();
            scenario.onActivity(a -> ready.set(a.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE
                    && sheetState(a) == BottomSheetBehavior.STATE_EXPANDED && map(a).getHeight() > 0));
            return ready.get();
        });
        scenario.onActivity(a -> {
            MapState.Snapshot ui = ui(a);
            assertSame(original[0], map(a).getMapData()); assertEquals("mu", ui.query);
            assertEquals("HOME_LIFESTYLE", ui.categoryId); assertEquals("E-001", ui.selectedId);
            assertEquals(1, ui.favoriteIds.size()); assertEquals(1, ui.savedStores.size());
            assertEquals(MapState.SheetMode.SAVED, ui.mode); assertTrue(ui.expanded);
            assertTrue("Landscape map must stay left of the side sheet", mapBoundsReady(a));
            assertEquals("mu", ((EditText) a.findViewById(R.id.search_input)).getText().toString());
        });
        uiScreenshot("phase-3-landscape.png");
    }

    @Test public void keyboardSearchResultsLocateAndLegendWorkThroughNativeControls() {
        onView(withId(R.id.search_input)).perform(click(), replaceText("MUJI"));
        scenario.onActivity(a -> { assertEquals(1, ui(a).results.size()); assertTrue(map(a).getHeight() > 0); });
        onView(withId(R.id.search_input)).perform(pressImeActionButton()); awaitExpanded();
        assertFirstRowText(R.id.row_name, "MUJI"); clickFirstRow(R.id.row_locate); awaitLocated("E-001");
        onView(withId(R.id.legend_button)).perform(click());
        onView(withText(R.string.legend_title)).check(matches(isDisplayed()));
        onView(withText("Fashion & Sports")).check(matches(isDisplayed()));
        onView(withText(R.string.done)).perform(click());
        assertSelected("E-001");
        scenario.onActivity(a -> assertEquals("MUJI", ui(a).query));
    }

    @Test public void localLogosShareOneCacheAcrossDetailsResultsSavedAndRecreationWithNameFallback() {
        BrandAssets[] original = new BrandAssets[1];
        scenario.onActivity(a -> {
            BrandAssets cache = new ViewModelProvider(a).get(MapViewModel.class).getBrandAssets(); original[0] = cache;
            assertTrue(cache.size() >= 100); assertEquals(cache.size(), cache.getDecodedImages());
            assertTrue("Bounded local bitmap memory", cache.getAllocationBytes() <= 12 * 1024 * 1024);
            assertNotNull(cache.get("E-001")); assertNull(cache.get("not-a-store"));
        });
        tapStore("E-001"); clickView(R.id.favorite_button);
        scenario.onActivity(a -> assertSame(original[0].get("E-001"),
                ((BitmapDrawable) ((ImageView) a.findViewById(R.id.sheet_logo)).getDrawable()).getBitmap()));
        clickView(R.id.expand_sheet); awaitExpanded(); awaitFirstRow();
        assertFirstRowLogo(R.id.detail_logo, original[0].get("E-001")); uiScreenshot("phase-4-details.png");
        clickView(R.id.saved_button); awaitExpanded(); assertFirstRowLogo(R.id.row_logo, original[0].get("E-001"));
        uiScreenshot("phase-4-saved.png");
        query("MUJI"); clickView(R.id.expand_sheet); awaitExpanded();
        assertFirstRowLogo(R.id.row_logo, original[0].get("E-001")); uiScreenshot("phase-4-results.png");
        scenario.recreate(); awaitExpanded();
        scenario.onActivity(a -> assertSame(original[0], new ViewModelProvider(a).get(MapViewModel.class).getBrandAssets()));
        clickFirstRow(R.id.row_locate); awaitLocated("E-001"); uiScreenshot("phase-4-logo-canvas.png");
        query("Olive Atelier"); clickView(R.id.expand_sheet); awaitExpanded(); awaitFirstRow();
        assertFirstRowText(R.id.row_name, "Olive Atelier");
        scenario.onActivity(a -> {
            RecyclerView.ViewHolder holder = ((RecyclerView) a.findViewById(R.id.sheet_list)).findViewHolderForAdapterPosition(0);
            assertEquals(View.GONE, holder.itemView.findViewById(R.id.row_logo).getVisibility());
        });
        uiScreenshot("phase-4-name-fallback.png");
        android.util.Log.i("FloreaAssetTest", "logos=" + original[0].size() + " decoded=" + original[0].getDecodedImages()
                + " bitmapBytes=" + original[0].getAllocationBytes());
    }

    @Test public void mouseHoverHighlightsCorrectShapeAfterZoomAndDoesNotChangeSelectionOrBypassFilter() {
        Bitmap[] before = new Bitmap[1], during = new Bitmap[1], restored = new Bitmap[1];
        scenario.onActivity(a -> before[0] = capture(map(a)));
        hoverStore("A-033", MotionEvent.ACTION_HOVER_MOVE);
        scenario.onActivity(a -> {
            assertEquals("A-033", map(a).getHoveredId()); assertNull(ui(a).selectedId); during[0] = capture(map(a));
        });
        assertFalse(before[0].sameAs(during[0]));
        hoverStore("A-033", MotionEvent.ACTION_HOVER_EXIT);
        scenario.onActivity(a -> { assertNull(map(a).getHoveredId()); restored[0] = capture(map(a)); });
        assertTrue(before[0].sameAs(restored[0]));
        before[0].recycle(); during[0].recycle(); restored[0].recycle();
        pinch(false); hoverStore("A-033", MotionEvent.ACTION_HOVER_MOVE);
        scenario.onActivity(a -> { assertEquals("A-033", map(a).getHoveredId()); assertNull(ui(a).selectedId); });
        tapStore("A-033"); assertSelected("A-033"); uiScreenshot("phase-4-selected.png");
        category("FOOD_BEVERAGE"); hoverStore("A-033", MotionEvent.ACTION_HOVER_MOVE);
        scenario.onActivity(a -> { assertNull(map(a).getHoveredId()); assertNull(ui(a).selectedId); });
    }

    private void assertFirstRowLogo(int id, Bitmap expected) {
        awaitFirstRow();
        scenario.onActivity(a -> {
            RecyclerView.ViewHolder holder = ((RecyclerView) a.findViewById(R.id.sheet_list)).findViewHolderForAdapterPosition(0);
            ImageView logo = holder.itemView.findViewById(id); assertTrue(logo.isShown());
            assertSame(expected, ((BitmapDrawable) logo.getDrawable()).getBitmap());
        });
    }

    private void hoverStore(String id, int action) {
        scenario.onActivity(a -> {
            Store store = map(a).getMapData().storesById.get(id);
            MotionEvent event = MotionEvent.obtain(SystemClock.uptimeMillis(), SystemClock.uptimeMillis(), action,
                    (float) map(a).getViewport().screenX(store.labelX), (float) map(a).getViewport().screenY(store.labelY), 0);
            event.setSource(InputDevice.SOURCE_MOUSE);
            map(a).dispatchGenericMotionEvent(event); event.recycle();
        });
    }

    private MallMapView map(MainActivity a) { return a.findViewById(R.id.mall_map); }
    private boolean mapBoundsReady(MainActivity a) {
        View panel = a.findViewById(R.id.bottom_sheet), body = a.findViewById(R.id.map_body);
        return a.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE
                ? map(a).getHeight() == body.getHeight() && map(a).getWidth() > 0 && map(a).getRight() <= panel.getLeft()
                : map(a).getHeight() == panel.getTop() && map(a).getWidth() == body.getWidth();
    }
    private MapState.Snapshot ui(MainActivity a) { return new ViewModelProvider(a).get(MapViewModel.class).getUi().getValue(); }
    private int sheetState(MainActivity a) { return BottomSheetBehavior.from(a.findViewById(R.id.bottom_sheet)).getState(); }
    private void clickView(int id) {
        scenario.onActivity(a -> {
            View view = a.findViewById(id); assertTrue("Control must be visible", view.isShown()); assertTrue(view.performClick());
        });
    }
    private void query(String value) { scenario.onActivity(a -> ((EditText) a.findViewById(R.id.search_input)).setText(value)); }
    private void category(String id) {
        scenario.onActivity(a -> {
            ChipGroup group = a.findViewById(R.id.category_chips);
            for (int i = 0; i < group.getChildCount(); i++) {
                Chip chip = (Chip) group.getChildAt(i);
                if (java.util.Objects.equals(chip.getTag(), id)) {
                    chip.requestRectangleOnScreen(new android.graphics.Rect(0, 0, chip.getWidth(), chip.getHeight()), true);
                    assertTrue(chip.performClick()); return;
                }
            }
            fail("Missing category " + id);
        });
    }
    private void awaitExpanded() { awaitSheetState(BottomSheetBehavior.STATE_EXPANDED); }
    private void awaitCollapsed() { awaitSheetState(BottomSheetBehavior.STATE_COLLAPSED); }
    private void awaitSheetState(int expected) {
        await(() -> {
            AtomicBoolean ready = new AtomicBoolean();
            scenario.onActivity(a -> ready.set(sheetState(a) == expected && mapBoundsReady(a)));
            return ready.get();
        });
    }
    private void clickFirstRow(int id) {
        awaitFirstRow();
        scenario.onActivity(a -> {
            RecyclerView.ViewHolder holder = ((RecyclerView) a.findViewById(R.id.sheet_list)).findViewHolderForAdapterPosition(0);
            View action = holder.itemView.findViewById(id); assertTrue(action.isShown()); assertTrue(action.performClick());
        });
    }
    private void assertFirstRowText(int id, String expected) {
        awaitFirstRow();
        scenario.onActivity(a -> {
            RecyclerView.ViewHolder holder = ((RecyclerView) a.findViewById(R.id.sheet_list)).findViewHolderForAdapterPosition(0);
            assertEquals(expected, ((TextView) holder.itemView.findViewById(id)).getText().toString());
        });
    }
    private void awaitFirstRow() {
        await(() -> {
            AtomicBoolean ready = new AtomicBoolean();
            scenario.onActivity(a -> ready.set(((RecyclerView) a.findViewById(R.id.sheet_list)).findViewHolderForAdapterPosition(0) != null));
            return ready.get();
        });
    }
    private void awaitLocated(String id) {
        awaitCollapsed();
        await(() -> {
            AtomicBoolean ready = new AtomicBoolean();
            scenario.onActivity(a -> ready.set(id.equals(ui(a).selectedId) && ui(a).locateTargetId == null));
            return ready.get();
        });
        SystemClock.sleep(350);
        scenario.onActivity(a -> {
            Store store = map(a).getMapData().storesById.get(id); Viewport v = map(a).getViewport();
            assertTrue(v.getScale() > v.getFitScale());
            assertTrue(v.screenX(store.labelX) >= 0 && v.screenX(store.labelX) <= map(a).getWidth());
            assertTrue(v.screenY(store.labelY) >= 0 && v.screenY(store.labelY) <= map(a).getHeight());
        });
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

    private void uiScreenshot(String name) {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        Bitmap[] result = new Bitmap[1];
        scenario.onActivity(a -> {
            View decor = a.getWindow().getDecorView();
            result[0] = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
            decor.draw(new Canvas(result[0]));
        });
        File directory = InstrumentationRegistry.getInstrumentation().getTargetContext().getExternalFilesDir(null);
        try (FileOutputStream output = new FileOutputStream(new File(directory, name))) {
            assertTrue(result[0].compress(Bitmap.CompressFormat.PNG, 100, output));
        } catch (Exception error) { throw new AssertionError(error); }
        finally { result[0].recycle(); }
    }
}
