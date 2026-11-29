package com.example.florea.map;

import com.example.florea.model.Store;
import java.util.List;
import java.util.Set;

public final class HitTester {
    private HitTester() { }

    /** MallData sorts IDs; the first ID wins an exact shared border deterministically. */
    public static Store find(List<Store> stores, double worldX, double worldY) {
        return find(stores, null, worldX, worldY);
    }

    public static Store find(List<Store> stores, Set<String> matchingIds, double worldX, double worldY) {
        for (Store store : stores) {
            if ((matchingIds == null || matchingIds.contains(store.id)) && store.geometry.contains(worldX, worldY)) return store;
        }
        return null;
    }
}
