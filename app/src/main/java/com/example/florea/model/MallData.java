package com.example.florea.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Read-only scene shared by state and renderer, loaded once from local JSON. */
public final class MallData {
    public final MapShape outline;
    public final List<MapShape> walkways, gardens;
    public final List<Store> stores;
    public final Map<String, Category> categories;
    public final Map<String, Store> storesById;
    public final List<Label> zones;
    public final List<Facility> facilities;
    public final List<Decoration> decorations;

    public MallData(MapShape outline, List<MapShape> walkways, List<MapShape> gardens,
                    List<Store> stores, Map<String, Category> categories, List<Label> zones,
                    List<Facility> facilities, List<Decoration> decorations) {
        this.outline = outline; this.walkways = immutable(walkways); this.gardens = immutable(gardens);
        ArrayList<Store> sorted = new ArrayList<>(stores);
        sorted.sort(Comparator.comparing(store -> store.id));
        this.stores = immutable(sorted);
        LinkedHashMap<String, Store> index = new LinkedHashMap<>();
        for (Store store : sorted) {
            if (index.put(store.id, store) != null) throw new IllegalArgumentException("Duplicate store " + store.id);
            if (!categories.containsKey(store.categoryId)) throw new IllegalArgumentException("Unknown category");
        }
        storesById = Collections.unmodifiableMap(index);
        this.categories = Collections.unmodifiableMap(new LinkedHashMap<>(categories));
        this.zones = immutable(zones); this.facilities = immutable(facilities);
        this.decorations = immutable(decorations);
    }

    private static <T> List<T> immutable(List<T> source) {
        return Collections.unmodifiableList(new ArrayList<>(source));
    }

    public static final class Category {
        public final String id, name, color;
        public Category(String id, String name, String color) { this.id = id; this.name = name; this.color = color; }
    }

    public static final class Label {
        public final String text;
        public final double x, y;
        public Label(String text, double x, double y) { this.text = text; this.x = x; this.y = y; }
    }

    public static final class Facility {
        public final String type, name;
        public final double x, y;
        public Facility(String type, String name, double x, double y) {
            this.type = type; this.name = name; this.x = x; this.y = y;
        }
    }

    public static final class Decoration {
        public final String type;
        public final double x, y, radius;
        public final MapShape geometry;
        public Decoration(String type, double x, double y, double radius, MapShape geometry) {
            this.type = type; this.x = x; this.y = y; this.radius = radius; this.geometry = geometry;
        }
    }
}
