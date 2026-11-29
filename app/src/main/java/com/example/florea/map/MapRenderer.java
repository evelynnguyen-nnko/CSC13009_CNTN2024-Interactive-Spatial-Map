package com.example.florea.map;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.TypedValue;
import com.example.florea.R;
import com.example.florea.model.MallData;
import com.example.florea.model.MapShape;
import com.example.florea.model.Store;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Cached graphics only: no JSON, Path construction, fonts or text layouts in draw(). */
final class MapRenderer {
    private final MallData data;
    private final Path outline, publicSpace = new Path();
    private final Path heart = new Path();
    private final List<Path> gardens = new ArrayList<>();
    private final List<DrawStore> stores = new ArrayList<>();
    private final Map<String, DrawStore> byId = new HashMap<>();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF scratch = new RectF();
    private final Paint.FontMetrics metrics = new Paint.FontMetrics();
    private final int paper, forest, boundary, walkway, gardenColor;
    private final float density, nameText, idText, anchorText, zoneText;
    private final List<String> zoneNames = new ArrayList<>();
    private final List<String> compactZoneNames = new ArrayList<>();
    private final List<String> facilitySymbols = new ArrayList<>();

    MapRenderer(Context context, MallData data) {
        this.data = data;
        density = context.getResources().getDisplayMetrics().density;
        nameText = sp(context, 10.5f); idText = sp(context, 9); anchorText = sp(context, 13);
        zoneText = sp(context, 9);
        paper = context.getColor(R.color.ivory_paper); forest = context.getColor(R.color.forest_green);
        boundary = context.getColor(R.color.map_boundary); walkway = context.getColor(R.color.map_walkway);
        gardenColor = context.getColor(R.color.soft_botanical);
        outline = path(data.outline);
        for (MapShape geometry : data.walkways) publicSpace.addPath(path(geometry));
        for (MapShape geometry : data.gardens) gardens.add(path(geometry));
        Map<String, Integer> colors = new HashMap<>();
        for (MallData.Category category : data.categories.values()) colors.put(category.id, Color.parseColor(category.color));
        for (Store store : data.stores) {
            DrawStore cached = new DrawStore(store, path(store.geometry), colors.get(store.categoryId));
            stores.add(cached); byId.put(store.id, cached);
        }
        for (MallData.Label zone : data.zones) {
            String name = zone.text.toUpperCase(Locale.ROOT);
            zoneNames.add(name);
            compactZoneNames.add("Garden Court".equals(zone.text) ? "GARDEN"
                    : "Dining Terrace".equals(zone.text) ? "DINING"
                    : "East Gallery".equals(zone.text) ? "EAST" : name);
        }
        for (MallData.Facility facility : data.facilities) {
            switch (facility.type) {
                case "ENTRANCE": facilitySymbols.add("IN"); break;
                case "RESTROOM": facilitySymbols.add("WC"); break;
                case "ATM": facilitySymbols.add("ATM"); break;
                case "INFORMATION": facilitySymbols.add("i"); break;
                default: facilitySymbols.add("R");
            }
        }
        stroke.setStyle(Paint.Style.STROKE);
        heart.moveTo(0, 3);
        heart.cubicTo(-4, -2, -9, 1, -6, 6);
        heart.cubicTo(-4, 9, 0, 11, 0, 11);
        heart.cubicTo(0, 11, 4, 9, 6, 6);
        heart.cubicTo(9, 1, 4, -2, 0, 3);
        heart.close();
        text.setTextAlign(Paint.Align.CENTER);
    }

    void draw(Canvas canvas, Viewport viewport, String selectedId, Set<String> favorites,
              Set<String> matching, int width, int height) {
        float scale = (float) viewport.getScale();
        float relativeZoom = (float) (viewport.getScale() / viewport.getFitScale());
        canvas.drawColor(paper);
        int saved = canvas.save();
        canvas.translate((float) viewport.getTranslationX(), (float) viewport.getTranslationY());
        canvas.scale(scale, scale); // screen = world * scale + translation
        fill.setAlpha(255); fill.setColor(Color.rgb(233, 229, 217));
        canvas.drawPath(outline, fill);
        fill.setColor(walkway); canvas.drawPath(publicSpace, fill);
        fill.setColor(gardenColor);
        for (Path garden : gardens) canvas.drawPath(garden, fill);
        drawDecorations(canvas);
        stroke.setColor(boundary); stroke.setStrokeWidth(dp(.6f) / scale);
        for (DrawStore cached : stores) {
            if (!visible(cached.store.geometry, viewport, width, height)) continue;
            boolean included = matching == null || matching.contains(cached.store.id);
            fill.setColor(cached.color);
            fill.setAlpha(included ? (cached.store.status == Store.Status.OPEN ? 255 : 160) : 40);
            stroke.setAlpha(included ? 255 : 45);
            canvas.drawPath(cached.path, fill);
            canvas.drawPath(cached.path, stroke);
        }
        fill.setAlpha(255);
        stroke.setAlpha(255);
        DrawStore selected = byId.get(selectedId);
        if (selected != null) {
            stroke.setColor(forest); stroke.setStrokeWidth(dp(3) / scale);
            canvas.drawPath(selected.path, stroke);
        }
        for (DrawStore cached : stores) {
            if (!visible(cached.store.geometry, viewport, width, height)) continue;
            boolean included = matching == null || matching.contains(cached.store.id);
            if (included) { drawStoreLabel(canvas, cached, scale); drawStatus(canvas, cached.store, scale); }
            if (favorites.contains(cached.store.id)) drawFavorite(canvas, cached.store, scale, included ? 255 : 70);
        }
        drawZones(canvas, scale, relativeZoom);
        drawFacilities(canvas, scale, relativeZoom);
        canvas.restoreToCount(saved);
    }

    private void drawStoreLabel(Canvas canvas, DrawStore cached, float scale) {
        Store store = cached.store;
        float x = (float) store.labelX, y = (float) store.labelY;
        float radiusPixels = (float) store.labelRadius * scale;
        int saved = canvas.save();
        if (store.geometry.rectangle) {
            MapShape bounds = store.geometry;
            canvas.clipRect((float) bounds.left, (float) bounds.top, (float) bounds.right, (float) bounds.bottom);
        } else {
            canvas.clipPath(cached.path);
        }
        text.setColor(forest);
        if (store.isAnchor()) {
            text.setTypeface(Typeface.DEFAULT_BOLD); text.setTextSize(1);
            float unitWidth = text.measureText(store.name);
            float maxWidth = (float) (store.geometry.right - store.geometry.left) - 16;
            text.setTextSize(Math.min(anchorText / scale, maxWidth / unitWidth));
            centredText(canvas, store.name, x, y);
            if (radiusPixels > nameText * 3) {
                text.setTextSize(idText / scale); text.setTypeface(Typeface.DEFAULT);
                centredText(canvas, store.id, x, y + nameText * 1.7f / scale);
            }
        } else if (radiusPixels >= nameText * 2.2f) {
            text.setTypeface(Typeface.DEFAULT); text.setTextSize(nameText / scale);
            float line = nameText * 1.25f / scale;
            if (cached.secondLine.isEmpty()) centredText(canvas, cached.firstLine, x, y - line / 2);
            else {
                centredText(canvas, cached.firstLine, x, y - line);
                centredText(canvas, cached.secondLine, x, y);
            }
            text.setTextSize(idText / scale);
            centredText(canvas, store.id, x, y + line * 1.2f);
        } else if (Math.min(store.geometry.right - store.geometry.left,
                store.geometry.bottom - store.geometry.top) * scale >= dp(28)) {
            text.setTypeface(Typeface.DEFAULT); text.setTextSize(idText / scale);
            centredText(canvas, store.id, x, y);
        }
        canvas.restoreToCount(saved);
    }

    private void drawStatus(Canvas canvas, Store store, float scale) {
        MapShape g = store.geometry;
        float size = (float) Math.min(dp(3) / scale, Math.min(g.right - g.left, g.bottom - g.top) * .14);
        float x = (float) g.right - size * 2, y = (float) g.top + size * 2;
        if (!g.contains(x, y)) { x = (float) store.labelX; y = (float) store.labelY; }
        fill.setAlpha(255); fill.setColor(forest);
        stroke.setColor(forest); stroke.setStrokeWidth(dp(1) / scale);
        switch (store.status) {
            case OPEN: canvas.drawCircle(x, y, size * .65f, fill); break;
            case CLOSED:
                fill.setColor(paper); canvas.drawCircle(x, y, size, fill);
                canvas.drawCircle(x, y, size, stroke);
                canvas.drawLine(x - size * .6f, y, x + size * .6f, y, stroke);
                break;
            case UNAVAILABLE:
                canvas.drawLine(x - size, y - size, x + size, y + size, stroke);
                canvas.drawLine(x + size, y - size, x - size, y + size, stroke);
                break;
        }
    }

    private void drawFavorite(Canvas canvas, Store store, float scale, int alpha) {
        float radius = (float) Math.min(dp(6) / scale, store.labelRadius * .3);
        if (radius < .01f) return;
        float x = (float) store.geometry.left + radius * 2, y = (float) store.geometry.top + radius * 2;
        if (!store.geometry.contains(x - radius, y - radius) || !store.geometry.contains(x + radius, y + radius)) {
            x = (float) (store.labelX - store.labelRadius * .45);
            y = (float) (store.labelY + store.labelRadius * .45);
        }
        int saved = canvas.save();
        canvas.translate(x, y - radius * .7f); canvas.scale(radius / 7, radius / 7);
        fill.setColor(paper); fill.setAlpha(alpha); canvas.drawPath(heart, fill);
        stroke.setColor(forest); stroke.setAlpha(alpha); stroke.setStrokeWidth(dp(1) / scale * 7 / radius);
        canvas.drawPath(heart, stroke);
        canvas.restoreToCount(saved); fill.setAlpha(255); stroke.setAlpha(255);
    }

    private void drawZones(Canvas canvas, float scale, float relativeZoom) {
        text.setTypeface(Typeface.DEFAULT_BOLD); text.setTextSize(zoneText / scale);
        for (int i = 0; i < data.zones.size(); i++) {
            MallData.Label zone = data.zones.get(i);
            String name = relativeZoom >= 2.5f ? zoneNames.get(i) : compactZoneNames.get(i);
            float x = (float) zone.x, y = (float) zone.y;
            text.getFontMetrics(metrics);
            float half = text.measureText(name) / 2 + dp(2) / scale;
            scratch.set(x - half, y + metrics.top / 2 - dp(1) / scale,
                    x + half, y - metrics.top / 2 + dp(1) / scale);
            fill.setColor(walkway); fill.setAlpha(235);
            canvas.drawRoundRect(scratch, dp(2) / scale, dp(2) / scale, fill);
            text.setColor(forest); centredText(canvas, name, x, y);
        }
        fill.setAlpha(255);
    }

    private void drawFacilities(Canvas canvas, float scale, float relativeZoom) {
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setTextSize(idText * .85f * Math.min(1, relativeZoom / 2) / scale);
        for (int i = 0; i < data.facilities.size(); i++) {
            MallData.Facility facility = data.facilities.get(i);
            float x = (float) facility.x, y = (float) facility.y;
            text.getFontMetrics(metrics);
            float half = text.measureText(facilitySymbols.get(i)) / 2 + dp(2) / scale;
            float halfHeight = (metrics.descent - metrics.ascent) / 2 + dp(1) / scale;
            scratch.set(x - half, y - halfHeight, x + half, y + halfHeight);
            fill.setColor(forest); canvas.drawRoundRect(scratch, dp(2) / scale, dp(2) / scale, fill);
            text.setColor(paper); centredText(canvas, facilitySymbols.get(i), x, y);
        }
    }

    private void drawDecorations(Canvas canvas) {
        for (MallData.Decoration d : data.decorations) {
            float x = (float) d.x, y = (float) d.y, radius = (float) d.radius;
            switch (d.type) {
                case "TREE": fill.setColor(Color.rgb(145, 164, 126)); canvas.drawCircle(x, y, radius, fill); break;
                case "FOUNTAIN":
                    fill.setColor(Color.rgb(184, 205, 208)); canvas.drawCircle(x, y, radius, fill);
                    fill.setColor(Color.rgb(215, 227, 221)); canvas.drawCircle(x, y, radius * .6f, fill); break;
                case "DINING_TABLE":
                    fill.setColor(paper); scratch.set(x - 22, y - 22, x + 22, y + 22);
                    canvas.drawRoundRect(scratch, 6, 6, fill);
                    fill.setColor(Color.rgb(180, 154, 115)); canvas.drawCircle(x, y, 12, fill);
                    fill.setColor(forest);
                    canvas.drawCircle(x - 18, y, 4, fill); canvas.drawCircle(x + 18, y, 4, fill);
                    canvas.drawCircle(x, y - 18, 4, fill); canvas.drawCircle(x, y + 18, 4, fill); break;
                default:
                    fill.setColor(Color.rgb(180, 154, 115)); scratch.set(x - 20, y - 6, x + 20, y + 6);
                    canvas.drawRoundRect(scratch, 4, 4, fill);
            }
        }
    }

    private void centredText(Canvas canvas, String value, float x, float y) {
        text.getFontMetrics(metrics);
        canvas.drawText(value, x, y - (metrics.ascent + metrics.descent) / 2, text);
    }

    private boolean visible(MapShape g, Viewport v, int width, int height) {
        return v.screenX(g.right) >= 0 && v.screenX(g.left) <= width
                && v.screenY(g.bottom) >= 0 && v.screenY(g.top) <= height;
    }

    private static Path path(MapShape geometry) {
        Path result = new Path();
        result.moveTo((float) geometry.x(0), (float) geometry.y(0));
        for (int i = 1; i < geometry.vertexCount(); i++) result.lineTo((float) geometry.x(i), (float) geometry.y(i));
        result.close();
        return result;
    }
    private float dp(float value) { return value * density; }
    private static float sp(Context c, float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, c.getResources().getDisplayMetrics());
    }

    private static final class DrawStore {
        final Store store;
        final Path path;
        final int color;
        final String firstLine, secondLine;
        DrawStore(Store store, Path path, int color) {
            this.store = store; this.path = path; this.color = color;
            String name = store.name;
            if (name.length() <= 15) { firstLine = name; secondLine = ""; }
            else {
                int split = name.lastIndexOf(' ', 15);
                if (split < 1) split = 15;
                firstLine = name.substring(0, split).trim();
                String rest = name.substring(split).trim();
                secondLine = rest.length() <= 15 ? rest : rest.substring(0, 14) + "…";
            }
        }
    }
}
