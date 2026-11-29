package com.example.florea.model;

public final class Store {
    public enum Status { OPEN, CLOSED, UNAVAILABLE }

    public final String id, name, categoryId, zoneId, kind, openingHours, description;
    public final Status status;
    public final MapShape geometry;
    public final double labelX, labelY, labelRadius;

    public Store(String id, String name, String categoryId, String zoneId, String kind,
                 String openingHours, String description, Status status, MapShape geometry,
                 double labelX, double labelY, double labelRadius) {
        this.id = id; this.name = name; this.categoryId = categoryId; this.zoneId = zoneId;
        this.kind = kind; this.openingHours = openingHours; this.description = description;
        this.status = status; this.geometry = geometry;
        this.labelX = labelX; this.labelY = labelY; this.labelRadius = labelRadius;
    }

    public boolean isAnchor() { return "ANCHOR".equals(kind); }
}
