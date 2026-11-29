package com.example.florea.map;

import com.example.florea.model.Store;
import java.util.List;

public final class HitTester {
    private HitTester() { }

    /** MallData sorts IDs; the first ID wins an exact shared border deterministically. */
    public static Store find(List<Store> stores, double worldX, double worldY) {
        for (Store store : stores) {
            if (store.geometry.contains(worldX, worldY)) return store;
        }
        return null;
    }
}
