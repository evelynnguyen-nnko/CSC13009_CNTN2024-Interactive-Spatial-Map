package com.example.florea.map;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.TypedValue;
import com.example.florea.R;
import com.example.florea.data.BrandAssets;
import com.example.florea.ui.Typography;
import com.example.florea.ui.CategoryBadges;
import com.example.florea.ui.FacilityIcons;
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
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Typography fonts;
    private final FacilityIcons facilityIcons;
    private final CategoryBadges badges;
    private final int gold;
    private final RectF[] occupied = new RectF[256];
    private int occupiedCount;
    private final RectF scratch = new RectF();
    private final Paint.FontMetrics metrics = new Paint.FontMetrics();
    private final int paper, forest, boundary, walkway, gardenColor;
    private final float density, nameText, idText, anchorText, zoneText;
    private final List<String> zoneNames = new ArrayList<>();
    private final List<String> compactZoneNames = new ArrayList<>();
    private final List<String> facilitySymbols = new ArrayList<>();

    MapRenderer(Context context, MallData data, BrandAssets artwork) {
        this.data = data;
        fonts = new Typography(context);
        facilityIcons = new FacilityIcons(context);
        badges = new CategoryBadges(context);
        gold = context.getColor(R.color.muted_gold);
        for (int i = 0; i < occupied.length; i++) occupied[i] = new RectF();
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
            DrawStore cached = new DrawStore(store, path(store.geometry), colors.get(store.categoryId), artwork == null ? null : artwork.get(store.id));
            text.setTextSize(1); text.setTypeface(fonts.semibold);
            cached.fullNameWidth = text.measureText(store.name);
            text.setTypeface(fonts.regular);
            cached.lineWidth = Math.max(text.measureText(cached.firstLine), text.measureText(cached.secondLine));
            stores.add(cached); byId.put(store.id, cached);
        }
        for (MallData.Label zone : data.zones) {
            String name = zone.text.toUpperCase(Locale.ROOT);
            zoneNames.add(name);
            int index = compactZoneNames.size();
            String[] shortNames = {"North", "West", "Garden", "East", "South", "Dining"};
            compactZoneNames.add((char) ('A' + index) + " · " + shortNames[index]);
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

    void draw(Canvas canvas, Viewport viewport, String selectedId, String hoveredId, Set<String> favorites,
              Set<String> matching, int width, int height) {
        float scale = (float) viewport.getScale();
        float relativeZoom = (float) (viewport.getScale() / viewport.getFitScale());
        occupiedCount = 0;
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
        DrawStore hovered = byId.get(hoveredId);
        if (hovered != null && hovered != selected) {
            fill.setColor(gold); fill.setAlpha(24); canvas.drawPath(hovered.path, fill); fill.setAlpha(255);
            stroke.setColor(gold); stroke.setStrokeWidth(dp(1.8f) / scale); canvas.drawPath(hovered.path, stroke);
        }
        if (selected != null) {
            fill.setColor(forest); fill.setAlpha(18); canvas.drawPath(selected.path, fill); fill.setAlpha(255);
            stroke.setColor(gold); stroke.setAlpha(105); stroke.setStrokeWidth(dp(7) / scale);
            canvas.drawPath(selected.path, stroke); stroke.setAlpha(255);
            stroke.setColor(forest); stroke.setStrokeWidth(dp(3) / scale);
            canvas.drawPath(selected.path, stroke);
        }
        for (DrawStore cached : stores) {
            if (!visible(cached.store.geometry, viewport, width, height)) continue;
            boolean included = matching == null || matching.contains(cached.store.id);
            if (included) {
                drawStoreLabel(canvas, cached, scale, relativeZoom);
                if (cached.store.labelRadius * scale >= dp(3)) drawStatus(canvas, cached, scale);
            }
            if (favorites.contains(cached.store.id)) drawFavorite(canvas, cached.store, scale, included ? 255 : 70);
        }
        drawZones(canvas, scale, relativeZoom, viewport, width, height);
        drawFacilities(canvas, scale, relativeZoom, viewport, width, height);
        canvas.restoreToCount(saved);
    }

    private void drawStoreLabel(Canvas canvas, DrawStore cached, float scale, float relativeZoom) {
        Store store = cached.store;
        float x = (float) store.labelX, y = (float) store.labelY;
        float radiusPixels = (float) store.labelRadius * scale;
        int saved = canvas.save();
        // Rectangular clip only: marks are already fitted inside the inscribed circle, and
        // complex clipPath + text triggers a native GPU renderer crash on API 35 emulators.
        MapShape bounds = store.geometry;
        canvas.clipRect((float) bounds.left, (float) bounds.top, (float) bounds.right, (float) bounds.bottom);
        text.setColor(forest);
        cached.level = LabelPolicy.Level.NONE; cached.badgeRadius = 0;
        double logoScale = cached.logo == null ? 0 : LabelPolicy.logoScale(radiusPixels,
                cached.logo.getWidth(), cached.logo.getHeight(), store.isAnchor(), relativeZoom, density);
        if (logoScale > 0) {
            // Logo is the only label: no name and no unit code next to it.
            cached.level = LabelPolicy.Level.LOGO;
            float halfW = (float) (cached.logo.getWidth() * logoScale / scale / 2);
            float halfH = (float) (cached.logo.getHeight() * logoScale / scale / 2);
            scratch.set(x - halfW, y - halfH, x + halfW, y + halfH);
            canvas.drawBitmap(cached.logo, null, scratch, bitmapPaint);
            remember(scratch);
        } else if (store.isAnchor()) {
            text.setTypeface(fonts.semibold); text.setTextSize(1);
            float unitWidth = text.measureText(store.name);
            float maxWidth = (float) (store.geometry.right - store.geometry.left) - 16;
            text.setTextSize(Math.min(anchorText / scale, maxWidth / unitWidth));
            centredText(canvas, store.name, x, y);
        } else if (cached.logo == null && radiusPixels >= nameText * 2.2f) {
            // No artwork for this brand: its name is the only way to identify it once there is room.
            float fontSize = Math.min(nameText / scale, (float) store.labelRadius * 1.65f / Math.max(1, cached.lineWidth));
            text.setTypeface(fonts.regular); text.setTextSize(fontSize);
            if (fontSize * scale >= nameText * .8f) {
                float line = fontSize * 1.25f;
                if (cached.secondLine.isEmpty()) centredText(canvas, cached.firstLine, x, y);
                else {
                    centredText(canvas, cached.firstLine, x, y - line / 2);
                    centredText(canvas, cached.secondLine, x, y + line / 2);
                }
            } else drawCategoryMark(canvas, cached, x, y, radiusPixels, scale);
        } else drawCategoryMark(canvas, cached, x, y, radiusPixels, scale);
        canvas.restoreToCount(saved);
    }

    /** Round category badge when there is room for an icon, a plain dot when smaller (like map apps). */
    private void drawCategoryMark(Canvas canvas, DrawStore cached, float x, float y, float radiusPixels, float scale) {
        Store store = cached.store;
        LabelPolicy.Level level = LabelPolicy.level(0, radiusPixels, density);
        int color = badges.color(store.categoryId);
        if (level == LabelPolicy.Level.BADGE) {
            float radius = (float) (LabelPolicy.badgeDiameter(radiusPixels, density) / 2 / scale);
            cached.level = level; cached.badgeRadius = radius;
            fill.setColor(color); fill.setAlpha(store.status == Store.Status.OPEN ? 255 : 170);
            canvas.drawCircle(x, y, radius, fill); fill.setAlpha(255);
            stroke.setColor(paper); stroke.setStrokeWidth(dp(1.5f) / scale);
            canvas.drawCircle(x, y, radius, stroke);
            Bitmap icon = badges.icon(store.categoryId);
            if (icon != null) {
                float half = radius * .62f;
                scratch.set(x - half, y - half, x + half, y + half);
                canvas.drawBitmap(icon, null, scratch, bitmapPaint);
            }
            scratch.set(x - radius, y - radius, x + radius, y + radius);
            remember(scratch);
        } else if (level == LabelPolicy.Level.DOT) {
            float radius = Math.min(dp(3.2f), radiusPixels * .55f) / scale;
            cached.level = level;
            if (store.status == Store.Status.CLOSED) {
                fill.setColor(paper); canvas.drawCircle(x, y, radius, fill);
                stroke.setColor(color); stroke.setStrokeWidth(dp(1.4f) / scale); canvas.drawCircle(x, y, radius, stroke);
            } else {
                fill.setColor(color); fill.setAlpha(store.status == Store.Status.OPEN ? 255 : 120);
                canvas.drawCircle(x, y, radius, fill); fill.setAlpha(255);
                stroke.setColor(paper); stroke.setStrokeWidth(dp(1) / scale); canvas.drawCircle(x, y, radius, stroke);
            }
        }
    }

    private void drawStatus(Canvas canvas, DrawStore cached, float scale) {
        Store store = cached.store;
        if (cached.level == LabelPolicy.Level.DOT) return; // the dot itself already encodes the state
        float size = (float) Math.min(dp(3) / scale, store.labelRadius * .16);
        float x = (float) store.statusX, y = (float) store.statusY;
        if (cached.level == LabelPolicy.Level.LOGO) {
            size = (float) Math.min(dp(3) / scale, store.labelRadius * .06);
            x = (float) (store.labelX + store.labelRadius * .65);
            y = (float) (store.labelY - store.labelRadius * .65);
        } else if (cached.level == LabelPolicy.Level.BADGE) {
            size = dp(2.6f) / scale;
            x = (float) (store.labelX + cached.badgeRadius * .85f);
            y = (float) (store.labelY - cached.badgeRadius * .85f);
            fill.setColor(paper); fill.setAlpha(255); canvas.drawCircle(x, y, size * 1.5f, fill);
        }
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
        float radius = (float) Math.min(dp(6) / scale, store.labelRadius * .07);
        if (radius < .01f) return;
        float x = (float) (store.labelX - store.labelRadius * .62);
        float y = (float) (store.labelY + store.labelRadius * .62);
        int saved = canvas.save();
        canvas.translate(x, y - radius * .7f); canvas.scale(radius / 7, radius / 7);
        fill.setColor(paper); fill.setAlpha(alpha); canvas.drawPath(heart, fill);
        stroke.setColor(forest); stroke.setAlpha(alpha); stroke.setStrokeWidth(dp(1) / scale * 7 / radius);
        canvas.drawPath(heart, stroke);
        canvas.restoreToCount(saved); fill.setAlpha(255); stroke.setAlpha(255);
    }

    private void drawZones(Canvas canvas, float scale, float relativeZoom, Viewport viewport, int width, int height) {
        text.setTypeface(fonts.semibold); text.setTextSize(zoneText * .9f / scale);
        for (int i = 0; i < data.zones.size(); i++) {
            MallData.Label zone = data.zones.get(i);
            if (viewport.screenX(zone.x) < 0 || viewport.screenX(zone.x) > width
                    || viewport.screenY(zone.y) < 0 || viewport.screenY(zone.y) > height) continue;
            String name = relativeZoom >= 2.5f ? zoneNames.get(i) : compactZoneNames.get(i);
            if ((data.outline.right - data.outline.left) * scale < dp(280)) name = compactZoneNames.get(i).substring(0, 1);
            float x = (float) zone.x, y = (float) zone.y;
            text.getFontMetrics(metrics);
            float half = text.measureText(name) / 2 + dp(2) / scale;
            scratch.set(x - half, y + metrics.top / 2 - dp(1) / scale,
                    x + half, y - metrics.top / 2 + dp(1) / scale);
            if (overlaps(scratch)) {
                name = compactZoneNames.get(i).substring(0, 1);
                half = text.measureText(name) / 2 + dp(2) / scale;
                scratch.left = x - half; scratch.right = x + half;
                if (overlaps(scratch)) continue;
            }
            fill.setColor(walkway); fill.setAlpha(235);
            canvas.drawRoundRect(scratch, dp(2) / scale, dp(2) / scale, fill);
            text.setColor(forest); centredText(canvas, name, x, y);
            remember(scratch);
        }
        fill.setAlpha(255);
    }

    private void drawFacilities(Canvas canvas, float scale, float relativeZoom, Viewport viewport, int width, int height) {
        text.setTypeface(fonts.semibold);
        text.setTextSize(idText * .85f / scale);
        for (int i = 0; i < data.facilities.size(); i++) {
            MallData.Facility facility = data.facilities.get(i);
            float x = (float) facility.x, y = (float) facility.y;
            if (viewport.screenX(x) < 0 || viewport.screenX(x) > width || viewport.screenY(y) < 0 || viewport.screenY(y) > height) continue;
            if (relativeZoom < 1.8f) {
                if ("ENTRANCE".equals(facility.type)) {
                    fill.setColor(forest); canvas.drawCircle(x, y, dp(1.8f) / scale, fill);
                }
                continue;
            }
            float half = dp(10) / scale, halfHeight = half;
            scratch.set(x - half, y - halfHeight, x + half, y + halfHeight);
            if (overlaps(scratch)) continue;
            fill.setColor(walkway); fill.setAlpha(245); canvas.drawRoundRect(scratch, dp(4) / scale, dp(4) / scale, fill); fill.setAlpha(255);
            Bitmap icon = facilityIcons.get(facility.type);
            if (icon != null) canvas.drawBitmap(icon, null, scratch, bitmapPaint);
            else { text.setColor(forest); centredText(canvas, facilitySymbols.get(i), x, y); }
            remember(scratch);
        }
    }

    private boolean overlaps(RectF bounds) {
        for (int i = 0; i < occupiedCount; i++) if (RectF.intersects(occupied[i], bounds)) return true;
        return false;
    }

    private void remember(RectF bounds) {
        if (occupiedCount < occupied.length) occupied[occupiedCount++].set(bounds);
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
        final Bitmap logo;
        LabelPolicy.Level level = LabelPolicy.Level.NONE;
        float badgeRadius, fullNameWidth, lineWidth;
        final String firstLine, secondLine;
        DrawStore(Store store, Path path, int color, Bitmap logo) {
            this.store = store; this.path = path; this.color = color;
            this.logo = logo;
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
