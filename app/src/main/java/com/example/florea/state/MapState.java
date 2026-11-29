package com.example.florea.state;

import com.example.florea.model.MallData;
import com.example.florea.model.Store;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/** Pure Java actions shared by Canvas, filters and the one Bottom Sheet. */
public final class MapState {
    public enum SheetMode { DEFAULT, DETAILS, SAVED, RESULTS }
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private final MallData data;
    private final Map<String, String> searchIndex = new HashMap<>();
    private final LinkedHashSet<String> favorites = new LinkedHashSet<>();
    private String query = "", categoryId, selectedId, locateTargetId;
    private Set<String> matchingIds;
    private List<Store> results;
    private SheetMode mode = SheetMode.DEFAULT;
    private boolean expanded;

    public MapState(MallData data) {
        this.data = data;
        for (Store s : data.stores) searchIndex.put(s.id, normalize(s.name + " " + s.id));
        rebuildMatches();
    }

    public void tapStore(String id) {
        if (id != null && !matchingIds.contains(id)) return;
        selectedId = Objects.equals(id, selectedId) ? null : id;
        mode = selectedId == null ? (isFiltered() ? SheetMode.RESULTS : SheetMode.DEFAULT) : SheetMode.DETAILS;
        expanded = false; locateTargetId = null;
    }

    public boolean setQuery(String value) {
        value = value == null ? "" : value;
        if (query.equals(value)) return false;
        query = value; filtersChanged(false); return true;
    }

    public boolean setCategory(String id) {
        if (id != null && !data.categories.containsKey(id)) return false;
        if (Objects.equals(categoryId, id)) return false;
        categoryId = id; filtersChanged(false); return true;
    }

    public boolean clearFilters() {
        if (query.isEmpty() && categoryId == null) return false;
        query = ""; categoryId = null; filtersChanged(true); return true;
    }

    private void filtersChanged(boolean keepSaved) {
        rebuildMatches();
        if (selectedId != null && !matchingIds.contains(selectedId)) selectedId = null;
        locateTargetId = null;
        if (keepSaved && mode == SheetMode.SAVED) return;
        mode = isFiltered() ? SheetMode.RESULTS : selectedId == null ? SheetMode.DEFAULT : SheetMode.DETAILS;
        expanded = false;
    }

    public void toggleFavorite(String id) {
        if (!data.storesById.containsKey(id)) return;
        if (!favorites.remove(id)) favorites.add(id);
        // Operating state, selection and filters are independent of saved IDs.
    }

    public void showSaved() { mode = SheetMode.SAVED; expanded = true; locateTargetId = null; }

    public void closeSheet() {
        if (mode == SheetMode.DETAILS) selectedId = null;
        mode = selectedId != null ? SheetMode.DETAILS : isFiltered() ? SheetMode.RESULTS : SheetMode.DEFAULT;
        expanded = false; locateTargetId = null;
    }

    public boolean setExpanded(boolean value) {
        if (expanded == value) return false;
        expanded = value; return true;
    }

    /** Returns whether the caller should notify that incompatible filters were cleared. */
    public boolean locateStore(String id) {
        if (!data.storesById.containsKey(id)) return false;
        boolean cleared = !matchingIds.contains(id);
        if (cleared) { query = ""; categoryId = null; rebuildMatches(); }
        selectedId = id; locateTargetId = id; mode = SheetMode.DETAILS; expanded = false;
        return cleared;
    }

    public boolean consumeLocate(String id) {
        if (!Objects.equals(locateTargetId, id)) return false;
        locateTargetId = null; return true;
    }

    public boolean cancelLocate() {
        if (locateTargetId == null) return false;
        locateTargetId = null; return true;
    }

    private boolean isFiltered() { return !query.trim().isEmpty() || categoryId != null; }

    private void rebuildMatches() {
        String needle = normalize(query.trim());
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        ArrayList<Store> stores = new ArrayList<>();
        for (Store s : data.stores) {
            if ((categoryId == null || categoryId.equals(s.categoryId)) && searchIndex.get(s.id).contains(needle)) {
                ids.add(s.id); stores.add(s);
            }
        }
        matchingIds = Collections.unmodifiableSet(ids);
        results = Collections.unmodifiableList(stores);
    }

    private static String normalize(String value) {
        return MARKS.matcher(Normalizer.normalize(value, Normalizer.Form.NFD)).replaceAll("")
                .toLowerCase(Locale.ROOT).replace('đ', 'd');
    }

    public Snapshot snapshot() {
        ArrayList<Store> saved = new ArrayList<>();
        for (Store store : data.stores) if (favorites.contains(store.id)) saved.add(store);
        return new Snapshot(query, categoryId, selectedId, locateTargetId, mode, expanded, isFiltered(),
                Collections.unmodifiableSet(new LinkedHashSet<>(favorites)), matchingIds, results,
                Collections.unmodifiableList(saved));
    }

    public static final class Snapshot {
        public final String query, categoryId, selectedId, locateTargetId;
        public final SheetMode mode;
        public final boolean expanded, filtered;
        public final Set<String> favoriteIds, matchingIds;
        public final List<Store> results, savedStores;
        private Snapshot(String query, String categoryId, String selectedId, String locateTargetId,
                         SheetMode mode, boolean expanded, boolean filtered, Set<String> favorites,
                         Set<String> matching, List<Store> results, List<Store> saved) {
            this.query = query; this.categoryId = categoryId; this.selectedId = selectedId;
            this.locateTargetId = locateTargetId; this.mode = mode; this.expanded = expanded;
            this.filtered = filtered; this.favoriteIds = favorites; this.matchingIds = matching;
            this.results = results; this.savedStores = saved;
        }
    }
}
