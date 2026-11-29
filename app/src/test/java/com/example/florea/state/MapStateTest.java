package com.example.florea.state;

import com.example.florea.model.MallData;
import com.example.florea.model.MapShape;
import com.example.florea.model.Store;
import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import static org.junit.Assert.*;

public class MapStateTest {
    private MallData data() {
        LinkedHashMap<String, MallData.Category> categories = new LinkedHashMap<>();
        for (String id : Arrays.asList("HOME", "FOOD", "FASHION"))
            categories.put(id, new MallData.Category(id, id, "#BFCEB0"));
        return new MallData(MapShape.rectangle(0, 0, 300, 100), Collections.emptyList(), Collections.emptyList(),
                Arrays.asList(store("E-001", "MUJI", "HOME", Store.Status.OPEN, 0),
                        store("F-001", "Phúc Long", "FOOD", Store.Status.CLOSED, 100),
                        store("A-001", "Nike", "FASHION", Store.Status.UNAVAILABLE, 200)),
                categories, Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
    }
    private Store store(String id, String name, String category, Store.Status status, double x) {
        return new Store(id, name, category, "A", "SHOP", "10:00–22:00", "Mock store", status,
                MapShape.rectangle(x, 0, 100, 100), x + 50, 50, 50);
    }

    @Test public void searchMatchesCaseInsensitiveIdNameAndAccentsWithTrimmedInput() {
        MapState state = new MapState(data());
        state.setQuery("  phuc long  ");
        assertEquals("F-001", state.snapshot().results.get(0).id);
        state.setQuery("e-001"); assertTrue("Unit codes are no longer shown or searchable", state.snapshot().results.isEmpty());
        state.setQuery("mUjI"); assertEquals(1, state.snapshot().results.size());
    }

    @Test public void categoryAndQueryCombineAndClearRestoresAll() {
        MapState state = new MapState(data());
        state.setQuery("MUJI"); state.setCategory("FOOD");
        assertTrue(state.snapshot().results.isEmpty()); assertTrue(state.snapshot().filtered);
        state.clearFilters();
        assertEquals(3, state.snapshot().results.size()); assertFalse(state.snapshot().filtered);
        assertEquals(MapState.SheetMode.DEFAULT, state.snapshot().mode);
    }

    @Test public void filteringClearsExcludedSelectionAndKeepsFavoritesAndOperatingState() {
        MallData data = data(); MapState state = new MapState(data);
        state.tapStore("F-001"); state.toggleFavorite("F-001"); state.setCategory("HOME");
        assertNull(state.snapshot().selectedId); assertTrue(state.snapshot().favoriteIds.contains("F-001"));
        assertEquals(Store.Status.CLOSED, data.storesById.get("F-001").status);
        assertEquals(MapState.SheetMode.RESULTS, state.snapshot().mode);
    }

    @Test public void excludedOrUnknownStoresCannotBeSelectedUntilFiltersAreCleared() {
        MapState state = new MapState(data()); state.setCategory("HOME");
        state.tapStore("A-001"); assertNull(state.snapshot().selectedId);
        state.tapStore("missing"); assertNull(state.snapshot().selectedId);
        state.clearFilters(); state.tapStore("A-001"); assertEquals("A-001", state.snapshot().selectedId);
        state.tapStore("A-001"); assertNull(state.snapshot().selectedId);
    }

    @Test public void savedListIgnoresFiltersAndRemovingCurrentFavoriteKeepsSelection() {
        MapState state = new MapState(data());
        state.tapStore("E-001"); state.toggleFavorite("E-001"); state.setCategory("HOME"); state.showSaved();
        assertEquals(1, state.snapshot().savedStores.size()); assertTrue(state.snapshot().expanded);
        state.toggleFavorite("E-001");
        assertTrue(state.snapshot().savedStores.isEmpty()); assertEquals("E-001", state.snapshot().selectedId);
        assertEquals(MapState.SheetMode.SAVED, state.snapshot().mode);
        state.toggleFavorite("F-001");
        assertEquals("F-001", state.snapshot().savedStores.get(0).id);
    }

    @Test public void locatingExcludedSavedStoreClearsFiltersAndQueuesCameraWithoutDroppingFavorites() {
        MapState state = new MapState(data()); state.toggleFavorite("E-001");
        state.setQuery("nike"); state.setCategory("FASHION"); state.showSaved();
        assertTrue(state.locateStore("E-001"));
        MapState.Snapshot result = state.snapshot();
        assertEquals("E-001", result.selectedId); assertEquals("E-001", result.locateTargetId);
        assertFalse(result.filtered); assertEquals(3, result.results.size());
        assertEquals(1, result.favoriteIds.size()); assertFalse(result.expanded);
        assertEquals(MapState.SheetMode.DETAILS, result.mode);
        assertFalse(state.consumeLocate("A-001")); assertTrue(state.consumeLocate("E-001"));
        assertNull(state.snapshot().locateTargetId); assertEquals("E-001", state.snapshot().selectedId);
    }

    @Test public void compatibleSearchResultKeepsConditionsAndDismissRestoresResults() {
        MapState state = new MapState(data()); state.setQuery("MUJI"); state.setCategory("HOME");
        assertFalse(state.locateStore("E-001")); assertEquals("MUJI", state.snapshot().query);
        assertEquals("HOME", state.snapshot().categoryId);
        state.setExpanded(true); state.closeSheet();
        assertNull(state.snapshot().selectedId); assertEquals(MapState.SheetMode.RESULTS, state.snapshot().mode);
        assertFalse(state.snapshot().expanded); assertEquals(1, state.snapshot().results.size());
    }

    @Test public void resetCancelsQueuedLocateWithoutChangingUserState() {
        MapState state = new MapState(data()); state.setQuery("MUJI"); state.setCategory("HOME");
        state.toggleFavorite("E-001"); state.locateStore("E-001");
        assertTrue(state.cancelLocate()); assertFalse(state.cancelLocate());
        MapState.Snapshot result = state.snapshot();
        assertNull(result.locateTargetId); assertEquals("E-001", result.selectedId);
        assertEquals("MUJI", result.query); assertEquals("HOME", result.categoryId);
        assertTrue(result.favoriteIds.contains("E-001"));
    }
}
